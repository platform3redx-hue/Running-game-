package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.system.RamCheckResult
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RunnerNavy
import com.example.ui.theme.RunnerNavyCard
import com.example.ui.theme.RunnerNavySurface
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold

@Composable
fun LowRamBlockedScreen(ramCheck: RamCheckResult) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(RunnerNavy, RunnerNavySurface, RunnerNavy))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RunnerNavyCard,
            border = BorderStroke(1.5.dp, ArcadeCoral.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("low_ram_blocked_card")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = "Insufficient RAM",
                    tint = ArcadeCoral,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "3 GB+ RAM REQUIRED",
                    style = MaterialTheme.typography.displaySmall,
                    color = TurboGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "This 10D Ultra Graphics edition requires at least ${ramCheck.minRequiredLabel} of device RAM to run smoothly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RunnerNavy.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Detected Device RAM: ${ramCheck.formattedRamGb} (Blocked on 2 GB or lower)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeCoral,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Please install and play on a 3 GB, 4 GB, 6 GB, or 8 GB+ RAM Android smartphone for full 10D+ visuals and online 2-player races.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIce,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
