package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.game.engine.RunnerGlSurfaceView
import com.example.game.model.GameScreen
import com.example.game.online.GoogleAuthHelper
import com.example.game.online.OnlineRepository
import com.example.game.online.OnlineSessionCoordinator
import com.example.game.online.OnlineViewModel
import com.example.game.online.authStateFlow
import com.example.game.ui.CharacterSelectScreen
import com.example.game.ui.GameOverOverlay
import com.example.game.ui.HudOverlay
import com.example.game.ui.LowRamBlockedScreen
import com.example.game.ui.MainMenuScreen
import com.example.game.ui.OnlineHubScreen
import com.example.game.ui.PauseOverlay
import com.example.game.ui.RunnerViewModel
import com.example.game.ui.SettingsScreen
import com.example.ui.theme.SuperRunnerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    private val viewModel: RunnerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuperRunnerTheme {
                val ramCheck = remember { viewModel.ramCheck }
                if (!ramCheck.isSupported) {
                    LowRamBlockedScreen(ramCheck = ramCheck)
                    return@SuperRunnerTheme
                }

                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val authScope = rememberCoroutineScope()
                val credentialManager = remember { CredentialManager.create(this@MainActivity) }
                val currentUser by remember { Firebase.auth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                LaunchedEffect(Unit) {
                    GoogleAuthHelper.attemptAutoSignIn(
                        context = this@MainActivity,
                        credentialManager = credentialManager,
                        onAuthSuccess = {},
                        onUnauthenticated = {},
                        scope = authScope
                    )
                }

                // Scope OnlineViewModel strictly inside authenticated key(uid); zero Firestore work when null
                val activeOnlineViewModel: OnlineViewModel? = currentUser?.let { user ->
                    key(user.uid) {
                        val onlineVm: OnlineViewModel = viewModel(
                            key = user.uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    OnlineViewModel(OnlineRepository(app), user.uid)
                                }
                            }
                        )
                        OnlineSessionCoordinator(
                            user = user,
                            runnerViewModel = viewModel,
                            onlineViewModel = onlineVm,
                            uiState = uiState
                        )
                        onlineVm
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    RunnerGlSurfaceView(
                        simulation = viewModel.simulation,
                        modifier = Modifier.fillMaxSize()
                    )

                    when (uiState.screen) {
                        GameScreen.MAIN_MENU -> MainMenuScreen(
                            uiState = uiState,
                            onPlayClick = viewModel::startRun,
                            onOnlineClick = viewModel::openOnlineHub,
                            onCharactersClick = viewModel::openCharacterSelect,
                            onSettingsClick = viewModel::openSettings,
                            onToggleSound = viewModel::toggleSound,
                            onSelectStartBiome = viewModel::selectStartBiome
                        )
                        GameScreen.CHARACTER_SELECT -> CharacterSelectScreen(
                            uiState = uiState,
                            onSelectCharacter = viewModel::selectCharacter,
                            onPlayWithSelected = viewModel::startRun,
                            onBack = viewModel::navigateHome
                        )
                        GameScreen.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onToggleSound = viewModel::toggleSound,
                            onToggleMusic = viewModel::toggleMusic,
                            onToggleAutoCycle = viewModel::setAutoCycleBiomes,
                            onResetStats = viewModel::resetLocalStats,
                            onBack = viewModel::navigateHome
                        )
                        GameScreen.ONLINE_HUB -> OnlineHubScreen(
                            uiState = uiState,
                            currentUser = currentUser,
                            onlineViewModel = activeOnlineViewModel,
                            onBack = viewModel::navigateHome
                        )
                        GameScreen.PLAYING -> HudOverlay(
                            uiState = uiState,
                            onPauseClick = viewModel::pauseGame
                        )
                        GameScreen.PAUSED -> PauseOverlay(
                            uiState = uiState,
                            onResume = viewModel::resumeGame,
                            onRestart = viewModel::startRun,
                            onToggleSound = viewModel::toggleSound,
                            onToggleMusic = viewModel::toggleMusic,
                            onHome = viewModel::navigateHome
                        )
                        GameScreen.GAME_OVER -> GameOverOverlay(
                            uiState = uiState,
                            onRestart = viewModel::startRun,
                            onHome = viewModel::navigateHome
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.pauseGame()
    }
}
