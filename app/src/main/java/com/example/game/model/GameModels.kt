package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class RunnerCharacter(
    val displayName: String,
    val title: String,
    val description: String,
    val primaryColor: Color,
    val accentColor: Color,
    val r: Float,
    val g: Float,
    val b: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float
) {
    SHADOW_WARRIOR(
        displayName = "Shadow Warrior",
        title = "Dark Fantasy Blade",
        description = "Armored phantom sprinter with glowing violet visor and shadow cape.",
        primaryColor = Color(0xFF4A2574),
        accentColor = Color(0xFFB5179E),
        r = 0.22f, g = 0.14f, b = 0.38f,
        accentR = 0.85f, accentG = 0.18f, accentB = 0.92f
    ),
    FUNNY_HERO(
        displayName = "Funny Hero",
        title = "Propeller Ace",
        description = "Bouncy cartoon champion sporting a spinning propeller cap and grin.",
        primaryColor = Color(0xFFFF9F1C),
        accentColor = Color(0xFF2EC4B6),
        r = 1.0f, g = 0.62f, b = 0.12f,
        accentR = 0.18f, accentG = 0.85f, accentB = 0.78f
    ),
    SUPER_KID(
        displayName = "Super Kid",
        title = "Turbo Prodigy",
        description = "Fearless young hero in cobalt suit with a streaming crimson cape.",
        primaryColor = Color(0xFF2563EB),
        accentColor = Color(0xFFEF4444),
        r = 0.16f, g = 0.44f, b = 0.95f,
        accentR = 0.96f, accentG = 0.22f, accentB = 0.25f
    ),
    INFINITY_MASTER(
        displayName = "Infinity Master",
        title = "Arcane Sorcerer",
        description = "White-haired mystic floating with luminous cyan runes and arcane halo.",
        primaryColor = Color(0xFF0EA5E9),
        accentColor = Color(0xFFE0F2FE),
        r = 0.12f, g = 0.65f, b = 0.92f,
        accentR = 0.85f, accentG = 0.96f, accentB = 1.0f
    ),
    SILVER_NINJA(
        displayName = "Silver Ninja",
        title = "Steel Shinobi",
        description = "Masked silver ninja with trailing crimson scarf and twin katana hilts.",
        primaryColor = Color(0xFF94A3B8),
        accentColor = Color(0xFFE11D48),
        r = 0.72f, g = 0.78f, b = 0.86f,
        accentR = 0.92f, accentG = 0.14f, accentB = 0.30f
    ),
    DARK_LEGEND(
        displayName = "Dark Legend",
        title = "Molten Knight",
        description = "Horned obsidian legend glowing with molten gold armor seams.",
        primaryColor = Color(0xFF1E293B),
        accentColor = Color(0xFFF59E0B),
        r = 0.14f, g = 0.16f, b = 0.22f,
        accentR = 1.0f, accentG = 0.72f, accentB = 0.08f
    ),
    MADARA_UCHIHA(
        displayName = "Madara Uchiha",
        title = "Clan Legend",
        description = "Spiky dark mane, crimson war plates, scarlet eye glow & violet aura halo.",
        primaryColor = Color(0xFF991B1B),
        accentColor = Color(0xFFA855F7),
        r = 0.62f, g = 0.10f, b = 0.14f,
        accentR = 0.68f, accentG = 0.28f, accentB = 0.98f
    ),
    GOJO(
        displayName = "Gojo Satoru",
        title = "Six-Eyes Master",
        description = "Silver-white hair, sleek black blindfold & orbiting Limitless cyan spheres.",
        primaryColor = Color(0xFF1E293B),
        accentColor = Color(0xFF38BDF8),
        r = 0.14f, g = 0.16f, b = 0.24f,
        accentR = 0.22f, accentG = 0.88f, accentB = 1.0f
    ),
    KAKASHI(
        displayName = "Kakashi Hatake",
        title = "Lightning Shinobi",
        description = "Swept silver hair, tactical green vest, face mask & crackling blue lightning palm.",
        primaryColor = Color(0xFF15803D),
        accentColor = Color(0xFF38BDF8),
        r = 0.14f, g = 0.46f, b = 0.24f,
        accentR = 0.25f, accentG = 0.85f, accentB = 1.0f
    ),
    ITACHI_UCHIHA(
        displayName = "Itachi Uchiha",
        title = "Crimson Mirage",
        description = "Obsidian high-collar cloak with crimson clouds & blazing scarlet eyes.",
        primaryColor = Color(0xFF111827),
        accentColor = Color(0xFFEF4444),
        r = 0.10f, g = 0.11f, b = 0.15f,
        accentR = 0.98f, accentG = 0.16f, accentB = 0.22f
    )
}

enum class BiomeWorld(
    val displayName: String,
    val badgeColor: Color,
    val skyR: Float,
    val skyG: Float,
    val skyB: Float,
    val groundR: Float,
    val groundG: Float,
    val groundB: Float,
    val trackBedR: Float,
    val trackBedG: Float,
    val trackBedB: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val isNight: Boolean = false
) {
    RAILWAY_STATION(
        displayName = "Grand Station",
        badgeColor = Color(0xFF38BDF8),
        skyR = 0.42f, skyG = 0.76f, skyB = 0.98f,
        groundR = 0.82f, groundG = 0.79f, groundB = 0.72f,
        trackBedR = 0.32f, trackBedG = 0.34f, trackBedB = 0.40f,
        accentR = 0.96f, accentG = 0.45f, accentB = 0.18f
    ),
    MODERN_CITY(
        displayName = "Modern City",
        badgeColor = Color(0xFF6366F1),
        skyR = 0.50f, skyG = 0.80f, skyB = 0.98f,
        groundR = 0.48f, groundG = 0.52f, groundB = 0.58f,
        trackBedR = 0.28f, trackBedG = 0.30f, trackBedB = 0.36f,
        accentR = 0.18f, accentG = 0.78f, accentB = 0.95f
    ),
    VILLAGE_TRACKS(
        displayName = "Sunny Village",
        badgeColor = Color(0xFFF59E0B),
        skyR = 0.48f, skyG = 0.84f, skyB = 0.98f,
        groundR = 0.40f, groundG = 0.74f, groundB = 0.34f,
        trackBedR = 0.44f, trackBedG = 0.38f, trackBedB = 0.32f,
        accentR = 0.95f, accentG = 0.36f, accentB = 0.32f
    ),
    GREEN_FOREST(
        displayName = "Emerald Forest",
        badgeColor = Color(0xFF22C55E),
        skyR = 0.44f, skyG = 0.82f, skyB = 0.88f,
        groundR = 0.22f, groundG = 0.62f, groundB = 0.26f,
        trackBedR = 0.36f, trackBedG = 0.31f, trackBedB = 0.24f,
        accentR = 0.98f, accentG = 0.82f, accentB = 0.22f
    ),
    DESERT_RAILWAY(
        displayName = "Canyon Desert",
        badgeColor = Color(0xFFEA580C),
        skyR = 0.96f, skyG = 0.72f, skyB = 0.44f,
        groundR = 0.90f, groundG = 0.68f, groundB = 0.38f,
        trackBedR = 0.52f, trackBedG = 0.36f, trackBedB = 0.24f,
        accentR = 0.20f, accentG = 0.68f, accentB = 0.32f
    ),
    NIGHT_CITY(
        displayName = "Neon Night City",
        badgeColor = Color(0xFFEC4899),
        skyR = 0.06f, skyG = 0.07f, skyB = 0.20f,
        groundR = 0.10f, groundG = 0.12f, groundB = 0.24f,
        trackBedR = 0.16f, trackBedG = 0.18f, trackBedB = 0.28f,
        accentR = 0.98f, accentG = 0.20f, accentB = 0.75f,
        isNight = true
    ),
    SNOW_WORLD(
        displayName = "Frosty Peaks",
        badgeColor = Color(0xFF06B6D4),
        skyR = 0.72f, skyG = 0.89f, skyB = 0.99f,
        groundR = 0.92f, groundG = 0.96f, groundB = 1.00f,
        trackBedR = 0.44f, trackBedG = 0.50f, trackBedB = 0.60f,
        accentR = 0.20f, accentG = 0.84f, accentB = 0.98f
    )
}

enum class PowerUpType(
    val displayName: String,
    val durationSec: Float,
    val badgeColor: Color,
    val r: Float,
    val g: Float,
    val b: Float
) {
    COIN_MAGNET(
        displayName = "Magnet",
        durationSec = 10f,
        badgeColor = Color(0xFFEF4444),
        r = 0.96f, g = 0.20f, b = 0.28f
    ),
    JETPACK(
        displayName = "Jetpack",
        durationSec = 7f,
        badgeColor = Color(0xFFF97316),
        r = 1.00f, g = 0.52f, b = 0.08f
    ),
    SUPER_SNEAKERS(
        displayName = "Sneakers",
        durationSec = 12f,
        badgeColor = Color(0xFF22C55E),
        r = 0.15f, g = 0.90f, b = 0.42f
    ),
    DOUBLE_SCORE(
        displayName = "2X Score",
        durationSec = 12f,
        badgeColor = Color(0xFF3B82F6),
        r = 0.20f, g = 0.58f, b = 1.00f
    ),
    HOVERBOARD(
        displayName = "Hoverboard",
        durationSec = 15f,
        badgeColor = Color(0xFFA855F7),
        r = 0.75f, g = 0.25f, b = 0.98f
    ),
    SHIELD(
        displayName = "Shield",
        durationSec = 14f,
        badgeColor = Color(0xFF06B6D4),
        r = 0.05f, g = 0.88f, b = 0.98f
    )
}

enum class GameScreen {
    MAIN_MENU,
    CHARACTER_SELECT,
    SETTINGS,
    ONLINE_HUB,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class GameOverReason {
    CAUGHT_BY_POLICE,
    TRAIN_COLLISION
}

data class ActivePowerUpStatus(
    val type: PowerUpType,
    val remainingSec: Float,
    val totalSec: Float
) {
    val progress: Float get() = (remainingSec / totalSec).coerceIn(0f, 1f)
}

data class OnlineRivalHudState(
    val matchId: String = "",
    val rivalName: String = "",
    val rivalScore: Int = 0,
    val rivalDistance: Int = 0,
    val rivalAlive: Boolean = true,
    val rivalCharacter: RunnerCharacter = RunnerCharacter.GOJO,
    val matchFinished: Boolean = false,
    val isWinner: Boolean? = null
)

data class GameUiState(
    val screen: GameScreen = GameScreen.MAIN_MENU,
    val selectedCharacter: RunnerCharacter = RunnerCharacter.MADARA_UCHIHA,
    val selectedStartBiome: BiomeWorld = BiomeWorld.RAILWAY_STATION,
    val currentBiome: BiomeWorld = BiomeWorld.RAILWAY_STATION,
    val autoCycleBiomes: Boolean = true,
    val score: Int = 0,
    val runCoins: Int = 0,
    val totalCoins: Int = 0,
    val highScore: Int = 0,
    val totalRuns: Int = 0,
    val distanceMeters: Int = 0,
    val multiplier: Int = 1,
    val policeProximity: Float = 0.25f,
    val isPoliceWarning: Boolean = false,
    val activePowerUps: List<ActivePowerUpStatus> = emptyList(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val isNewHighScore: Boolean = false,
    val gameOverReason: GameOverReason = GameOverReason.CAUGHT_BY_POLICE,
    val showSwipeHint: Boolean = true,
    val detectedRamLabel: String = "3.0+ GB",
    val isOnlineMatch: Boolean = false,
    val onlineRival: OnlineRivalHudState? = null
)
