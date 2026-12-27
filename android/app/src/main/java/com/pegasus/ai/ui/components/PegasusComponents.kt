package com.pegasus.ai.ui.components

import androidx.compose.animation.core.infiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pegasus.ai.R
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.theme.PegasusOrbBrush
import com.pegasus.ai.ui.theme.TextSecondary

@Composable
fun PegasusLogo(modifier: Modifier = Modifier, size: Dp = 96.dp) {
    Image(
        painter = painterResource(R.drawable.ic_pegasus_logo),
        contentDescription = "PEGASUS AI logo",
        modifier = modifier.size(size),
    )
}

/** Central animated AI orb with a pulsing glow and rotating arcs; waveform while listening. */
@Composable
fun AiOrb(listening: Boolean, thinking: Boolean, modifier: Modifier = Modifier, size: Dp = 180.dp) {
    val transition = infiniteTransition(label = "orb")
    val pulse by transition.animateFloat(0.75f, 1.05f, tween(1200), label = "pulse")
    val rotation by transition.animateFloat(0f, 360f, tween(8000), label = "rotation")

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = PegasusOrbBrush,
                radius = radius * pulse * if (thinking) 1f else 0.85f,
                alpha = if (thinking) 0.95f else 0.65f,
            )
            repeat(3) { index ->
                drawArc(
                    color = if (index % 2 == 0) GoldenYellow else Color(0xFFFF5A00),
                    startAngle = rotation + index * 120f,
                    sweepAngle = 60f,
                    topLeft = Offset(radius * 0.15f, radius * 0.15f),
                    size = Size(radius * 1.7f, radius * 1.7f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        if (listening) VoiceWaveform()
        else Text(
            text = if (thinking) "…" else "P",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1A0505),
        )
    }
}

@Composable
fun VoiceWaveform(modifier: Modifier = Modifier) {
    val transition = infiniteTransition(label = "wave")
    Row(
        modifier = modifier.height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(5) { index ->
            val barHeight by transition.animateFloat(
                8f, 36f, tween(400 + index * 120), label = "bar$index",
            )
            Canvas(modifier = Modifier.width(4.dp).height(barHeight.dp)) {
                drawLine(
                    color = Color(0xFF1A0505),
                    start = Offset(0f, 0f),
                    end = Offset(0f, size.height),
                )
            }
        }
    }
}

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = GoldenYellow)
            }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = GoldenYellow)
    }
}

@Composable
fun StatusLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
}
