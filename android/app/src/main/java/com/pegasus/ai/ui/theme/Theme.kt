package com.pegasus.ai.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PegasusColorScheme = darkColorScheme(
    primary = GoldenYellow,
    onPrimary = PegasusBlack,
    secondary = FireOrange,
    onSecondary = PegasusBlack,
    tertiary = BloodRed,
    background = PegasusBlack,
    onBackground = TextPrimary,
    surface = PegasusSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1D1214),
    onSurfaceVariant = TextSecondary,
    error = Color(0xFFFF6B6B),
)

val PegasusFireBrush = Brush.linearGradient(
    colors = listOf(DeepRed, FireOrange, GoldenYellow)
)

val PegasusOrbBrush = Brush.radialGradient(
    colors = listOf(PaleGold, FireOrange, DeepRed, Color.Transparent)
)

@Composable
fun PegasusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PegasusColorScheme,
        content = content,
    )
}

/** Glassmorphism card: translucent gold-tinted surface with a glowing border. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    androidx.compose.material3.Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(
                1.dp,
                Brush.linearGradient(listOf(GoldenYellow.copy(alpha = 0.5f), FireOrange.copy(alpha = 0.2f))),
                RoundedCornerShape(20.dp),
            )
            .background(Color(0x661A0F10)),
        shape = RoundedCornerShape(20.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        content()
    }
}
