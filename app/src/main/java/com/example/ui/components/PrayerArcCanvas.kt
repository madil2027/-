package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive astrolabe-style solar arc visualizer showing the sun's live orbital progression
 * from Sunrise (الشروق) through Solar Noon (الزوال) to Maghrib (المغرب).
 */
@Composable
fun SolarArcCanvas(
    sunDayProgress: Float,
    isDaytime: Boolean,
    segmentProgress: Float,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "sunPulse").animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sunHalo"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
    ) {
        val horizontalPad = 24.dp.toPx()
        val arcWidth = (size.width - horizontalPad * 2).coerceAtLeast(10f)
        val horizonY = size.height - 16.dp.toPx()
        val arcRadiusX = arcWidth / 2f
        val arcRadiusY = (size.height - 30.dp.toPx()).coerceAtLeast(24f)
        val centerX = size.width / 2f

        // Draw subtle dashed horizon line
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(horizontalPad - 10.dp.toPx(), horizonY),
            end = Offset(size.width - horizontalPad + 10.dp.toPx(), horizonY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )

        val arcTopLeft = Offset(centerX - arcRadiusX, horizonY - arcRadiusY)
        val arcSize = Size(arcRadiusX * 2f, arcRadiusY * 2f)

        // Background full sky orbit track
        drawArc(
            color = Color.White.copy(alpha = 0.18f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Elapsed bright solar path
        val sweep = if (isDaytime) {
            180f * sunDayProgress.coerceIn(0f, 1f)
        } else {
            180f * segmentProgress.coerceIn(0f, 1f)
        }
        val activeBrush = Brush.horizontalGradient(
            colors = if (isDaytime) {
                listOf(GoldPrimary.copy(alpha = 0.55f), GoldBright, EmeraldGlow.copy(alpha = 0.85f))
            } else {
                listOf(Color(0xFF7B90C9).copy(alpha = 0.5f), EmeraldGlow.copy(alpha = 0.75f), GoldPrimary)
            }
        )
        drawArc(
            brush = activeBrush,
            startAngle = 180f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Zenith milestone tick
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = 3.dp.toPx(),
            center = Offset(centerX, horizonY - arcRadiusY)
        )
        // Sunrise & Maghrib horizon dots
        drawCircle(
            color = GoldBright.copy(alpha = 0.85f),
            radius = 3.5.dp.toPx(),
            center = Offset(centerX - arcRadiusX, horizonY)
        )
        drawCircle(
            color = Color(0xFFE08A5E),
            radius = 3.5.dp.toPx(),
            center = Offset(centerX + arcRadiusX, horizonY)
        )

        // Live Sun / Moon Orb along the elliptical path
        val effectiveProgress = if (isDaytime) sunDayProgress.coerceIn(0f, 1f) else segmentProgress.coerceIn(0f, 1f)
        val angleRad = PI - (effectiveProgress * PI)
        val orbX = centerX + arcRadiusX * cos(angleRad).toFloat()
        val orbY = horizonY - arcRadiusY * sin(angleRad).toFloat()

        val orbColor = if (isDaytime) GoldBright else Color(0xFFD5E4FF)
        val haloColor = if (isDaytime) GoldPrimary.copy(alpha = 0.34f) else EmeraldGlow.copy(alpha = 0.25f)

        drawCircle(
            color = haloColor,
            radius = 16.dp.toPx() * pulse,
            center = Offset(orbX, orbY)
        )
        drawCircle(
            color = orbColor.copy(alpha = 0.55f),
            radius = 9.5.dp.toPx(),
            center = Offset(orbX, orbY)
        )
        drawCircle(
            color = Color.White,
            radius = 5.5.dp.toPx(),
            center = Offset(orbX, orbY)
        )
    }
}
