package com.example

import com.example.game.audio.SoundEngine
import com.example.game.engine.GameSimulation
import com.example.game.engine.ObstacleEntity
import com.example.game.engine.ObstacleType
import com.example.game.engine.RunnerAnimState
import com.example.game.model.BiomeWorld
import com.example.game.model.GameScreen
import com.example.game.model.PowerUpType
import com.example.game.model.RunnerCharacter
import com.example.game.online.GameUidGenerator
import com.example.game.system.DeviceCapabilityChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSimulationTest {

    @Test
    fun allTenCharactersAndSevenBiomesAndSixPowerUpsPresent() {
        assertEquals(10, RunnerCharacter.entries.size)
        assertTrue(RunnerCharacter.entries.contains(RunnerCharacter.MADARA_UCHIHA))
        assertTrue(RunnerCharacter.entries.contains(RunnerCharacter.GOJO))
        assertTrue(RunnerCharacter.entries.contains(RunnerCharacter.KAKASHI))
        assertTrue(RunnerCharacter.entries.contains(RunnerCharacter.ITACHI_UCHIHA))
        assertEquals("Gojo Satoru", RunnerCharacter.GOJO.displayName)
        assertEquals("Kakashi Hatake", RunnerCharacter.KAKASHI.displayName)
        assertEquals(7, BiomeWorld.entries.size)
        assertEquals(6, PowerUpType.entries.size)
    }

    @Test
    fun ramGateBlocksTwoGbAndAllowsThreeGbPlusDevices() {
        val twoGbBytes = 2L * 1024L * 1024L * 1024L
        val threeGbUsableBytes = 2_650L * 1024L * 1024L
        val fourGbBytes = 4L * 1024L * 1024L * 1024L

        assertFalse(DeviceCapabilityChecker.isRamSupported(twoGbBytes))
        assertTrue(DeviceCapabilityChecker.isRamSupported(threeGbUsableBytes))
        assertTrue(DeviceCapabilityChecker.isRamSupported(fourGbBytes))
    }

    @Test
    fun gameUidGeneratorProducesDeterministicUniqueIds() {
        val uidA1 = GameUidGenerator.fromFirebaseUid("user_alpha_12345")
        val uidA2 = GameUidGenerator.fromFirebaseUid("user_alpha_12345")
        val uidB = GameUidGenerator.fromFirebaseUid("user_beta_98765")

        assertEquals(10, uidA1.length)
        assertTrue(uidA1.startsWith("SR"))
        assertEquals(uidA1, uidA2)
        assertNotEquals(uidA1, uidB)
        assertEquals("SR7K9M2X4P", GameUidGenerator.normalizeInput(" sr7k-9m2x 4p "))
    }

    @Test
    fun seededOnlineMatchProducesIdenticalOpeningWorld() {
        val soundA = SoundEngine().apply { soundEnabled.set(false); musicEnabled.set(false) }
        val soundB = SoundEngine().apply { soundEnabled.set(false); musicEnabled.set(false) }
        val simA = GameSimulation(soundA)
        val simB = GameSimulation(soundB)

        simA.startNewRun(seed = 4242, isOnlineMatch = true)
        simB.startNewRun(seed = 4242, isOnlineMatch = true)

        assertEquals(simA.obstacles.size, simB.obstacles.size)
        assertEquals(simA.trains.size, simB.trains.size)
        assertEquals(simA.coins.size, simB.coins.size)
        if (simA.obstacles.isNotEmpty()) {
            assertEquals(simA.obstacles.first().lane, simB.obstacles.first().lane)
            assertEquals(simA.obstacles.first().type, simB.obstacles.first().type)
        }
    }

    @Test
    fun swipeControlsMoveLanesJumpAndSlide() {
        val sound = SoundEngine().apply {
            soundEnabled.set(false)
            musicEnabled.set(false)
        }
        val sim = GameSimulation(sound)
        sim.startNewRun()
        assertEquals(GameScreen.PLAYING, sim.screen)
        assertEquals(0, sim.playerLane)

        sim.swipeLeft()
        assertEquals(-1, sim.playerLane)
        assertEquals(RunnerAnimState.TURNING_LEFT, sim.currentRunnerAnimState())
        sim.swipeRight()
        assertEquals(RunnerAnimState.TURNING_RIGHT, sim.currentRunnerAnimState())
        sim.swipeRight()
        assertEquals(1, sim.playerLane)

        sim.swipeUp()
        sim.step(0.05f)
        assertEquals(RunnerAnimState.JUMPING, sim.currentRunnerAnimState())
        assertTrue(sim.playerY > 0f)

        sim.swipeDown()
        assertTrue(sim.isSliding)
    }

    @Test
    fun policeChaseTriggersOnStumbleAndCatchesOnSecondHit() {
        val sound = SoundEngine().apply {
            soundEnabled.set(false)
            musicEnabled.set(false)
        }
        val sim = GameSimulation(sound)
        var gameOverCalled = false
        sim.onGameOver = { _, _, _, _, _ -> gameOverCalled = true }
        sim.startNewRun()

        // Let opening surge relax down below 0.55f without random hits
        repeat(150) {
            sim.trains.clear()
            sim.obstacles.clear()
            sim.powerUps.clear()
            sim.step(0.04f)
        }
        assertTrue(sim.policeProximity < 0.55f)

        // Place low barrier right in front of player -> first stumble triggers COLLISION_STUMBLE & brings police closer
        sim.obstacles.clear()
        sim.trains.clear()
        sim.obstacles.add(
            ObstacleEntity(id = 999L, lane = sim.playerLane, z = 0f, type = ObstacleType.LOW_BARRIER)
        )
        sim.step(0.02f)
        assertTrue(sim.policeProximity >= 0.70f)
        assertEquals(RunnerAnimState.COLLISION_STUMBLE, sim.currentRunnerAnimState())

        // Wait past brief invulnerability (1.15s) while police still close, then hit a second barrier
        repeat(35) { sim.step(0.04f) }
        sim.obstacles.add(
            ObstacleEntity(id = 1000L, lane = sim.playerLane, z = 0f, type = ObstacleType.LOW_BARRIER)
        )
        sim.step(0.02f)
        assertEquals(RunnerAnimState.FALLING_CAUGHT, sim.currentRunnerAnimState())

        // Advance through catch animation (~0.85s) -> Game Over callback fires & enters GAME_OVER_DOWN
        repeat(30) { sim.step(0.04f) }
        assertTrue(gameOverCalled)
        assertEquals(GameScreen.GAME_OVER, sim.screen)
        assertEquals(RunnerAnimState.GAME_OVER_DOWN, sim.currentRunnerAnimState())
    }

    @Test
    fun synchronizedOnlineSnapshotReflectsLiveState() {
        val sound = SoundEngine().apply {
            soundEnabled.set(false)
            musicEnabled.set(false)
        }
        val sim = GameSimulation(sound)
        sim.setSelectedCharacterState(RunnerCharacter.GOJO)
        assertEquals(RunnerCharacter.GOJO, sim.selectedCharacter)

        sim.startNewRun(seed = 9001, isOnlineMatch = true)
        sim.swipeRight()
        sim.step(0.04f)
        val snap = sim.captureOnlineTickSnapshot()
        assertEquals(1, snap.lane)
        assertTrue(snap.score >= 0)
        assertEquals(RunnerAnimState.TURNING_RIGHT.name, snap.animName)
    }
}
