package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.BiomeWorld
import com.example.game.model.GameScreen
import com.example.game.model.PowerUpType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin

/**
 * 8D Immersive 60fps OpenGL ES 2.0 renderer featuring:
 * - Dynamic FOV speed-warp & subtle camera lane-banking roll
 * - Realistic detailed subway/metro trains with bogies, steel wheels, textured passenger windows/doors,
 *   roof AC units, glowing destination displays, and volumetric headlight beams
 * - Textured ballast tracks, specular steel rails, overhead gantry catenary wires, and 7 colorful biomes
 */
class RunnerGlRenderer(
    private val simulation: GameSimulation
) : GLSurfaceView.Renderer {

    private val gl = GlPrimitives()
    private val characters = CharacterRenderer(gl)
    private var lastFrameNs = System.nanoTime()
    private var surfaceAspect = 0.56f
    private var currentFov = 52f
    private var currentCamRoll = 0f

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        gl.init()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        surfaceAspect = width.toFloat() / maxOf(1, height).toFloat()
        Matrix.perspectiveM(gl.projMatrix, 0, currentFov, surfaceAspect, 0.3f, 135f)
    }

    override fun onDrawFrame(unused: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        simulation.step(dt)

        synchronized(simulation.renderLock) {
            val biome = simulation.currentBiome
            GLES20.glClearColor(biome.skyR, biome.skyG, biome.skyB, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

            val isShowcase = simulation.screen == GameScreen.MAIN_MENU ||
                simulation.screen == GameScreen.CHARACTER_SELECT ||
                simulation.screen == GameScreen.SETTINGS ||
                simulation.screen == GameScreen.ONLINE_HUB

            val laneDelta = (simulation.playerLane * GameSimulation.LANE_WIDTH) - simulation.playerX
            val targetRoll = if (isShowcase) 0f else (laneDelta * -4.2f).coerceIn(-8.0f, 8.0f)
            currentCamRoll += (targetRoll - currentCamRoll) * minOf(1f, dt * 10f)

            val speedRatio = ((simulation.worldSpeed - GameSimulation.BASE_SPEED) /
                (GameSimulation.MAX_SPEED - GameSimulation.BASE_SPEED)).coerceIn(0f, 1f)
            val targetFov = when {
                isShowcase -> 49f
                simulation.hasPowerUp(PowerUpType.JETPACK) -> 65f
                else -> 53f + speedRatio * 9.5f
            }
            currentFov += (targetFov - currentFov) * minOf(1f, dt * 6.5f)
            Matrix.perspectiveM(gl.projMatrix, 0, currentFov, surfaceAspect, 0.3f, 138f)

            val upX = sin(Math.toRadians(currentCamRoll.toDouble())).toFloat()
            val upY = kotlin.math.cos(Math.toRadians(currentCamRoll.toDouble())).toFloat()

            if (isShowcase) {
                val lookAtY = if (simulation.screen == GameScreen.CHARACTER_SELECT) 0.36f else 1.05f
                val lookAtZ = if (simulation.screen == GameScreen.CHARACTER_SELECT) 0f else -0.5f
                Matrix.setLookAtM(
                    gl.viewMatrix, 0,
                    simulation.camX, simulation.camY, simulation.camZ,
                    0f, lookAtY, lookAtZ,
                    0f, 1f, 0f
                )
            } else {
                Matrix.setLookAtM(
                    gl.viewMatrix, 0,
                    simulation.camX, simulation.camY, simulation.camZ,
                    simulation.playerX * 0.55f, 1.35f + simulation.playerY * 0.45f, -10f,
                    upX, upY, 0f
                )
            }

            gl.beginFrame(
                biome.skyR, biome.skyG, biome.skyB,
                simulation.camX, simulation.camY, simulation.camZ,
                biome.isNight
            )

            drawSkyCelestial(biome)
            for (i in 0 until simulation.chunks.size) {
                drawChunk(simulation.chunks[i])
            }

            for (i in 0 until simulation.trains.size) {
                drawTrain(simulation.trains[i], biome.isNight)
            }

            for (i in 0 until simulation.obstacles.size) {
                drawObstacle(simulation.obstacles[i])
            }

            for (i in 0 until simulation.coins.size) {
                val c = simulation.coins[i]
                if (!c.collected) drawCoin(c)
            }

            for (i in 0 until simulation.powerUps.size) {
                val p = simulation.powerUps[i]
                if (!p.collected) drawPowerUp(p)
            }

            val showcaseYaw = if (isShowcase) {
                if (simulation.screen == GameScreen.CHARACTER_SELECT) (simulation.animTime * 40f) % 360f else 18f
            } else {
                180f
            }

            if (simulation.screen == GameScreen.CHARACTER_SELECT) {
                val sel = simulation.selectedCharacter
                gl.drawCylinder(0f, 0.04f, 0f, 0.88f, 0.08f, 0.88f, 0.12f, 0.16f, 0.24f, specular = 0.75f)
                gl.drawTorus(0f, 0.09f, 0f, 0.90f, sel.accentR, sel.accentG, sel.accentB, a = 0.82f, rotX = 90f, emissive = 0.85f)
            }

            val runnerBank = if (isShowcase) 0f else (laneDelta * -14f).coerceIn(-22f, 22f)

            characters.drawRunner(
                character = simulation.selectedCharacter,
                x = simulation.playerX,
                y = simulation.playerY,
                z = 0f,
                animTime = simulation.animTime,
                state = simulation.currentRunnerAnimState(),
                yawDeg = showcaseYaw,
                bankDeg = runnerBank,
                hasHoverboard = simulation.hasPowerUp(PowerUpType.HOVERBOARD),
                hasJetpack = simulation.hasPowerUp(PowerUpType.JETPACK),
                hasSneakers = simulation.hasPowerUp(PowerUpType.SUPER_SNEAKERS),
                hasShield = simulation.hasPowerUp(PowerUpType.SHIELD)
            )

            if (!isShowcase && simulation.rivalActive && simulation.rivalAlive) {
                val distDiff = (simulation.rivalDistanceMeters - simulation.distanceFloat.toInt()).toFloat()
                val rivalZ = (-distDiff * 0.65f).coerceIn(-24f, 6f)
                characters.drawRunner(
                    character = simulation.rivalCharacter,
                    x = simulation.rivalX,
                    y = simulation.rivalY,
                    z = rivalZ,
                    animTime = simulation.animTime + 0.35f,
                    state = simulation.rivalAnimState,
                    yawDeg = 180f,
                    isOnlineRival = true
                )
            }

            if (!isShowcase && !simulation.hasPowerUp(PowerUpType.JETPACK)) {
                val policeZ = 5.4f - simulation.policeProximity * 4.5f
                val catching = simulation.policeProximity >= 0.90f
                characters.drawPoliceOfficer(
                    x = simulation.playerX * 0.85f - 0.38f,
                    y = 0f,
                    z = policeZ,
                    animTime = simulation.animTime,
                    catching = catching
                )
                characters.drawPoliceDog(
                    x = simulation.playerX * 0.85f + 0.52f,
                    y = 0f,
                    z = policeZ - 0.25f,
                    animTime = simulation.animTime
                )
            }

            // Translucent FX: 10D speed-lines, ambient energy embers, particle bursts, and snow
            GLES20.glDepthMask(false)
            drawParticles()
            drawAmbient10DEmbers(biome)
            if (!isShowcase) {
                drawSpeedStreaks(speedRatio)
            }
            if (biome == BiomeWorld.SNOW_WORLD) {
                drawSnowFlakes()
            }
            GLES20.glDepthMask(true)
        }
    }

    private fun drawSkyCelestial(biome: BiomeWorld) {
        if (biome.isNight) {
            gl.drawSphereApprox(-16f, 24f, -88f, 3.2f, 0.92f, 0.96f, 1.0f, emissive = 0.85f)
        } else {
            gl.drawSphereApprox(18f, 26f, -88f, 3.8f, 1.0f, 0.92f, 0.45f, emissive = 0.88f)
        }
    }

    private fun drawChunk(chunk: TrackChunk) {
        val zCenter = chunk.zStart - chunk.length * 0.5f
        val b = chunk.biome

        // Textured terrain ground
        gl.drawTexturedGround(-24f, 0f, zCenter, 38f, chunk.length + 0.2f, b.groundR, b.groundG, b.groundB, gl.texGround, 6f, 4f)
        gl.drawTexturedGround(24f, 0f, zCenter, 38f, chunk.length + 0.2f, b.groundR, b.groundG, b.groundB, gl.texGround, 6f, 4f)

        // Textured crushed-stone railway ballast bed with 10D wet specular sheen
        gl.drawTexturedGround(0f, 0.01f, zCenter, 9.6f, chunk.length + 0.2f, b.trackBedR * 1.4f, b.trackBedG * 1.4f, b.trackBedB * 1.4f, gl.texTrackBallast, 3f, 6f, specular = 0.45f)

        // Detailed railway sleepers + glossy mirror-polished steel rails + glowing side neon guide strips
        val sleeperStep = 2.0f
        var sz = chunk.zStart - 1.0f
        while (sz > chunk.zStart - chunk.length) {
            for (lane in -1..1) {
                val lx = lane * GameSimulation.LANE_WIDTH
                gl.drawBox(lx, 0.03f, sz, 1.56f, 0.07f, 0.30f, 0.42f, 0.28f, 0.18f, specular = 0.14f)
            }
            sz -= sleeperStep
        }
        for (lane in -1..1) {
            val lx = lane * GameSimulation.LANE_WIDTH
            gl.drawBox(lx - 0.56f, 0.09f, zCenter, 0.09f, 0.09f, chunk.length, 0.84f, 0.88f, 0.96f, specular = 0.96f)
            gl.drawBox(lx + 0.56f, 0.09f, zCenter, 0.09f, 0.09f, chunk.length, 0.84f, 0.88f, 0.96f, specular = 0.96f)
            // Overhead catenary contact wire above every lane
            gl.drawBox(lx, 4.45f, zCenter, 0.03f, 0.03f, chunk.length, 0.28f, 0.32f, 0.42f)
        }
        // Track border high-contrast reflective neon strip
        gl.drawBox(-4.6f, 0.06f, zCenter, 0.12f, 0.05f, chunk.length, b.accentR, b.accentG, b.accentB, emissive = if (b.isNight) 0.72f else 0.28f)
        gl.drawBox(4.6f, 0.06f, zCenter, 0.12f, 0.05f, chunk.length, b.accentR, b.accentG, b.accentB, emissive = if (b.isNight) 0.72f else 0.28f)

        // Steel overhead gantry support arch once per chunk
        gl.drawCylinder(-4.9f, 2.3f, chunk.zStart - 4f, 0.12f, 4.6f, 0.12f, 0.40f, 0.45f, 0.52f, specular = 0.65f)
        gl.drawCylinder(4.9f, 2.3f, chunk.zStart - 4f, 0.12f, 4.6f, 0.12f, 0.40f, 0.45f, 0.52f, specular = 0.65f)
        gl.drawBox(0f, 4.6f, chunk.zStart - 4f, 10.0f, 0.18f, 0.22f, 0.42f, 0.47f, 0.55f, specular = 0.65f)

        if (chunk.isStationPlatform) {
            gl.drawBox(-5.6f, 0.45f, zCenter, 1.6f, 0.9f, chunk.length, 0.88f, 0.86f, 0.82f)
            gl.drawBox(5.6f, 0.45f, zCenter, 1.6f, 0.9f, chunk.length, 0.88f, 0.86f, 0.82f)
            gl.drawBox(-4.85f, 0.92f, zCenter, 0.14f, 0.04f, chunk.length, 1.0f, 0.82f, 0.12f, emissive = 0.22f)
            gl.drawBox(4.85f, 0.92f, zCenter, 0.14f, 0.04f, chunk.length, 1.0f, 0.82f, 0.12f, emissive = 0.22f)
            gl.drawBox(-6.0f, 3.8f, zCenter, 2.8f, 0.24f, chunk.length * 0.85f, b.accentR, b.accentG, b.accentB, specular = 0.4f)
            gl.drawBox(6.0f, 3.8f, zCenter, 2.8f, 0.24f, chunk.length * 0.85f, b.accentR, b.accentG, b.accentB, specular = 0.4f)
        }

        if (chunk.hasTunnel) {
            val tunnelColorR = if (b.isNight) 0.18f else 0.36f
            val tunnelColorG = if (b.isNight) 0.20f else 0.38f
            val tunnelColorB = if (b.isNight) 0.34f else 0.44f
            gl.drawBox(-5.0f, 2.5f, zCenter, 0.9f, 5.0f, chunk.length * 0.85f, tunnelColorR, tunnelColorG, tunnelColorB)
            gl.drawBox(5.0f, 2.5f, zCenter, 0.9f, 5.0f, chunk.length * 0.85f, tunnelColorR, tunnelColorG, tunnelColorB)
            gl.drawBox(0f, 5.1f, zCenter, 10.9f, 0.7f, chunk.length * 0.85f, tunnelColorR, tunnelColorG, tunnelColorB)
            gl.drawBox(0f, 4.7f, zCenter, 0.45f, 0.12f, chunk.length * 0.6f, 1.0f, 0.88f, 0.45f, emissive = 0.85f)
        }

        for (prop in chunk.props) {
            drawBiomeProp(b, prop, chunk.zStart + prop.zOffset)
        }
    }

    private fun drawBiomeProp(biome: BiomeWorld, prop: SceneryProp, pz: Float) {
        val px = prop.xOffset
        when (biome) {
            BiomeWorld.MODERN_CITY, BiomeWorld.NIGHT_CITY -> {
                gl.drawBox(
                    px, prop.height * 0.5f, pz,
                    prop.width, prop.height, prop.depth,
                    prop.r, prop.g, prop.b,
                    emissive = if (biome.isNight) 0.35f else 0.05f,
                    specular = 0.55f,
                    textureId = gl.texBuilding,
                    texScaleU = 1f,
                    texScaleV = (prop.height / 6f).coerceAtLeast(1f)
                )
                val lampX = prop.side * 5.2f
                gl.drawCylinder(lampX, 1.9f, pz, 0.08f, 3.8f, 0.08f, 0.32f, 0.36f, 0.44f, specular = 0.6f)
                gl.drawSphereApprox(lampX, 3.9f, pz, 0.24f, 1.0f, 0.94f, 0.58f, emissive = 0.85f)
            }
            BiomeWorld.RAILWAY_STATION -> {
                gl.drawBox(px, prop.height * 0.5f, pz, prop.width, prop.height, prop.depth, prop.r, prop.g, prop.b, textureId = gl.texBuilding, texScaleU = 1f, texScaleV = 1.5f)
                gl.drawBox(px, prop.height + 0.25f, pz, prop.width + 0.4f, 0.4f, prop.depth + 0.4f, 0.20f, 0.24f, 0.36f)
            }
            BiomeWorld.VILLAGE_TRACKS -> {
                if (prop.variant <= 1) {
                    val bodyH = prop.height * 0.65f
                    gl.drawBox(px, bodyH * 0.5f, pz, prop.width, bodyH, prop.depth, prop.r, prop.g, prop.b)
                    gl.drawCone(px, bodyH + 0.9f, pz, prop.width * 0.8f, 1.8f, 0.86f, 0.28f, 0.22f)
                } else {
                    gl.drawCylinder(px, 1.1f, pz, 0.22f, 2.2f, 0.22f, 0.48f, 0.30f, 0.16f)
                    gl.drawSphereApprox(px, 2.7f, pz, 1.15f, 0.22f, 0.74f, 0.28f)
                    gl.drawSphereApprox(prop.side * 5.2f, 0.3f, pz, 0.28f, 0.98f, 0.38f, 0.58f, emissive = 0.15f)
                }
            }
            BiomeWorld.GREEN_FOREST -> {
                gl.drawCylinder(px, 1.2f, pz, 0.24f, 2.4f, 0.24f, 0.46f, 0.28f, 0.15f)
                gl.drawCone(px, 2.9f, pz, 1.35f, 2.4f, prop.r, prop.g, prop.b)
                gl.drawCone(px, 4.3f, pz, 0.98f, 2.0f, prop.r * 1.1f, prop.g * 1.1f, prop.b * 1.1f)
                gl.drawSphereApprox(prop.side * 5.1f, 0.26f, pz, 0.26f, 0.98f, 0.85f, 0.20f, emissive = 0.2f)
            }
            BiomeWorld.DESERT_RAILWAY -> {
                if (prop.variant == 1) {
                    gl.drawCylinder(px, 1.7f, pz, 0.32f, 3.4f, 0.32f, 0.20f, 0.68f, 0.26f)
                    gl.drawBox(px - 0.45f, 2.0f, pz, 0.6f, 0.28f, 0.28f, 0.20f, 0.68f, 0.26f)
                    gl.drawCylinder(px - 0.65f, 2.45f, pz, 0.18f, 1.0f, 0.18f, 0.20f, 0.68f, 0.26f)
                } else {
                    gl.drawBox(px, prop.height * 0.5f, pz, prop.width * 1.2f, prop.height, prop.depth * 1.2f, prop.r, prop.g, prop.b)
                }
            }
            BiomeWorld.SNOW_WORLD -> {
                if (prop.variant == 0) {
                    gl.drawSphereApprox(px, 0.7f, pz, 0.75f, 0.96f, 0.98f, 1.0f)
                    gl.drawSphereApprox(px, 1.65f, pz, 0.52f, 0.96f, 0.98f, 1.0f)
                    gl.drawCone(px, 2.35f, pz, 0.42f, 0.65f, 0.94f, 0.22f, 0.28f)
                } else {
                    gl.drawCylinder(px, 1.0f, pz, 0.22f, 2.0f, 0.22f, 0.40f, 0.26f, 0.18f)
                    gl.drawCone(px, 2.6f, pz, 1.3f, 2.2f, 0.18f, 0.52f, 0.56f)
                    gl.drawCone(px, 3.9f, pz, 0.95f, 1.8f, 0.92f, 0.97f, 1.0f)
                }
            }
        }
    }

    private fun drawTrain(train: TrainEntity, isNight: Boolean) {
        val x = train.lane * GameSimulation.LANE_WIDTH
        val zCenter = (train.zFront + train.zBack) * 0.5f

        val (bodyR, bodyG, bodyB, stripeR, stripeG, stripeB) = when (train.style) {
            TrainStyle.EXPRESS_BLUE -> floatArrayOf(0.18f, 0.52f, 0.96f, 0.98f, 0.80f, 0.15f)
            TrainStyle.CARGO_ORANGE -> floatArrayOf(0.96f, 0.46f, 0.16f, 0.96f, 0.96f, 0.98f)
            TrainStyle.METRO_CORAL -> floatArrayOf(0.92f, 0.22f, 0.38f, 0.12f, 0.90f, 0.98f)
            TrainStyle.BULLET_CYAN -> floatArrayOf(0.16f, 0.82f, 0.92f, 0.14f, 0.22f, 0.44f)
            TrainStyle.GOLD_LINE -> floatArrayOf(0.98f, 0.74f, 0.16f, 0.18f, 0.24f, 0.40f)
        }

        // Ground shadow above railway sleepers
        GLES20.glDepthMask(false)
        gl.drawShadowDisc(x, 0.13f, zCenter, 1.18f, train.length * 0.52f, 0.45f)
        GLES20.glDepthMask(true)

        // Heavy steel undercarriage & bogies + cylindrical spinning steel wheels on rails!
        gl.drawBox(x, 0.42f, zCenter, 1.66f, 0.34f, train.length * 0.92f, 0.16f, 0.18f, 0.24f, specular = 0.5f)
        val wheelCount = 4
        for (w in 0 until wheelCount) {
            val wz = train.zFront - 1.5f - w * ((train.length - 3f) / (wheelCount - 1))
            gl.drawCylinder(x - 0.56f, 0.24f, wz, 0.20f, 0.12f, 0.20f, 0.55f, 0.60f, 0.68f, rotZ = 90f, specular = 0.85f)
            gl.drawCylinder(x + 0.56f, 0.24f, wz, 0.20f, 0.12f, 0.20f, 0.55f, 0.60f, 0.68f, rotZ = 90f, specular = 0.85f)
        }

        // Main realistic textured subway carriage (with doors & tinted glass windows)
        gl.drawBox(
            x, 1.66f, zCenter,
            1.88f, 2.16f, train.length,
            bodyR, bodyG, bodyB,
            specular = 0.65f,
            textureId = gl.texTrainSide,
            texScaleU = (train.length / 7f).coerceAtLeast(1.5f),
            texScaleV = 1f
        )

        // Metallic livery stripe along lower hull
        gl.drawBox(x, 0.92f, zCenter, 1.92f, 0.22f, train.length + 0.04f, stripeR, stripeG, stripeB, specular = 0.55f)

        // Rounded roof + rooftop HVAC AC units
        gl.drawBox(x, 2.78f, zCenter, 1.72f, 0.18f, train.length * 0.96f, 0.82f, 0.86f, 0.92f, specular = 0.65f)
        gl.drawBox(x, 2.94f, zCenter - train.length * 0.22f, 1.05f, 0.18f, 2.2f, 0.64f, 0.68f, 0.76f, specular = 0.5f)
        gl.drawBox(x, 2.94f, zCenter + train.length * 0.22f, 1.05f, 0.18f, 2.2f, 0.64f, 0.68f, 0.76f, specular = 0.5f)

        // Realistic front cab windshield, chrome bumper, destination LED sign & glowing headlights
        val frontZ = train.zFront + 0.04f
        val winGlow = if (isNight) 0.68f else 0.25f
        gl.drawBox(x, 2.04f, frontZ, 1.48f, 0.78f, 0.08f, 0.14f, 0.26f, 0.42f, emissive = winGlow, specular = 0.95f)
        // Destination LED route ticker above windshield
        gl.drawBox(x, 2.54f, frontZ + 0.01f, 0.95f, 0.14f, 0.06f, 1.0f, 0.65f, 0.10f, emissive = 0.85f)
        // Heavy chrome bumper
        gl.drawBox(x, 0.58f, frontZ + 0.06f, 1.84f, 0.22f, 0.22f, 0.72f, 0.76f, 0.84f, specular = 0.9f)

        if (train.directionSign > 0) {
            val hlGlow = if (train.speedRelativeToWorld > 1f) 0.98f else 0.60f
            gl.drawSphereApprox(x - 0.56f, 1.10f, frontZ + 0.06f, 0.16f, 1.0f, 0.95f, 0.62f, emissive = hlGlow)
            gl.drawSphereApprox(x + 0.56f, 1.10f, frontZ + 0.06f, 0.16f, 1.0f, 0.95f, 0.62f, emissive = hlGlow)
            // Soft volumetric headlight beam cone ahead of oncoming express trains
            if (train.speedRelativeToWorld > 1f) {
                GLES20.glDepthMask(false)
                gl.drawCone(x, 0.75f, frontZ + 2.6f, 0.85f, 5.2f, 1.0f, 0.94f, 0.62f, a = 0.14f, rotX = -82f, emissive = 0.85f)
                GLES20.glDepthMask(true)
            }
        } else {
            gl.drawSphereApprox(x - 0.56f, 1.10f, frontZ + 0.06f, 0.15f, 1.0f, 0.18f, 0.18f, emissive = 0.80f)
            gl.drawSphereApprox(x + 0.56f, 1.10f, frontZ + 0.06f, 0.15f, 1.0f, 0.18f, 0.18f, emissive = 0.80f)
        }

        // Ribbed hazard-striped boarding ramp
        if (train.hasFrontRamp) {
            gl.drawBox(
                x, 1.38f, train.zFront + 2.0f,
                1.74f, 0.22f, 4.6f,
                0.98f, 0.84f, 0.22f,
                rotX = -35f,
                emissive = 0.12f,
                specular = 0.45f,
                textureId = gl.texHazard,
                texScaleU = 1f,
                texScaleV = 2.5f
            )
        }
    }

    private fun drawObstacle(ob: ObstacleEntity) {
        val x = ob.lane * GameSimulation.LANE_WIDTH
        val z = ob.z
        when (ob.type) {
            ObstacleType.LOW_BARRIER -> {
                GLES20.glDepthMask(false)
                gl.drawShadowDisc(x, 0.13f, z, 0.9f, 0.35f, 0.34f)
                GLES20.glDepthMask(true)
                gl.drawCylinder(x - 0.75f, 0.45f, z, 0.08f, 0.90f, 0.08f, 0.28f, 0.32f, 0.38f, specular = 0.6f)
                gl.drawCylinder(x + 0.75f, 0.45f, z, 0.08f, 0.90f, 0.08f, 0.28f, 0.32f, 0.38f, specular = 0.6f)
                gl.drawBox(x, 0.76f, z, 1.85f, 0.38f, 0.20f, 1.0f, 0.52f, 0.20f, textureId = gl.texHazard, texScaleU = 2f, texScaleV = 1f)
            }
            ObstacleType.HIGH_BARRIER -> {
                gl.drawCylinder(x - 0.85f, 1.35f, z, 0.08f, 2.70f, 0.08f, 0.28f, 0.32f, 0.38f, specular = 0.6f)
                gl.drawCylinder(x + 0.85f, 1.35f, z, 0.08f, 2.70f, 0.08f, 0.28f, 0.32f, 0.38f, specular = 0.6f)
                gl.drawBox(x, 1.88f, z, 1.92f, 1.15f, 0.22f, 1.0f, 0.68f, 0.22f, textureId = gl.texHazard, texScaleU = 2f, texScaleV = 1.2f)
                gl.drawBox(x, 1.45f, z + 0.03f, 1.40f, 0.22f, 0.24f, 0.15f, 0.92f, 1.0f, emissive = 0.40f)
            }
            ObstacleType.FULL_ROADBLOCK -> {
                GLES20.glDepthMask(false)
                gl.drawShadowDisc(x, 0.13f, z, 0.95f, 0.45f, 0.38f)
                GLES20.glDepthMask(true)
                gl.drawBox(x, 1.15f, z, 1.88f, 2.30f, 0.45f, 0.92f, 0.24f, 0.30f, specular = 0.4f)
                gl.drawBox(x, 1.80f, z + 0.02f, 1.72f, 0.34f, 0.48f, 1.0f, 0.85f, 0.25f, textureId = gl.texHazard, texScaleU = 2f, texScaleV = 1f)
                gl.drawBox(x, 0.85f, z + 0.02f, 1.72f, 0.34f, 0.48f, 1.0f, 0.85f, 0.25f, textureId = gl.texHazard, texScaleU = 2f, texScaleV = 1f)
            }
            ObstacleType.TUNNEL_PILLAR -> {
                gl.drawBox(x, 2.4f, z, 1.45f, 4.8f, 1.1f, 0.34f, 0.38f, 0.46f, specular = 0.35f)
                gl.drawBox(x, 1.5f, z + 0.05f, 1.48f, 0.35f, 1.14f, 1.0f, 0.82f, 0.22f, emissive = 0.25f, textureId = gl.texHazard, texScaleU = 2f, texScaleV = 1f)
            }
        }
    }

    private fun drawCoin(coin: CoinEntity) {
        val spin = (simulation.animTime * 220f + coin.id * 25f) % 360f
        val bob = sin(simulation.animTime * 5f + coin.id * 0.6f) * 0.10f
        gl.drawCylinder(
            coin.x, coin.y + bob, coin.z,
            0.34f, 0.10f, 0.34f,
            1.0f, 0.84f, 0.10f,
            rotX = 90f, rotY = spin,
            emissive = 0.32f,
            specular = 0.95f
        )
    }

    private fun drawPowerUp(p: PowerUpEntity) {
        val x = p.lane * GameSimulation.LANE_WIDTH
        val bob = sin(simulation.animTime * 4.5f + p.id) * 0.16f
        val spin = (simulation.animTime * 140f) % 360f
        val t = p.type
        GLES20.glDepthMask(false)
        gl.drawShadowDisc(x, 0.13f, p.z, 0.55f, 0.55f, 0.30f)
        GLES20.glDepthMask(true)
        gl.drawSphereApprox(
            x, p.y + bob, p.z,
            0.46f,
            t.r, t.g, t.b,
            rotY = spin,
            emissive = 0.50f,
            specular = 0.9f
        )
        GLES20.glDepthMask(false)
        gl.drawTorus(
            x, p.y + bob, p.z,
            radius = 0.62f,
            r = 1f, g = 1f, b = 1f,
            a = 0.72f,
            rotX = 68f, rotY = -spin * 1.4f,
            emissive = 0.65f
        )
        GLES20.glDepthMask(true)
    }

    private fun drawParticles() {
        for (p in simulation.particles) {
            if (!p.active) continue
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            gl.drawSphereApprox(p.x, p.y, p.z, p.size * 0.7f, p.r, p.g, p.b, a = alpha, emissive = 0.55f)
        }
    }

    private fun drawSpeedStreaks(speedRatio: Float) {
        val count = 10
        for (i in 0 until count) {
            val phase = (simulation.animTime * (2.0f + speedRatio * 1.2f) + i * 0.23f) % 1f
            val side = if (i % 2 == 0) -1f else 1f
            val sx = simulation.camX + side * (2.3f + (i % 4) * 0.55f)
            val sy = simulation.camY - 0.9f + (i % 3) * 0.9f
            val sz = simulation.camZ - 16f + phase * 18f
            gl.drawBox(sx, sy, sz, 0.035f, 0.035f, 2.8f, 0.85f, 0.96f, 1.0f, a = 0.30f + speedRatio * 0.30f, emissive = 0.85f)
        }
    }

    private fun drawAmbient10DEmbers(biome: BiomeWorld) {
        for (i in 0 until 12) {
            val phase = (simulation.animTime * 0.45f + i * 0.19f) % 1f
            val side = if (i % 2 == 0) -1f else 1f
            val ex = side * (3.2f + (i % 3) * 1.4f) + sin(simulation.animTime * 2.2f + i) * 0.5f
            val ey = 0.8f + phase * 4.5f
            val ez = -4f - (i * 4.2f)
            gl.drawSphereApprox(
                ex, ey, ez,
                0.08f,
                biome.accentR, biome.accentG, biome.accentB,
                a = (1f - phase) * 0.72f,
                emissive = 0.95f
            )
        }
    }

    private fun drawSnowFlakes() {
        for (s in simulation.snowFlakes) {
            gl.drawSphereApprox(s.x, s.y, s.z, 0.07f, 0.96f, 0.99f, 1.0f, a = 0.85f, emissive = 0.5f)
        }
    }

    private operator fun FloatArray.component6(): Float = this[5]
}
