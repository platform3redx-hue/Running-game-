package com.example.game.engine

import com.example.game.audio.SoundEngine
import com.example.game.model.ActivePowerUpStatus
import com.example.game.model.BiomeWorld
import com.example.game.model.GameOverReason
import com.example.game.model.GameScreen
import com.example.game.model.PowerUpType
import com.example.game.model.RunnerCharacter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class HudSnapshot(
    val score: Int,
    val runCoins: Int,
    val distanceMeters: Int,
    val multiplier: Int,
    val currentBiome: BiomeWorld,
    val policeProximity: Float,
    val isPoliceWarning: Boolean,
    val activePowerUps: List<ActivePowerUpStatus>,
    val showSwipeHint: Boolean
)

data class OnlineTickSnapshot(
    val lane: Int,
    val y: Float,
    val score: Int,
    val distance: Int,
    val coins: Int,
    val animName: String
)

/**
 * Thread-safe, deterministic real-time 3D endless runner simulation.
 * Synchronizes state between the Main UI thread (swipes, menu actions) and the OpenGL ES render thread.
 */
class GameSimulation(
    private val soundEngine: SoundEngine
) {
    companion object {
        const val LANE_WIDTH = 2.4f
        const val CHUNK_LENGTH = 24f
        const val VISIBLE_CHUNKS_AHEAD = 6
        const val BASE_SPEED = 18.5f
        const val MAX_SPEED = 36.0f
        const val GRAVITY = 42.0f
        const val NORMAL_JUMP_VEL = 15.6f
        const val SNEAKER_JUMP_VEL = 22.8f
    }

    val renderLock = Any()

    @Volatile var screen: GameScreen = GameScreen.MAIN_MENU
    @Volatile var selectedCharacter: RunnerCharacter = RunnerCharacter.MADARA_UCHIHA
    @Volatile var startBiome: BiomeWorld = BiomeWorld.RAILWAY_STATION
    @Volatile var autoCycleBiomes: Boolean = true

    var currentBiome: BiomeWorld = BiomeWorld.RAILWAY_STATION
        private set

    private var worldRng: Random = Random.Default

    // Live 2-Player Online Rival state (rendered alongside player on the 3D tracks)
    var rivalActive: Boolean = false
        private set
    var rivalCharacter: RunnerCharacter = RunnerCharacter.GOJO
        private set
    var rivalX: Float = LANE_WIDTH
        private set
    var rivalTargetX: Float = LANE_WIDTH
        private set
    var rivalY: Float = 0f
        private set
    var rivalTargetY: Float = 0f
        private set
    var rivalDistanceMeters: Int = 0
        private set
    var rivalAnimState: RunnerAnimState = RunnerAnimState.RUNNING
        private set
    var rivalAlive: Boolean = true
        private set

    // Player physics state
    var playerLane: Int = 0
        private set
    private var prevLane: Int = 0
    var playerX: Float = 0f
        private set
    var playerY: Float = 0f
        private set
    private var playerVelY: Float = 0f
    private var isGrounded: Boolean = true
    var isSliding: Boolean = false
        private set
    private var pendingSlideOnLand: Boolean = false
    private var slideTimer: Float = 0f
    private var turnAnimTimer: Float = 0f
    private var turnDirection: Int = 0
    private var stumbleTimer: Float = 0f
    private var invulnTimer: Float = 0f
    var animTime: Float = 0f
        private set

    // Camera state
    var camX: Float = 0f
        private set
    var camY: Float = 4.6f
        private set
    var camZ: Float = 6.8f
        private set
    var camShake: Float = 0f
        private set

    // Run metrics
    var worldSpeed: Float = BASE_SPEED
        private set
    var distanceFloat: Float = 0f
        private set
    var scoreFloat: Float = 0f
        private set
    var runCoins: Int = 0
        private set

    // Police Chase state
    var policeProximity: Float = 0.28f // 0.28 normal, ~0.78 after stumble, 1.0 caught
        private set
    private var policeSurgeTimer: Float = 0f
    private var gameOverDelayTimer: Float = -1f
    private var pendingGameOverReason: GameOverReason = GameOverReason.CAUGHT_BY_POLICE

    // Active PowerUps (remaining time in seconds)
    private val powerUpTimers = HashMap<PowerUpType, Float>()

    // World entities
    val chunks = ArrayList<TrackChunk>(10)
    val trains = ArrayList<TrainEntity>(16)
    val obstacles = ArrayList<ObstacleEntity>(24)
    val coins = ArrayList<CoinEntity>(96)
    val powerUps = ArrayList<PowerUpEntity>(8)
    val particles = Array(90) { Particle() }
    val snowFlakes = Array(70) {
        SnowFlake(
            x = Random.nextFloat() * 26f - 13f,
            y = Random.nextFloat() * 14f,
            z = -Random.nextFloat() * 65f,
            speedY = 2.5f + Random.nextFloat() * 2.5f,
            driftPhase = Random.nextFloat() * 6.28f
        )
    }

    private var nextEntityId = 1L
    private var farthestChunkZ = 0f
    private var spawnRowIndex = 0
    private var jetpackCoinTimer = 0f
    private var hornCooldown = 0f

    var onHudUpdate: ((HudSnapshot) -> Unit)? = null
    var onGameOver: ((score: Int, coins: Int, distance: Int, biome: BiomeWorld, reason: GameOverReason) -> Unit)? = null
    private var hudEmitAccum = 0f

    init {
        resetShowcaseWorld()
    }

    fun resetShowcaseWorld() = synchronized(renderLock) {
        clearEntities()
        currentBiome = startBiome
        playerLane = 0
        prevLane = 0
        playerX = 0f
        playerY = 0f
        playerVelY = 0f
        isGrounded = true
        isSliding = false
        pendingSlideOnLand = false
        slideTimer = 0f
        turnAnimTimer = 0f
        turnDirection = 0
        stumbleTimer = 0f
        invulnTimer = 0f
        worldSpeed = BASE_SPEED
        distanceFloat = 0f
        scoreFloat = 0f
        runCoins = 0
        policeProximity = 0.28f
        policeSurgeTimer = 0f
        gameOverDelayTimer = -1f
        camX = 1.35f
        camY = 2.05f
        camZ = 4.35f
        camShake = 0f
        powerUpTimers.clear()

        farthestChunkZ = 12f
        for (i in 0 until VISIBLE_CHUNKS_AHEAD + 2) {
            spawnChunk(safeZone = true)
        }
    }

    fun startNewRun(seed: Int? = null, isOnlineMatch: Boolean = false) = synchronized(renderLock) {
        clearEntities()
        worldRng = if (seed != null) Random(seed) else Random.Default
        if (!isOnlineMatch) {
            rivalActive = false
        }
        currentBiome = startBiome
        playerLane = 0
        prevLane = 0
        playerX = 0f
        playerY = 0f
        playerVelY = 0f
        isGrounded = true
        isSliding = false
        pendingSlideOnLand = false
        slideTimer = 0f
        turnAnimTimer = 0f
        turnDirection = 0
        stumbleTimer = 0f
        invulnTimer = 0f
        worldSpeed = BASE_SPEED
        distanceFloat = 0f
        scoreFloat = 0f
        runCoins = 0
        policeProximity = 0.30f // Normal chase start; 1st mistake surges police close, 2nd catches!
        policeSurgeTimer = 0f
        gameOverDelayTimer = -1f
        camX = 0f
        camY = 4.45f
        camZ = 6.6f
        camShake = 0f
        powerUpTimers.clear()
        jetpackCoinTimer = 0f
        spawnRowIndex = 0

        farthestChunkZ = 16f
        for (i in 0 until VISIBLE_CHUNKS_AHEAD + 2) {
            spawnChunk(safeZone = i < 2)
        }
        screen = GameScreen.PLAYING
        soundEngine.playPoliceChase()
        soundEngine.startMusic()
        emitHud()
    }

    fun updateOnlineRival(
        active: Boolean,
        character: RunnerCharacter,
        lane: Int,
        y: Float,
        distanceMeters: Int,
        animName: String,
        alive: Boolean
    ) = synchronized(renderLock) {
        rivalActive = active
        rivalCharacter = character
        rivalTargetX = lane.coerceIn(-1, 1) * LANE_WIDTH
        rivalTargetY = y.coerceIn(0f, 20f)
        rivalDistanceMeters = distanceMeters
        rivalAnimState = RunnerAnimState.entries.firstOrNull { it.name == animName } ?: RunnerAnimState.RUNNING
        rivalAlive = alive
    }

    fun pauseRun() = synchronized(renderLock) {
        if (screen == GameScreen.PLAYING) {
            screen = GameScreen.PAUSED
            soundEngine.stopMusic()
        }
    }

    fun resumeRun() = synchronized(renderLock) {
        if (screen == GameScreen.PAUSED) {
            screen = GameScreen.PLAYING
            soundEngine.startMusic()
        }
    }

    fun returnToMenu() = synchronized(renderLock) {
        soundEngine.stopMusic()
        rivalActive = false
        screen = GameScreen.MAIN_MENU
        resetShowcaseWorld()
    }

    fun setScreenState(newScreen: GameScreen) = synchronized(renderLock) {
        screen = newScreen
    }

    fun setSelectedCharacterState(character: RunnerCharacter) = synchronized(renderLock) {
        selectedCharacter = character
    }

    fun setStartBiomeState(biome: BiomeWorld, resetShowcase: Boolean) = synchronized(renderLock) {
        startBiome = biome
        if (resetShowcase) {
            resetShowcaseWorld()
        }
    }

    fun setAutoCycleBiomesState(autoCycle: Boolean) = synchronized(renderLock) {
        autoCycleBiomes = autoCycle
    }

    fun captureOnlineTickSnapshot(): OnlineTickSnapshot = synchronized(renderLock) {
        OnlineTickSnapshot(
            lane = playerLane,
            y = playerY,
            score = scoreFloat.toInt(),
            distance = distanceFloat.toInt(),
            coins = runCoins,
            animName = currentRunnerAnimState().name
        )
    }

    fun swipeLeft() = synchronized(renderLock) {
        if (screen != GameScreen.PLAYING || gameOverDelayTimer >= 0f) return@synchronized
        if (playerLane > -1) {
            prevLane = playerLane
            playerLane--
            turnDirection = -1
            turnAnimTimer = 0.24f
            soundEngine.playLaneSwitch(-0.65f)
        }
    }

    fun swipeRight() = synchronized(renderLock) {
        if (screen != GameScreen.PLAYING || gameOverDelayTimer >= 0f) return@synchronized
        if (playerLane < 1) {
            prevLane = playerLane
            playerLane++
            turnDirection = 1
            turnAnimTimer = 0.24f
            soundEngine.playLaneSwitch(0.65f)
        }
    }

    fun swipeUp() = synchronized(renderLock) {
        if (screen != GameScreen.PLAYING || gameOverDelayTimer >= 0f) return@synchronized
        if (hasPowerUp(PowerUpType.JETPACK)) return@synchronized
        if (isGrounded) {
            isSliding = false
            pendingSlideOnLand = false
            slideTimer = 0f
            turnAnimTimer = 0f
            isGrounded = false
            playerVelY = if (hasPowerUp(PowerUpType.SUPER_SNEAKERS)) SNEAKER_JUMP_VEL else NORMAL_JUMP_VEL
            soundEngine.playJump()
            spawnBurst(playerX, playerY + 0.1f, 0f, 0.9f, 0.9f, 1f, 8)
        }
    }

    fun swipeDown() = synchronized(renderLock) {
        if (screen != GameScreen.PLAYING || gameOverDelayTimer >= 0f) return@synchronized
        if (hasPowerUp(PowerUpType.JETPACK)) return@synchronized
        if (!isGrounded) {
            playerVelY = min(playerVelY, -28f)
            pendingSlideOnLand = true
        }
        turnAnimTimer = 0f
        if (!isSliding) {
            isSliding = true
            slideTimer = 0.72f
            soundEngine.playSlide()
        } else {
            slideTimer = 0.72f
        }
    }

    fun hasPowerUp(type: PowerUpType): Boolean = synchronized(renderLock) {
        (powerUpTimers[type] ?: 0f) > 0f
    }

    fun currentRunnerAnimState(): RunnerAnimState = synchronized(renderLock) {
        when {
            gameOverDelayTimer >= 0f -> RunnerAnimState.FALLING_CAUGHT
            screen == GameScreen.GAME_OVER -> RunnerAnimState.GAME_OVER_DOWN
            screen == GameScreen.MAIN_MENU ||
                screen == GameScreen.CHARACTER_SELECT ||
                screen == GameScreen.SETTINGS ||
                screen == GameScreen.ONLINE_HUB ->
                RunnerAnimState.IDLE_SHOWCASE
            stumbleTimer > 0f -> RunnerAnimState.COLLISION_STUMBLE
            hasPowerUp(PowerUpType.JETPACK) -> RunnerAnimState.JETPACK_FLY
            hasPowerUp(PowerUpType.HOVERBOARD) -> RunnerAnimState.HOVERBOARD_RIDE
            isSliding -> RunnerAnimState.SLIDING
            !isGrounded -> RunnerAnimState.JUMPING
            turnAnimTimer > 0f && turnDirection < 0 -> RunnerAnimState.TURNING_LEFT
            turnAnimTimer > 0f && turnDirection > 0 -> RunnerAnimState.TURNING_RIGHT
            else -> RunnerAnimState.RUNNING
        }
    }

    fun step(rawDt: Float) {
        var finishPayload: (() -> Unit)? = null
        synchronized(renderLock) {
            val dt = rawDt.coerceIn(0.001f, 0.05f)
            animTime += dt
            updateParticles(dt)
            updateSnow(dt)

            when (screen) {
                GameScreen.MAIN_MENU, GameScreen.CHARACTER_SELECT, GameScreen.SETTINGS, GameScreen.ONLINE_HUB -> {
                    stepShowcase(dt)
                    return
                }
                GameScreen.PAUSED, GameScreen.GAME_OVER -> {
                    return
                }
                GameScreen.PLAYING -> Unit
            }

            if (rivalActive) {
                rivalX += (rivalTargetX - rivalX) * min(1f, dt * 12f)
                rivalY += (rivalTargetY - rivalY) * min(1f, dt * 12f)
            }

            if (gameOverDelayTimer >= 0f) {
                gameOverDelayTimer -= dt
                camShake = max(0f, camShake - dt * 1.6f)
                policeProximity = min(1f, policeProximity + dt * 1.4f)
                if (gameOverDelayTimer <= 0f) {
                    screen = GameScreen.GAME_OVER
                    gameOverDelayTimer = -1f
                    val finalScore = scoreFloat.toInt()
                    val finalDist = distanceFloat.toInt()
                    val finalCoins = runCoins
                    val finalBiome = currentBiome
                    val reason = pendingGameOverReason
                    emitHud()
                    finishPayload = {
                        onGameOver?.invoke(finalScore, finalCoins, finalDist, finalBiome, reason)
                    }
                }
                return@synchronized
            }

            worldSpeed = min(MAX_SPEED, BASE_SPEED + distanceFloat * 0.0095f)
            if (hasPowerUp(PowerUpType.JETPACK)) {
                worldSpeed = min(MAX_SPEED + 8f, worldSpeed * 1.28f)
            }

            val dz = worldSpeed * dt
            distanceFloat += dz
            val mult = if (hasPowerUp(PowerUpType.DOUBLE_SCORE)) 2 else 1
            scoreFloat += dz * 1.8f * mult

            if (autoCycleBiomes) {
                val idx = ((distanceFloat / 420f).toInt() + startBiome.ordinal) % BiomeWorld.entries.size
                currentBiome = BiomeWorld.entries[idx]
            } else {
                currentBiome = startBiome
            }

            if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
            if (turnAnimTimer > 0f) turnAnimTimer = max(0f, turnAnimTimer - dt)
            if (stumbleTimer > 0f) stumbleTimer = max(0f, stumbleTimer - dt)
            if (camShake > 0f) camShake = max(0f, camShake - dt * 2.5f)
            if (hornCooldown > 0f) hornCooldown = max(0f, hornCooldown - dt)

            val iterator = powerUpTimers.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                val rem = entry.value - dt
                if (rem <= 0f) iterator.remove() else entry.setValue(rem)
            }

            if (policeSurgeTimer > 0f) {
                policeSurgeTimer -= dt
            } else if (policeProximity > 0.28f) {
                policeProximity = max(0.28f, policeProximity - dt * 0.14f)
            }

            if (isSliding && isGrounded) {
                slideTimer -= dt
                if (slideTimer <= 0f) {
                    isSliding = false
                }
            }

            val targetX = playerLane * LANE_WIDTH
            playerX += (targetX - playerX) * min(1f, dt * 15.5f)

            for (i in chunks.indices) {
                chunks[i].zStart += dz
            }
            farthestChunkZ += dz
            while (chunks.isNotEmpty() && chunks[0].zStart > 28f) {
                chunks.removeAt(0)
            }
            while (farthestChunkZ > -CHUNK_LENGTH * VISIBLE_CHUNKS_AHEAD) {
                spawnChunk(safeZone = false)
            }

            for (i in trains.indices) {
                val t = trains[i]
                t.zFront += (worldSpeed + t.speedRelativeToWorld) * dt
                if (hornCooldown <= 0f && t.directionSign > 0 && t.zFront in -32f..-26f) {
                    soundEngine.playTrainHorn(t.lane * 0.7f)
                    hornCooldown = 2.5f
                }
            }
            trains.removeAll { it.zFront - it.length > 26f }

            for (i in obstacles.indices) {
                obstacles[i].z += dz
            }
            obstacles.removeAll { it.z > 14f }

            val magnetActive = hasPowerUp(PowerUpType.COIN_MAGNET)
            for (i in coins.indices) {
                val c = coins[i]
                if (c.collected) continue
                c.z += dz
                if (magnetActive && c.z in -17f..2.2f) {
                    val pull = min(1f, dt * 11f)
                    c.x += (playerX - c.x) * pull
                    c.y += ((playerY + 0.9f) - c.y) * pull
                    c.z += (0f - c.z) * pull
                }
            }
            coins.removeAll { it.collected || it.z > 10f }

            for (i in powerUps.indices) {
                powerUps[i].z += dz
            }
            powerUps.removeAll { it.collected || it.z > 10f }

            if (hasPowerUp(PowerUpType.JETPACK)) {
                val targetJetY = 6.0f
                playerY += (targetJetY - playerY) * min(1f, dt * 5f)
                playerVelY = 0f
                isGrounded = false
                isSliding = false
                pendingSlideOnLand = false
                jetpackCoinTimer -= dt
                if (jetpackCoinTimer <= 0f) {
                    jetpackCoinTimer = 0.16f
                    val coinLane = ((animTime * 2.2f).toInt() % 3) - 1
                    coins.add(
                        CoinEntity(
                            id = nextEntityId++,
                            lane = coinLane,
                            x = coinLane * LANE_WIDTH,
                            y = 6.3f,
                            z = -38f
                        )
                    )
                }
            } else {
                var supportY = 0f
                for (i in trains.indices) {
                    val tr = trains[i]
                    if (abs(playerX - tr.lane * LANE_WIDTH) < 1.05f) {
                        if (0f <= tr.zFront + 0.3f && 0f >= tr.zBack - 0.3f) {
                            if (playerY >= tr.roofY - 0.65f) {
                                supportY = max(supportY, tr.roofY)
                            }
                        } else if (tr.hasFrontRamp && 0f > tr.zFront && 0f <= tr.zFront + 4.2f) {
                            val rampProgress = 1f - ((0f - tr.zFront) / 4.2f).coerceIn(0f, 1f)
                            val rampH = rampProgress * tr.roofY
                            if (playerY >= rampH - 0.8f) {
                                supportY = max(supportY, rampH)
                            }
                        }
                    }
                }

                playerVelY -= GRAVITY * dt
                playerY += playerVelY * dt
                if (playerY <= supportY) {
                    playerY = supportY
                    playerVelY = 0f
                    isGrounded = true
                    if (pendingSlideOnLand) {
                        pendingSlideOnLand = false
                        isSliding = true
                        slideTimer = 0.68f
                    }
                } else {
                    isGrounded = false
                }
            }

            for (i in coins.indices) {
                val c = coins[i]
                if (c.collected) continue
                val dx = abs(c.x - playerX)
                val dy = abs(c.y - (playerY + 0.9f))
                val dzCoin = abs(c.z)
                if (dx < 1.05f && dy < 1.25f && dzCoin < 1.15f) {
                    c.collected = true
                    runCoins++
                    scoreFloat += 15f * mult
                    soundEngine.playCoin((c.x / LANE_WIDTH) * 0.6f)
                    spawnBurst(c.x, c.y, c.z, 1.0f, 0.85f, 0.1f, 6)
                }
            }

            for (i in powerUps.indices) {
                val p = powerUps[i]
                if (p.collected) continue
                val px = p.lane * LANE_WIDTH
                if (abs(px - playerX) < 1.15f && abs(p.y - (playerY + 0.9f)) < 1.35f && abs(p.z) < 1.2f) {
                    p.collected = true
                    powerUpTimers[p.type] = p.type.durationSec
                    soundEngine.playPowerUp()
                    spawnBurst(px, p.y, p.z, p.type.r, p.type.g, p.type.b, 14)
                    if (p.type == PowerUpType.SHIELD) {
                        policeProximity = max(0.22f, policeProximity - 0.25f)
                    }
                }
            }

            if (!hasPowerUp(PowerUpType.JETPACK) && invulnTimer <= 0f) {
                checkCollisions()
            }

            val shakeX = if (camShake > 0f) sin(animTime * 55f) * camShake * 0.25f else 0f
            val shakeY = if (camShake > 0f) sin(animTime * 48f) * camShake * 0.20f else 0f
            val targetCamX = playerX * 0.72f + shakeX
            val targetCamY = 4.45f + playerY * 0.65f + shakeY
            val targetCamZ = 6.6f + (if (hasPowerUp(PowerUpType.JETPACK)) 1.8f else 0f)
            camX += (targetCamX - camX) * min(1f, dt * 8f)
            camY += (targetCamY - camY) * min(1f, dt * 7f)
            camZ += (targetCamZ - camZ) * min(1f, dt * 5f)

            hudEmitAccum += dt
            if (hudEmitAccum >= 0.08f) {
                hudEmitAccum = 0f
                emitHud()
            }
        }
        finishPayload?.invoke()
    }

    private fun checkCollisions() {
        val playerTopY = if (isSliding) playerY + 0.75f else playerY + 1.72f

        for (i in trains.indices) {
            val tr = trains[i]
            val laneX = tr.lane * LANE_WIDTH
            if (abs(playerX - laneX) < 0.98f && 0f <= tr.zFront + 0.45f && 0f >= tr.zBack - 0.35f) {
                if (playerY >= tr.roofY - 0.65f) continue
                if (tr.hasFrontRamp && 0f >= tr.zFront - 0.6f) continue

                val isSideScrape = tr.zFront > 0.78f && playerLane != prevLane
                if (absorbOrHandleHit(isFatalHeadOn = !isSideScrape, hitTrain = tr)) {
                    return
                }
            }
        }

        for (i in obstacles.indices) {
            val ob = obstacles[i]
            if (ob.hit) continue
            val ox = ob.lane * LANE_WIDTH
            if (abs(playerX - ox) < 0.92f && abs(ob.z) < 0.68f) {
                val cleared = when (ob.type) {
                    ObstacleType.LOW_BARRIER -> playerY >= 0.92f
                    ObstacleType.HIGH_BARRIER -> playerTopY <= 1.05f || playerY >= 2.55f
                    ObstacleType.FULL_ROADBLOCK -> playerY >= 2.25f
                    ObstacleType.TUNNEL_PILLAR -> false
                }
                if (!cleared) {
                    ob.hit = true
                    val isFatal = (ob.type == ObstacleType.FULL_ROADBLOCK || ob.type == ObstacleType.TUNNEL_PILLAR)
                    if (absorbOrHandleHit(isFatalHeadOn = isFatal, hitTrain = null)) {
                        return
                    }
                }
            }
        }
    }

    private fun absorbOrHandleHit(
        isFatalHeadOn: Boolean,
        hitTrain: TrainEntity?
    ): Boolean {
        if (hasPowerUp(PowerUpType.SHIELD)) {
            powerUpTimers.remove(PowerUpType.SHIELD)
            invulnTimer = 1.4f
            camShake = 0.7f
            soundEngine.playShieldBreak()
            spawnBurst(playerX, playerY + 1.0f, 0f, 0.1f, 0.9f, 1.0f, 20)
            policeProximity = max(0.22f, policeProximity - 0.2f)
            if (hitTrain != null && isFatalHeadOn) {
                hitTrain.zFront = 22f
            }
            emitHud()
            return true
        }
        if (hasPowerUp(PowerUpType.HOVERBOARD)) {
            powerUpTimers.remove(PowerUpType.HOVERBOARD)
            invulnTimer = 1.4f
            camShake = 0.7f
            soundEngine.playShieldBreak()
            spawnBurst(playerX, playerY + 0.6f, 0f, 0.8f, 0.3f, 1.0f, 20)
            if (hitTrain != null && isFatalHeadOn) {
                hitTrain.zFront = 22f
            }
            emitHud()
            return true
        }

        if (hitTrain != null && !isFatalHeadOn) {
            playerLane = prevLane
            playerX = playerLane * LANE_WIDTH
        }

        camShake = 1.0f
        soundEngine.playStumble()
        spawnBurst(playerX, playerY + 0.9f, 0f, 1.0f, 0.35f, 0.25f, 16)

        if (isFatalHeadOn || policeProximity > 0.56f) {
            pendingGameOverReason = if (isFatalHeadOn && hitTrain != null && policeProximity < 0.56f) {
                GameOverReason.TRAIN_COLLISION
            } else {
                GameOverReason.CAUGHT_BY_POLICE
            }
            policeProximity = 0.96f
            gameOverDelayTimer = 0.85f
            soundEngine.stopMusic()
            soundEngine.playPoliceChase()
            emitHud()
            return true
        } else {
            policeProximity = 0.78f
            policeSurgeTimer = 9.0f
            invulnTimer = 1.15f
            stumbleTimer = 0.55f
            soundEngine.playPoliceChase()
            emitHud()
            return true
        }
    }

    private fun stepShowcase(dt: Float) {
        currentBiome = startBiome
        playerLane = 0
        playerX = 0f
        playerY = 0f
        val dz = 10f * dt
        for (i in chunks.indices) chunks[i].zStart += dz
        farthestChunkZ += dz
        while (chunks.isNotEmpty() && chunks[0].zStart > 28f) chunks.removeAt(0)
        while (farthestChunkZ > -CHUNK_LENGTH * VISIBLE_CHUNKS_AHEAD) {
            spawnChunk(safeZone = true)
        }
        if (screen == GameScreen.CHARACTER_SELECT) {
            camX = 0.0f
            camY = 1.65f
            camZ = 4.65f
        } else {
            camX = 1.35f
            camY = 2.05f
            camZ = 4.35f
        }
    }

    private fun clearEntities() {
        chunks.clear()
        trains.clear()
        obstacles.clear()
        coins.clear()
        powerUps.clear()
        for (p in particles) p.active = false
    }

    private fun hasTrainNear(lane: Int, zFront: Float, length: Float): Boolean {
        val zBack = zFront - length
        for (t in trains) {
            if (t.lane == lane) {
                if (zFront >= t.zBack - 8f && zBack <= t.zFront + 8f) return true
            }
        }
        return false
    }

    private fun spawnChunk(safeZone: Boolean) {
        val biome = currentBiome
        val chunkZ = farthestChunkZ - CHUNK_LENGTH
        farthestChunkZ = chunkZ

        val isStation = biome == BiomeWorld.RAILWAY_STATION || worldRng.nextFloat() < 0.18f
        val hasTunnel = !safeZone && !isStation && worldRng.nextFloat() < 0.16f

        val props = ArrayList<SceneryProp>(8)
        for (side in listOf(-1, 1)) {
            for (slot in 0..2) {
                val zOff = -slot * (CHUNK_LENGTH / 3f) - 4f
                val xOff = side * (6.2f + worldRng.nextFloat() * 3.8f)
                val variant = worldRng.nextInt(4)
                val height = when (biome) {
                    BiomeWorld.MODERN_CITY, BiomeWorld.NIGHT_CITY -> 8f + worldRng.nextFloat() * 14f
                    BiomeWorld.RAILWAY_STATION -> 4.5f + worldRng.nextFloat() * 4f
                    BiomeWorld.VILLAGE_TRACKS -> 3.2f + worldRng.nextFloat() * 3.2f
                    BiomeWorld.GREEN_FOREST -> 4.0f + worldRng.nextFloat() * 4.5f
                    BiomeWorld.DESERT_RAILWAY -> 3.0f + worldRng.nextFloat() * 6.0f
                    BiomeWorld.SNOW_WORLD -> 4.2f + worldRng.nextFloat() * 5.5f
                }
                val (r, g, b) = pickPropColor(biome, variant)
                props.add(
                    SceneryProp(
                        side = side,
                        zOffset = zOff,
                        xOffset = xOff,
                        width = 2.6f + worldRng.nextFloat() * 2.2f,
                        height = height,
                        depth = 2.6f + worldRng.nextFloat() * 2.4f,
                        variant = variant,
                        r = r, g = g, b = b
                    )
                )
            }
        }

        chunks.add(
            TrackChunk(
                id = nextEntityId++,
                zStart = chunkZ + CHUNK_LENGTH,
                length = CHUNK_LENGTH,
                biome = biome,
                hasTunnel = hasTunnel,
                isStationPlatform = isStation,
                props = props
            )
        )

        if (!safeZone) {
            populateChunkGameplay(chunkZ + CHUNK_LENGTH, hasTunnel)
        }
    }

    private fun populateChunkGameplay(zNear: Float, hasTunnel: Boolean) {
        spawnRowIndex++
        val zMid = zNear - CHUNK_LENGTH * 0.5f

        val freeLane = worldRng.nextInt(-1, 2)
        val trainStyles = TrainStyle.entries

        val trainLane = ((-1..1).filter { it != freeLane }).let { it[worldRng.nextInt(it.size)] }
        val shouldTryTrain = worldRng.nextFloat() < 0.72f
        var spawnedTrain = false
        if (shouldTryTrain) {
            val oncoming = worldRng.nextFloat() < 0.45f
            val departing = !oncoming && worldRng.nextFloat() < 0.25f
            val length = if (worldRng.nextFloat() < 0.5f) 13f else 18f
            val hasRamp = !oncoming && worldRng.nextFloat() < 0.48f
            val relSpeed = when {
                oncoming -> 10f + worldRng.nextFloat() * 6f
                departing -> -4.5f
                else -> 0f
            }
            val spawnZ = if (oncoming) zMid - 28f else zMid
            if (!hasTrainNear(trainLane, spawnZ, length)) {
                trains.add(
                    TrainEntity(
                        id = nextEntityId++,
                        lane = trainLane,
                        zFront = spawnZ,
                        length = length,
                        speedRelativeToWorld = relSpeed,
                        directionSign = if (departing) -1 else 1,
                        style = trainStyles[worldRng.nextInt(trainStyles.size)],
                        hasFrontRamp = hasRamp
                    )
                )
                spawnedTrain = true

                if (hasRamp) {
                    for (c in 0..3) {
                        coins.add(
                            CoinEntity(
                                id = nextEntityId++,
                                lane = trainLane,
                                x = trainLane * LANE_WIDTH,
                                y = 3.65f,
                                z = spawnZ - 2.5f - c * 2.5f
                            )
                        )
                    }
                }
            }
        }

        val otherLane = (-1..1).firstOrNull { it != freeLane && (!spawnedTrain || it != trainLane) }
        if (otherLane != null && !hasTrainNear(otherLane, zMid, 4f) && worldRng.nextFloat() < 0.76f) {
            val obType = when {
                hasTunnel && worldRng.nextFloat() < 0.5f -> ObstacleType.TUNNEL_PILLAR
                else -> when (worldRng.nextInt(3)) {
                    0 -> ObstacleType.LOW_BARRIER
                    1 -> ObstacleType.HIGH_BARRIER
                    else -> ObstacleType.FULL_ROADBLOCK
                }
            }
            obstacles.add(
                ObstacleEntity(
                    id = nextEntityId++,
                    lane = otherLane,
                    z = zMid - 2f,
                    type = obType
                )
            )
        }

        if (!hasTrainNear(freeLane, zMid + 4f, 4f) && worldRng.nextFloat() < 0.55f) {
            val passableType = if (worldRng.nextBoolean()) ObstacleType.LOW_BARRIER else ObstacleType.HIGH_BARRIER
            obstacles.add(
                ObstacleEntity(
                    id = nextEntityId++,
                    lane = freeLane,
                    z = zMid + 3.5f,
                    type = passableType
                )
            )
            for (k in -1..1) {
                coins.add(
                    CoinEntity(
                        id = nextEntityId++,
                        lane = freeLane,
                        x = freeLane * LANE_WIDTH,
                        y = if (passableType == ObstacleType.LOW_BARRIER) 2.25f - abs(k) * 0.45f else 0.65f,
                        z = zMid + 3.5f + k * 1.9f
                    )
                )
            }
        } else {
            for (k in 0..3) {
                coins.add(
                    CoinEntity(
                        id = nextEntityId++,
                        lane = freeLane,
                        x = freeLane * LANE_WIDTH,
                        y = 0.85f,
                        z = zMid + 5f - k * 2.6f
                    )
                )
            }
        }

        if (spawnRowIndex % 3 == 0 || worldRng.nextFloat() < 0.28f) {
            val allPowerUps = PowerUpType.entries
            val chosenType = allPowerUps[(spawnRowIndex / 3 + worldRng.nextInt(allPowerUps.size)) % allPowerUps.size]
            powerUps.add(
                PowerUpEntity(
                    id = nextEntityId++,
                    lane = freeLane,
                    y = 1.15f,
                    z = zNear - 4.5f,
                    type = chosenType
                )
            )
        }
    }

    private fun pickPropColor(biome: BiomeWorld, variant: Int): Triple<Float, Float, Float> {
        return when (biome) {
            BiomeWorld.RAILWAY_STATION -> when (variant) {
                0 -> Triple(0.95f, 0.42f, 0.28f)
                1 -> Triple(0.22f, 0.70f, 0.95f)
                2 -> Triple(0.98f, 0.78f, 0.24f)
                else -> Triple(0.92f, 0.90f, 0.85f)
            }
            BiomeWorld.MODERN_CITY -> when (variant) {
                0 -> Triple(0.28f, 0.54f, 0.86f)
                1 -> Triple(0.20f, 0.72f, 0.78f)
                2 -> Triple(0.75f, 0.80f, 0.90f)
                else -> Triple(0.96f, 0.56f, 0.24f)
            }
            BiomeWorld.VILLAGE_TRACKS -> when (variant) {
                0 -> Triple(0.98f, 0.86f, 0.64f)
                1 -> Triple(0.92f, 0.44f, 0.36f)
                2 -> Triple(0.32f, 0.74f, 0.32f)
                else -> Triple(0.96f, 0.72f, 0.22f)
            }
            BiomeWorld.GREEN_FOREST -> when (variant) {
                0 -> Triple(0.16f, 0.56f, 0.22f)
                1 -> Triple(0.24f, 0.68f, 0.28f)
                2 -> Triple(0.98f, 0.36f, 0.54f)
                else -> Triple(0.98f, 0.84f, 0.20f)
            }
            BiomeWorld.DESERT_RAILWAY -> when (variant) {
                0 -> Triple(0.84f, 0.44f, 0.22f)
                1 -> Triple(0.24f, 0.64f, 0.28f)
                2 -> Triple(0.92f, 0.60f, 0.32f)
                else -> Triple(0.76f, 0.36f, 0.20f)
            }
            BiomeWorld.NIGHT_CITY -> when (variant) {
                0 -> Triple(0.18f, 0.22f, 0.42f)
                1 -> Triple(0.22f, 0.16f, 0.38f)
                2 -> Triple(0.14f, 0.28f, 0.44f)
                else -> Triple(0.26f, 0.18f, 0.40f)
            }
            BiomeWorld.SNOW_WORLD -> when (variant) {
                0 -> Triple(0.88f, 0.96f, 1.0f)
                1 -> Triple(0.20f, 0.56f, 0.62f)
                2 -> Triple(0.45f, 0.85f, 0.98f)
                else -> Triple(0.96f, 0.98f, 1.0f)
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        var spawned = 0
        for (p in particles) {
            if (!p.active) {
                p.active = true
                p.x = x
                p.y = y
                p.z = z
                p.vx = (Random.nextFloat() - 0.5f) * 6.5f
                p.vy = 2.0f + Random.nextFloat() * 5.0f
                p.vz = (Random.nextFloat() - 0.5f) * 6.5f
                p.r = r
                p.g = g
                p.b = b
                p.size = 0.12f + Random.nextFloat() * 0.14f
                p.maxLife = 0.35f + Random.nextFloat() * 0.25f
                p.life = p.maxLife
                spawned++
                if (spawned >= count) break
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.vy -= 14f * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
        }
    }

    private fun updateSnow(dt: Float) {
        if (currentBiome != BiomeWorld.SNOW_WORLD) return
        for (s in snowFlakes) {
            s.y -= s.speedY * dt
            s.x += sin(animTime * 2f + s.driftPhase) * 0.9f * dt
            s.z += (if (screen == GameScreen.PLAYING) worldSpeed * 0.6f else 2f) * dt
            if (s.y < 0f || s.z > 8f) {
                s.y = 12f + Random.nextFloat() * 4f
                s.x = Random.nextFloat() * 26f - 13f
                s.z = -Random.nextFloat() * 65f
            }
        }
    }

    private fun emitHud() {
        val activeList = powerUpTimers.entries.map { (type, rem) ->
            ActivePowerUpStatus(type = type, remainingSec = rem, totalSec = type.durationSec)
        }.sortedBy { it.type.ordinal }

        onHudUpdate?.invoke(
            HudSnapshot(
                score = scoreFloat.toInt(),
                runCoins = runCoins,
                distanceMeters = distanceFloat.toInt(),
                multiplier = if (hasPowerUp(PowerUpType.DOUBLE_SCORE)) 2 else 1,
                currentBiome = currentBiome,
                policeProximity = policeProximity,
                isPoliceWarning = policeProximity >= 0.60f,
                activePowerUps = activeList,
                showSwipeHint = distanceFloat < 95f
            )
        )
    }
}
