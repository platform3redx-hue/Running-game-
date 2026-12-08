package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.model.PowerUpType
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RunnerNavy
import com.example.ui.theme.RunnerNavySurface
import com.example.ui.theme.TurboGold

@Composable
fun CoinBadge(
    coins: Int,
    modifier: Modifier = Modifier,
    testTag: String = "coin_counter"
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(50),
        color = RunnerNavySurface.copy(alpha = 0.88f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TurboGold.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Coins",
                tint = TurboGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite
            )
        }
    }
}

@Composable
fun HighScoreBadge(
    highScore: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("high_score_badge"),
        shape = RoundedCornerShape(50),
        color = RunnerNavySurface.copy(alpha = 0.88f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "High Score",
                tint = ElectricCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = highScore.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite
            )
        }
    }
}

@Composable
fun ArcadeGradientButton(
    text: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    contentColor: Color = RunnerNavy,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(58.dp)
            .shadow(10.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(gradientColors))
            .border(1.5.dp, PureWhite.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = contentColor
            )
        }
    }
}

@Composable
fun RoundIconControlButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = PureWhite,
    containerColor: Color = RunnerNavySurface.copy(alpha = 0.88f),
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.2.dp, PureWhite.copy(alpha = 0.28f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}

fun powerUpIcon(type: PowerUpType): ImageVector = when (type) {
    PowerUpType.COIN_MAGNET -> Icons.Rounded.Bolt
    PowerUpType.JETPACK -> Icons.Rounded.RocketLaunch
    PowerUpType.SUPER_SNEAKERS -> Icons.AutoMirrored.Rounded.DirectionsRun
    PowerUpType.DOUBLE_SCORE -> Icons.Rounded.AutoAwesome
    PowerUpType.HOVERBOARD -> Icons.Rounded.Skateboarding
    PowerUpType.SHIELD -> Icons.Rounded.Shield
}
