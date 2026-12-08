package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

@Composable
fun SettingsScreen(
    uiState: GameUiState,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleAutoCycle: (Boolean) -> Unit,
    onResetStats: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showConfirmReset by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RoundIconControlButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTag = "settings_back_button"
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "SETTINGS & GUIDE",
                    style = MaterialTheme.typography.displaySmall,
                    color = PureWhite
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RunnerNavySurface.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "AUDIO & WORLD",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )

                    SettingsToggleRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = "10D Spatial Sound Effects",
                        subtitle = "Multi-harmonic stereo jumps, slides, coins, train horns, police whistle & K9 bark",
                        checked = uiState.soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        testTag = "settings_sound_switch"
                    )

                    SettingsToggleRow(
                        icon = Icons.Rounded.MusicNote,
                        title = "10D Ultra Arcade Beat",
                        subtitle = "Orbital stereo runner soundtrack with sub-bass & shimmer harmonics",
                        checked = uiState.musicEnabled,
                        onCheckedChange = { onToggleMusic() },
                        testTag = "settings_music_switch"
                    )

                    SettingsToggleRow(
                        icon = Icons.Rounded.Public,
                        title = "Auto-Cycle All 7 Worlds",
                        subtitle = "Transition seamlessly across Station, City, Village, Forest, Desert, Night & Snow",
                        checked = uiState.autoCycleBiomes,
                        onCheckedChange = onToggleAutoCycle,
                        testTag = "settings_autocycle_switch"
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RunnerNavySurface.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Swipe, contentDescription = null, tint = TurboGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SWIPE CONTROLS",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TurboGold
                        )
                    }
                    Text(
                        text = "• Swipe Left / Right: Switch railway lanes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIce
                    )
                    Text(
                        text = "• Swipe Up: Jump over barriers or ride ramps onto train roofs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIce
                    )
                    Text(
                        text = "• Swipe Down: Slide under high barriers or fast-fall midair",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIce
                    )
                    Text(
                        text = "• Police Chase: Hitting an obstacle brings the Officer & K9 closer—make a second mistake and they catch you!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RunnerNavySurface.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, EmeraldBoost.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "OFFLINE LOCAL SAVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBoost
                    )
                    Text(
                        text = "Runs played: ${uiState.totalRuns}  •  Best Score: ${uiState.highScore}  •  Coins: ${uiState.totalCoins}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "Graphics Tier: 10D Ultra • Device RAM: ${uiState.detectedRamLabel} (3 GB+ Verified)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    OutlinedButton(
                        onClick = { showConfirmReset = true },
                        border = BorderStroke(1.dp, ArcadeCoral.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_reset_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reset High Score & Coins")
                    }
                }
            }
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            title = { Text("Reset Local Stats?") },
            text = { Text("This will clear your saved high score, coins, and run count on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetStats()
                        showConfirmReset = false
                    }
                ) {
                    Text("Reset", color = ArcadeCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RunnerNavyCard.copy(alpha = 0.75f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = RunnerNavy,
                    checkedTrackColor = ElectricCyan
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
