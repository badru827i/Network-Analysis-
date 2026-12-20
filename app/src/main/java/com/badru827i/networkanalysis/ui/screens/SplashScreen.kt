package com.badru827i.networkanalysis.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.badru827i.networkanalysis.ui.components.StatusPill
import com.badru827i.networkanalysis.ui.theme.ElectricBlue
import com.badru827i.networkanalysis.ui.theme.Indigo500
import com.badru827i.networkanalysis.ui.theme.LocalGlassPalette
import com.badru827i.networkanalysis.ui.theme.PurpleNeon
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val glass = LocalGlassPalette.current
    var revealed by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.78f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "splash_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "splash_alpha"
    )

    LaunchedEffect(Unit) {
        revealed = true
        delay(1250L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(logoScale)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Indigo500.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(listOf(ElectricBlue, Indigo500, PurpleNeon)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.linearGradient(listOf(ElectricBlue, PurpleNeon)),
                        radius = w * 0.44f,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val wave = Path().apply {
                        moveTo(w * 0.14f, h * 0.56f)
                        lineTo(w * 0.30f, h * 0.56f)
                        lineTo(w * 0.41f, h * 0.24f)
                        lineTo(w * 0.54f, h * 0.78f)
                        lineTo(w * 0.67f, h * 0.42f)
                        lineTo(w * 0.86f, h * 0.42f)
                    }
                    drawPath(
                        path = wave,
                        brush = Brush.horizontalGradient(listOf(ElectricBlue, PurpleNeon)),
                        style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(
                        color = ElectricBlue,
                        radius = 3.5.dp.toPx(),
                        center = Offset(w * 0.50f, h * 0.06f)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Network Analysis",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = glass.textPrimary
            )

            Spacer(Modifier.height(8.dp))

            StatusPill(
                label = "UI/UX 3.0",
                color = ElectricBlue,
                showPulse = true
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Precision Diagnostics & Security Telemetry",
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary
            )
        }
    }
}
