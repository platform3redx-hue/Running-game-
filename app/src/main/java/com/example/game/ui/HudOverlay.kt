package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.model.GameUiState
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RunnerNavy
import com.example.ui.theme.RunnerNavySurface
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold
import com.example.ui.theme.VioletSpark

@Composable
fun HudOverlay(
    uiState: GameUiState,
    onPauseClick: () -> Unit
) {
    BackHandler(onBack = onPauseClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Row + Police Warning + Power-up Timers
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Score & Distance & Current Biome pill
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RunnerNavySurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("score_counter")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = uiState.score.toString().padStart(5, '0'),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "${uiState.distanceMeters}m • ${uiState.currentBiome.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftIce
                                    )
                                }
                                if (uiState.multiplier > 1) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = TurboGold
                                    ) {
                                        Text(
                                            text = "${uiState.multiplier}X",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RunnerNavy,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Coins + Pause button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CoinBadge(coins = uiState.runCoins, testTag = "hud_coin_counter")
                        RoundIconControlButton(
                            icon = Icons.Rounded.Pause,
                            contentDescription = "Pause Game",
                            onClick = onPauseClick,
                            testTag = "pause_button"
                        )
                    }
                }

                // Police Danger Alert Banner
                AnimatedVisibility(
                    visible = uiState.isPoliceWarning,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArcadeCoral.copy(alpha = 0.90f),
                        border = BorderStroke(1.5.dp, PureWhite.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("police_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalPolice,
                                contentDescription = "Police Warning",
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "POLICE & K9 RIGHT BEHIND YOU!",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureWhite,
                                modifier = Modifier.weight(1f)
                            )
                            LinearProgressIndicator(
                                progress = { uiState.policeProximity },
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = TurboGold,
                                trackColor = RunnerNavy.copy(alpha = 0.45f)
                            )
                        }
                    }
                }

                // 2-Player Online Rival Banner
                val rival = uiState.onlineRival
                if (uiState.isOnlineMatch && rival != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RunnerNavySurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.2.dp, VioletSpark.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_rival_hud_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "2P RIVAL: ${rival.rivalName} (${rival.rivalCharacter.displayName})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan
                                )
                                Text(
                                    text = "Score: ${rival.rivalScore} • ${rival.rivalDistance}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (rival.rivalAlive) ElectricCyan.copy(alpha = 0.22f) else ArcadeCoral.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = if (rival.rivalAlive) "RACING" else "CAUGHT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rival.rivalAlive) ElectricCyan else ArcadeCoral,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Active Power-Up Chips
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(0.56f)
                ) {
                    uiState.activePowerUps.forEach { power ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RunnerNavySurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, power.type.badgeColor.copy(alpha = 0.8f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = powerUpIcon(power.type),
                                    contentDescription = power.type.displayName,
                                    tint = power.type.badgeColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = power.type.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    LinearProgressIndicator(
                                        progress = { power.progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = power.type.badgeColor,
                                        trackColor = RunnerNavy
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Swipe Hint during opening stretch
            AnimatedVisibility(
                visible = uiState.showSwipeHint,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(RunnerNavy.copy(alpha = 0.72f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "SWIPE LEFT/RIGHT • UP TO JUMP • DOWN TO SLIDE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TurboGold
                    )
                }
            }
        }
    }
}
