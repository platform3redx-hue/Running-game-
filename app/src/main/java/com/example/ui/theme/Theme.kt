package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RunnerColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = RunnerNavy,
    primaryContainer = RunnerNavyCard,
    onPrimaryContainer = SoftIce,
    secondary = TurboGold,
    onSecondary = RunnerNavy,
    secondaryContainer = Color(0xFF3E3100),
    onSecondaryContainer = TurboGold,
    tertiary = ArcadeCoral,
    onTertiary = PureWhite,
    background = RunnerNavy,
    onBackground = PureWhite,
    surface = RunnerNavySurface,
    onSurface = PureWhite,
    surfaceVariant = RunnerNavyCard,
    onSurfaceVariant = MutedSlate,
    outline = Color(0xFF455196)
)

private val RunnerShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun SuperRunnerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RunnerColorScheme,
        typography = AppTypography,
        shapes = RunnerShapes,
        content = content
    )
}
