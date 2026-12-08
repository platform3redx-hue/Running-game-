package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.GameOverReason
import com.example.game.model.GameUiState
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RunnerNavy
import com.example.ui.theme.RunnerNavyCard
import com.example.ui.theme.RunnerNavySurface
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold
import com.example.ui.theme.VioletSpark

@Composable
fun PauseOverlay(
    uiState: GameUiState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler(onBack = onResume)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RunnerNavy.copy(alpha = 0.68f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RunnerNavySurface,
            border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "PAUSED",
                    style = MaterialTheme.typography.displaySmall,
                    color = PureWhite
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundIconControlButton(
                        icon = if (uiState.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Sound Toggle",
                        tint = if (uiState.soundEnabled) ElectricCyan else MutedSlate,
                        onClick = onToggleSound,
                        testTag = "pause_sound_button"
                    )
                    RoundIconControlButton(
                        icon = Icons.Rounded.MusicNote,
                        contentDescription = "Music Toggle",
                        tint = if (uiState.musicEnabled) EmeraldBoost else MutedSlate,
                        onClick = onToggleMusic,
                        testTag = "pause_music_button"
                    )
                }

                ArcadeGradientButton(
                    text = stringResource(R.string.action_resume),
                    icon = Icons.Rounded.PlayArrow,
                    gradientColors = listOf(EmeraldBoost, Color(0xFF00B248)),
                    contentColor = RunnerNavy,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "resume_button"
                )

                ArcadeGradientButton(
                    text = stringResource(R.string.action_restart),
                    icon = Icons.Rounded.Refresh,
                    gradientColors = listOf(TurboGold, Color(0xFFFF8F00)),
                    contentColor = RunnerNavy,
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_restart_button"
                )

                ArcadeGradientButton(
                    text = stringResource(R.string.action_home),
                    icon = Icons.Rounded.Home,
                    gradientColors = listOf(RunnerNavyCard, Color(0xFF313B7A)),
                    contentColor = PureWhite,
                    onClick = onHome,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_home_button"
                )
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    uiState: GameUiState,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler(onBack = onHome)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RunnerNavy.copy(alpha = 0.74f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = RunnerNavySurface,
            border = BorderStroke(1.5.dp, ArcadeCoral.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = if (uiState.gameOverReason == GameOverReason.CAUGHT_BY_POLICE) {
                        Icons.Rounded.LocalPolice
                    } else {
                        Icons.Rounded.Train
                    },
                    contentDescription = null,
                    tint = ArcadeCoral,
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = if (uiState.gameOverReason == GameOverReason.CAUGHT_BY_POLICE) {
                        stringResource(R.string.label_caught)
                    } else {
                        stringResource(R.string.label_crashed)
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = PureWhite
                )

                if (uiState.isNewHighScore) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TurboGold
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = RunnerNavy, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.label_new_record),
                                style = MaterialTheme.typography.labelSmall,
                                color = RunnerNavy
                            )
                        }
                    }
                }

                // Stats grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox(
                        label = "SCORE",
                        value = uiState.score.toString(),
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        label = "COINS",
                        value = "+${uiState.runCoins}",
                        accent = TurboGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox(
                        label = "BEST SCORE",
                        value = maxOf(uiState.highScore, uiState.score).toString(),
                        accent = EmeraldBoost,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        label = "DISTANCE",
                        value = "${uiState.distanceMeters}m",
                        accent = SoftIce,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Runner: ${uiState.selectedCharacter.displayName} • World: ${uiState.currentBiome.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )

                val rival = uiState.onlineRival
                if (uiState.isOnlineMatch && rival != null) {
                    val resultText = when {
                        !rival.matchFinished && rival.rivalAlive -> "${rival.rivalName} is still running! (${rival.rivalScore} pts)"
                        uiState.score >= rival.rivalScore -> "2P ONLINE WINNER: YOU BEAT ${rival.rivalName.uppercase()}!"
                        else -> "2P RESULT: ${rival.rivalName.uppercase()} WINS (${rival.rivalScore} pts)"
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RunnerNavyCard,
                        border = BorderStroke(1.2.dp, VioletSpark.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_match_result_banner")
                    ) {
                        Text(
                            text = resultText,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (uiState.score >= rival.rivalScore && (!rival.rivalAlive || rival.matchFinished)) EmeraldBoost else TurboGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                ArcadeGradientButton(
                    text = stringResource(R.string.action_restart),
                    icon = Icons.Rounded.Refresh,
                    gradientColors = listOf(TurboGold, Color(0xFFFF8F00)),
                    contentColor = RunnerNavy,
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "restart_button"
                )

                ArcadeGradientButton(
                    text = stringResource(R.string.action_home),
                    icon = Icons.Rounded.Home,
                    gradientColors = listOf(ElectricCyan, Color(0xFF2563EB)),
                    contentColor = PureWhite,
                    onClick = onHome,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_button"
                )
            }
        }
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RunnerNavyCard,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
        }
    }
}
