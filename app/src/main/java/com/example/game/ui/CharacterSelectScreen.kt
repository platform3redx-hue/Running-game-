package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.model.GameUiState
import com.example.game.model.RunnerCharacter
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RunnerNavy
import com.example.ui.theme.RunnerNavyCard
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold

@Composable
fun CharacterSelectScreen(
    uiState: GameUiState,
    onSelectCharacter: (RunnerCharacter) -> Unit,
    onPlayWithSelected: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val selected = uiState.selectedCharacter

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        val gridHeight = if (maxHeight < 540.dp) 124.dp else 198.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top navigation bar + free roster badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundIconControlButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Menu",
                    onClick = onBack,
                    testTag = "characters_back_button"
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RunnerNavy.copy(alpha = 0.82f),
                    border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "3D VIEW • ALL FREE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom selector panel (keeps upper arena clear for full-body spinning 3D runner!)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RunnerNavy.copy(alpha = 0.90f),
                border = BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.20f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selected.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selected.title} • ${selected.description}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftIce,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldBoost.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, EmeraldBoost.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "FREE • UNLOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBoost,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.height(gridHeight)
                    ) {
                        items(RunnerCharacter.entries) { character ->
                            val isSelected = character == selected
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) {
                                            Brush.horizontalGradient(
                                                listOf(
                                                    character.primaryColor.copy(alpha = 0.95f),
                                                    character.accentColor.copy(alpha = 0.78f)
                                                )
                                            )
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(RunnerNavyCard, RunnerNavyCard)
                                            )
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) TurboGold else PureWhite.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectCharacter(character) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("character_card_${character.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(character.primaryColor)
                                            .border(2.dp, character.accentColor, CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = character.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "FREE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) TurboGold else EmeraldBoost
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = TurboGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ArcadeGradientButton(
                        text = "SELECT & RUN • ${selected.displayName.uppercase()}",
                        icon = Icons.Rounded.PlayArrow,
                        gradientColors = listOf(TurboGold, Color(0xFFFF8F00)),
                        contentColor = RunnerNavy,
                        onClick = onPlayWithSelected,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "character_play_button"
                    )
                }
            }
        }
    }
}
