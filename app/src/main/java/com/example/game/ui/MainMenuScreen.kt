package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.BiomeWorld
import com.example.game.model.GameUiState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RunnerNavy
import com.example.ui.theme.RunnerNavyCard
import com.example.ui.theme.RunnerNavySurface
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold
import com.example.ui.theme.VioletSpark

@Composable
fun MainMenuScreen(
    uiState: GameUiState,
    onPlayClick: () -> Unit,
    onOnlineClick: () -> Unit,
    onCharactersClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectStartBiome: (BiomeWorld) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Subtle top & bottom scrims so live 3D character & passing tracks stay visible in center
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: High Score + Coins + Sound + Settings
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HighScoreBadge(highScore = uiState.highScore)
                        CoinBadge(coins = uiState.totalCoins, testTag = "menu_total_coins")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundIconControlButton(
                            icon = if (uiState.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Toggle Sound",
                            tint = if (uiState.soundEnabled) ElectricCyan else Color(0xFF9EA8D1),
                            onClick = onToggleSound,
                            testTag = "menu_sound_button"
                        )
                        RoundIconControlButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            onClick = onSettingsClick,
                            testTag = "settings_button"
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Game Title Banner
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = RunnerNavy.copy(alpha = 0.68f),
                    border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SUPER RUNNER",
                            style = MaterialTheme.typography.displayLarge,
                            color = TurboGold
                        )
                        Text(
                            text = "10D ULTRA WORLD",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ElectricCyan
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = uiState.selectedCharacter.primaryColor.copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = uiState.selectedCharacter.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldBoost.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, EmeraldBoost.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "10D+ • ${uiState.detectedRamLabel} RAM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBoost,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Deck (keeps center open for 3D character showcase!)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RunnerNavy.copy(alpha = 0.84f),
                border = BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (uiState.autoCycleBiomes) "Start World (Auto-Cycles All 7)" else "World (Locked)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SoftIce
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(BiomeWorld.entries) { biome ->
                            val selected = biome == uiState.selectedStartBiome
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) biome.badgeColor else RunnerNavyCard.copy(alpha = 0.85f)
                                    )
                                    .clickable { onSelectStartBiome(biome) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("biome_chip_${biome.name.lowercase()}")
                            ) {
                                Text(
                                    text = biome.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) RunnerNavy else PureWhite
                                )
                            }
                        }
                    }

                    ArcadeGradientButton(
                        text = stringResource(R.string.action_play),
                        icon = Icons.Rounded.PlayArrow,
                        gradientColors = listOf(TurboGold, Color(0xFFFF8F00)),
                        contentColor = RunnerNavy,
                        onClick = onPlayClick,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "play_button"
                    )

                    ArcadeGradientButton(
                        text = "ONLINE UID & 2P RACE",
                        icon = Icons.Rounded.Public,
                        gradientColors = listOf(VioletSpark, Color(0xFF7C3AED)),
                        contentColor = PureWhite,
                        onClick = onOnlineClick,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "online_hub_button"
                    )

                    ArcadeGradientButton(
                        text = "FREE RUNNERS (10/10)",
                        icon = Icons.Rounded.Groups,
                        gradientColors = listOf(ElectricCyan, Color(0xFF2563EB)),
                        contentColor = PureWhite,
                        onClick = onCharactersClick,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "characters_button"
                    )
                }
            }
        }
    }
}
