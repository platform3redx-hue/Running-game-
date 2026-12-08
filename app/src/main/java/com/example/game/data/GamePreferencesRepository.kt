package com.example.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.BiomeWorld
import com.example.game.model.RunnerCharacter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "super_runner_save")

data class SavedProgress(
    val highScore: Int = 0,
    val totalCoins: Int = 0,
    val totalRuns: Int = 0,
    val selectedCharacter: RunnerCharacter = RunnerCharacter.MADARA_UCHIHA,
    val selectedStartBiome: BiomeWorld = BiomeWorld.RAILWAY_STATION,
    val autoCycleBiomes: Boolean = true,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val TOTAL_COINS = intPreferencesKey("total_coins")
        val TOTAL_RUNS = intPreferencesKey("total_runs")
        val SELECTED_CHARACTER = stringPreferencesKey("selected_character")
        val SELECTED_BIOME = stringPreferencesKey("selected_biome")
        val AUTO_CYCLE_BIOMES = booleanPreferencesKey("auto_cycle_biomes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
    }

    val savedProgressFlow: Flow<SavedProgress> = context.gameDataStore.data.map { prefs ->
        val charName = prefs[Keys.SELECTED_CHARACTER]
        val character = RunnerCharacter.entries.firstOrNull { it.name == charName }
            ?: RunnerCharacter.MADARA_UCHIHA
        val biomeName = prefs[Keys.SELECTED_BIOME]
        val biome = BiomeWorld.entries.firstOrNull { it.name == biomeName }
            ?: BiomeWorld.RAILWAY_STATION

        SavedProgress(
            highScore = prefs[Keys.HIGH_SCORE] ?: 0,
            totalCoins = prefs[Keys.TOTAL_COINS] ?: 0,
            totalRuns = prefs[Keys.TOTAL_RUNS] ?: 0,
            selectedCharacter = character,
            selectedStartBiome = biome,
            autoCycleBiomes = prefs[Keys.AUTO_CYCLE_BIOMES] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true
        )
    }

    suspend fun setSelectedCharacter(character: RunnerCharacter) {
        context.gameDataStore.edit { it[Keys.SELECTED_CHARACTER] = character.name }
    }

    suspend fun setSelectedStartBiome(biome: BiomeWorld) {
        context.gameDataStore.edit { it[Keys.SELECTED_BIOME] = biome.name }
    }

    suspend fun setAutoCycleBiomes(autoCycle: Boolean) {
        context.gameDataStore.edit { it[Keys.AUTO_CYCLE_BIOMES] = autoCycle }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun recordRunResult(score: Int, coinsCollected: Int) {
        context.gameDataStore.edit { prefs ->
            val currentHigh = prefs[Keys.HIGH_SCORE] ?: 0
            if (score > currentHigh) {
                prefs[Keys.HIGH_SCORE] = score
            }
            val currentCoins = prefs[Keys.TOTAL_COINS] ?: 0
            prefs[Keys.TOTAL_COINS] = currentCoins + coinsCollected
            val runs = prefs[Keys.TOTAL_RUNS] ?: 0
            prefs[Keys.TOTAL_RUNS] = runs + 1
        }
    }

    suspend fun resetStats() {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.HIGH_SCORE] = 0
            prefs[Keys.TOTAL_COINS] = 0
            prefs[Keys.TOTAL_RUNS] = 0
        }
    }
}
