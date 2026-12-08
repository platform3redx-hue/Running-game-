package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundEngine
import com.example.game.data.GamePreferencesRepository
import com.example.game.engine.GameSimulation
import com.example.game.model.BiomeWorld
import com.example.game.model.GameOverReason
import com.example.game.model.GameScreen
import com.example.game.model.GameUiState
import com.example.game.model.OnlineRivalHudState
import com.example.game.model.RunnerCharacter
import com.example.game.system.DeviceCapabilityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RunnerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = GamePreferencesRepository(application.applicationContext)
    val soundEngine = SoundEngine()
    val simulation = GameSimulation(soundEngine)
    val ramCheck = DeviceCapabilityChecker.checkRam(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState(detectedRamLabel = ramCheck.formattedRamGb))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        simulation.onHudUpdate = { hud ->
            _uiState.update { state ->
                state.copy(
                    score = hud.score,
                    runCoins = hud.runCoins,
                    distanceMeters = hud.distanceMeters,
                    multiplier = hud.multiplier,
                    currentBiome = hud.currentBiome,
                    policeProximity = hud.policeProximity,
                    isPoliceWarning = hud.isPoliceWarning,
                    activePowerUps = hud.activePowerUps,
                    showSwipeHint = hud.showSwipeHint
                )
            }
        }

        simulation.onGameOver = { finalScore, coinsEarned, distance, biome, reason ->
            viewModelScope.launch {
                val prevHigh = _uiState.value.highScore
                val isNewHigh = finalScore > prevHigh && finalScore > 0
                prefsRepo.recordRunResult(finalScore, coinsEarned)
                _uiState.update { state ->
                    state.copy(
                        screen = GameScreen.GAME_OVER,
                        score = finalScore,
                        runCoins = coinsEarned,
                        distanceMeters = distance,
                        currentBiome = biome,
                        isNewHighScore = isNewHigh,
                        gameOverReason = reason
                    )
                }
            }
        }

        viewModelScope.launch {
            prefsRepo.savedProgressFlow.collect { saved ->
                soundEngine.soundEnabled.set(saved.soundEnabled)
                soundEngine.musicEnabled.set(saved.musicEnabled)
                simulation.selectedCharacter = saved.selectedCharacter
                simulation.startBiome = saved.selectedStartBiome
                simulation.autoCycleBiomes = saved.autoCycleBiomes
                val currentScreen = _uiState.value.screen
                if (currentScreen != GameScreen.PLAYING &&
                    currentScreen != GameScreen.PAUSED &&
                    currentScreen != GameScreen.GAME_OVER
                ) {
                    simulation.resetShowcaseWorld()
                }
                _uiState.update { state ->
                    state.copy(
                        highScore = saved.highScore,
                        totalCoins = saved.totalCoins,
                        totalRuns = saved.totalRuns,
                        selectedCharacter = saved.selectedCharacter,
                        selectedStartBiome = saved.selectedStartBiome,
                        autoCycleBiomes = saved.autoCycleBiomes,
                        soundEnabled = saved.soundEnabled,
                        musicEnabled = saved.musicEnabled
                    )
                }
            }
        }
    }

    fun startRun() {
        soundEngine.playUiClick()
        _uiState.update {
            it.copy(
                screen = GameScreen.PLAYING,
                score = 0,
                runCoins = 0,
                distanceMeters = 0,
                isNewHighScore = false,
                activePowerUps = emptyList(),
                isOnlineMatch = false,
                onlineRival = null
            )
        }
        simulation.startNewRun(seed = null, isOnlineMatch = false)
    }

    fun startOnlineMatchRun(
        matchId: String,
        seed: Int,
        rivalName: String,
        rivalCharacter: RunnerCharacter
    ) {
        soundEngine.playUiClick()
        simulation.updateOnlineRival(
            active = true,
            character = rivalCharacter,
            lane = 1,
            y = 0f,
            distanceMeters = 0,
            animName = "RUNNING",
            alive = true
        )
        _uiState.update {
            it.copy(
                screen = GameScreen.PLAYING,
                score = 0,
                runCoins = 0,
                distanceMeters = 0,
                isNewHighScore = false,
                activePowerUps = emptyList(),
                isOnlineMatch = true,
                onlineRival = OnlineRivalHudState(
                    matchId = matchId,
                    rivalName = rivalName,
                    rivalScore = 0,
                    rivalDistance = 0,
                    rivalAlive = true,
                    rivalCharacter = rivalCharacter,
                    matchFinished = false,
                    isWinner = null
                )
            )
        }
        simulation.startNewRun(seed = seed, isOnlineMatch = true)
    }

    fun updateOnlineRivalState(
        matchId: String,
        rivalName: String,
        rivalCharacter: RunnerCharacter,
        lane: Int,
        y: Float,
        score: Int,
        distanceMeters: Int,
        animName: String,
        alive: Boolean,
        matchFinished: Boolean,
        isWinner: Boolean?
    ) {
        simulation.updateOnlineRival(
            active = true,
            character = rivalCharacter,
            lane = lane,
            y = y,
            distanceMeters = distanceMeters,
            animName = animName,
            alive = alive
        )
        _uiState.update { state ->
            if (!state.isOnlineMatch) state
            else state.copy(
                onlineRival = OnlineRivalHudState(
                    matchId = matchId,
                    rivalName = rivalName,
                    rivalScore = score,
                    rivalDistance = distanceMeters,
                    rivalAlive = alive,
                    rivalCharacter = rivalCharacter,
                    matchFinished = matchFinished,
                    isWinner = isWinner
                )
            )
        }
    }

    fun openCharacterSelect() {
        soundEngine.playUiClick()
        simulation.screen = GameScreen.CHARACTER_SELECT
        _uiState.update { it.copy(screen = GameScreen.CHARACTER_SELECT) }
    }

    fun openSettings() {
        soundEngine.playUiClick()
        simulation.screen = GameScreen.SETTINGS
        _uiState.update { it.copy(screen = GameScreen.SETTINGS) }
    }

    fun openOnlineHub() {
        soundEngine.playUiClick()
        simulation.screen = GameScreen.ONLINE_HUB
        _uiState.update { it.copy(screen = GameScreen.ONLINE_HUB, isOnlineMatch = false, onlineRival = null) }
    }

    fun navigateHome() {
        soundEngine.playUiClick()
        simulation.returnToMenu()
        _uiState.update { it.copy(screen = GameScreen.MAIN_MENU, isOnlineMatch = false, onlineRival = null) }
    }

    fun pauseGame() {
        if (_uiState.value.screen == GameScreen.PLAYING) {
            soundEngine.playUiClick()
            simulation.pauseRun()
            _uiState.update { it.copy(screen = GameScreen.PAUSED) }
        }
    }

    fun resumeGame() {
        if (_uiState.value.screen == GameScreen.PAUSED) {
            soundEngine.playUiClick()
            simulation.resumeRun()
            _uiState.update { it.copy(screen = GameScreen.PLAYING) }
        }
    }

    fun selectCharacter(character: RunnerCharacter) {
        soundEngine.playUiClick()
        simulation.selectedCharacter = character
        viewModelScope.launch {
            prefsRepo.setSelectedCharacter(character)
        }
    }

    fun selectStartBiome(biome: BiomeWorld) {
        soundEngine.playUiClick()
        simulation.startBiome = biome
        simulation.resetShowcaseWorld()
        viewModelScope.launch {
            prefsRepo.setSelectedStartBiome(biome)
        }
    }

    fun setAutoCycleBiomes(autoCycle: Boolean) {
        soundEngine.playUiClick()
        simulation.autoCycleBiomes = autoCycle
        viewModelScope.launch {
            prefsRepo.setAutoCycleBiomes(autoCycle)
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.soundEnabled.set(next)
        if (next) soundEngine.playUiClick()
        viewModelScope.launch {
            prefsRepo.setSoundEnabled(next)
        }
    }

    fun toggleMusic() {
        soundEngine.playUiClick()
        val next = !_uiState.value.musicEnabled
        soundEngine.musicEnabled.set(next)
        if (!next) {
            soundEngine.stopMusic()
        } else if (_uiState.value.screen == GameScreen.PLAYING) {
            soundEngine.startMusic()
        }
        viewModelScope.launch {
            prefsRepo.setMusicEnabled(next)
        }
    }

    fun resetLocalStats() {
        soundEngine.playUiClick()
        viewModelScope.launch {
            prefsRepo.resetStats()
        }
    }

    override fun onCleared() {
        soundEngine.shutdown()
        super.onCleared()
    }
}
