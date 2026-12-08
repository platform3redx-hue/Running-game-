package com.example.game.engine

import com.example.game.model.BiomeWorld
import com.example.game.model.PowerUpType

enum class ObstacleType {
    LOW_BARRIER,     // Jump over
    HIGH_BARRIER,    // Slide under
    FULL_ROADBLOCK,  // Switch lane or jump with Super Sneakers
    TUNNEL_PILLAR    // Tall pillar / arch divider
}

enum class TrainStyle {
    EXPRESS_BLUE,
    CARGO_ORANGE,
    METRO_CORAL,
    BULLET_CYAN,
    GOLD_LINE
}

data class TrainEntity(
    val id: Long,
    var lane: Int,            // -1, 0, 1
    var zFront: Float,        // Nearest Z to player (negative = ahead of player)
    val length: Float,
    val speedRelativeToWorld: Float, // 0 = parked, >0 = approaching player fast, <0 = moving forward
    val directionSign: Int,   // 1 = oncoming headlights facing player (+Z), -1 = departing
    val style: TrainStyle,
    val hasFrontRamp: Boolean
) {
    val zBack: Float get() = zFront - length
    val roofY: Float get() = 2.85f
}

data class ObstacleEntity(
    val id: Long,
    val lane: Int,
    var z: Float,
    val type: ObstacleType,
    var hit: Boolean = false
)

data class CoinEntity(
    val id: Long,
    var lane: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var collected: Boolean = false
)

data class PowerUpEntity(
    val id: Long,
    val lane: Int,
    var y: Float,
    var z: Float,
    val type: PowerUpType,
    var collected: Boolean = false
)

data class SceneryProp(
    val side: Int, // -1 left, +1 right
    val zOffset: Float,
    val xOffset: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val variant: Int,
    val r: Float,
    val g: Float,
    val b: Float
)

data class TrackChunk(
    val id: Long,
    var zStart: Float, // Closer Z (larger, e.g., -20)
    val length: Float, // e.g., 24f
    val biome: BiomeWorld,
    val hasTunnel: Boolean,
    val isStationPlatform: Boolean,
    val props: List<SceneryProp>
)

data class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var r: Float = 1f,
    var g: Float = 0.8f,
    var b: Float = 0.2f,
    var size: Float = 0.16f,
    var life: Float = 0f,
    var maxLife: Float = 0.5f,
    var active: Boolean = false
)

data class SnowFlake(
    var x: Float,
    var y: Float,
    var z: Float,
    var speedY: Float,
    var driftPhase: Float
)

enum class RunnerAnimState {
    IDLE_SHOWCASE,
    RUNNING,
    JUMPING,
    SLIDING,
    TURNING_LEFT,
    TURNING_RIGHT,
    COLLISION_STUMBLE,
    FALLING_CAUGHT,
    GAME_OVER_DOWN,
    JETPACK_FLY,
    HOVERBOARD_RIDE
}
