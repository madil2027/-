package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompassCanvas(
    deviceHeadingDeg: Double,
    qiblaTrueBearingDeg: Double,
    sunAzimuthDeg: Double,
    isAligned: Boolean,
    modifier: Modifier = Modifier
) {
    // Shortest continuous rotation delta to avoid 359° -> 0° spin-back
    val targetDialRotation = (-deviceHeadingDeg).toFloat()
    val dialRotation by animateFloatAsState(
        targetValue = targetDialRotation,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "compassDialRotation"
    )

    val ringColor by animateColorAsState(
        targetValue = if (isAligned) EmeraldGlow else GoldPrimary,
        label = "alignmentRingColor"
    )

    val textMeasurer = rememberTextMeasurer()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outline
    val compassCd = stringResource(R.string.cd_qibla_compass)
    val kaabaCd = stringResource(R.string.cd_kaaba_emblem)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(8.dp)
            .semantics { contentDescription = compassCd },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2f) - 10.dp.toPx()

            // Outer ambient glow halo when aligned
            if (isAligned) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmeraldGlow.copy(alpha = 0.30f), Color.Transparent),
                        center = center,
                        radius = radius * 1.15f
                    ),
                    radius = radius * 1.15f,
                    center = center
                )
            }

            // Dial base background circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = 0.96f),
                        Color(0xFF071C20)
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Outer astrolabe double rings
            drawCircle(
                color = ringColor.copy(alpha = if (isAligned) 0.95f else 0.55f),
                radius = radius,
                center = center,
                style = Stroke(width = if (isAligned) 4.dp.toPx() else 2.dp.toPx())
            )
            drawCircle(
                color = outlineColor.copy(alpha = 0.45f),
                radius = radius * 0.80f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = outlineColor.copy(alpha = 0.25f),
                radius = radius * 0.56f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Rotating compass rose (True North aligned to -deviceHeading)
            rotate(degrees = dialRotation, pivot = center) {
                for (deg in 0 until 360 step 5) {
                    val rad = (deg - 90) * PI / 180.0
                    val isCardinal = deg % 90 == 0
                    val isMajor = deg % 30 == 0
                    val innerR = when {
                        isCardinal -> radius * 0.83f
                        isMajor -> radius * 0.87f
                        else -> radius * 0.92f
                    }
                    val strokeW = when {
                        isCardinal -> 2.8.dp.toPx()
                        isMajor -> 1.8.dp.toPx()
                        else -> 1.dp.toPx()
                    }
                    val tickColor = when {
                        deg == 0 -> Color(0xFFE86F68) // North marker in warm coral
                        isMajor -> GoldPrimary.copy(alpha = 0.85f)
                        else -> Color.White.copy(alpha = 0.26f)
                    }
                    drawLine(
                        color = tickColor,
                        start = Offset(
                            center.x + (innerR * cos(rad)).toFloat(),
                            center.y + (innerR * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (radius * 0.97f * cos(rad)).toFloat(),
                            center.y + (radius * 0.97f * sin(rad)).toFloat()
                        ),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                // Cardinal letters (Arabic)
                val cardinals = listOf(
                    0 to ("ش" to Color(0xFFE86F68)),
                    90 to ("ق" to GoldBright),
                    180 to ("ج" to onSurface.copy(alpha = 0.8f)),
                    270 to ("غ" to onSurface.copy(alpha = 0.8f))
                )
                cardinals.forEach { (angle, pair) ->
                    val (label, col) = pair
                    val rad = (angle - 90) * PI / 180.0
                    val textR = radius * 0.72f
                    val measured = textMeasurer.measure(
                        label,
                        style = TextStyle(
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = col
                        )
                    )
                    val tx = center.x + (textR * cos(rad)).toFloat() - measured.size.width / 2f
                    val ty = center.y + (textR * sin(rad)).toFloat() - measured.size.height / 2f
                    drawText(measured, topLeft = Offset(tx, ty))
                }

                // Decorative 8-point Islamic geometric star in center
                val starR = radius * 0.34f
                for (i in 0 until 8) {
                    val a1 = (i * 45) * PI / 180.0
                    val a2 = ((i + 3) * 45) * PI / 180.0
                    drawLine(
                        color = GoldPrimary.copy(alpha = 0.14f),
                        start = Offset(center.x + (starR * cos(a1)).toFloat(), center.y + (starR * sin(a1)).toFloat()),
                        end = Offset(center.x + (starR * cos(a2)).toFloat(), center.y + (starR * sin(a2)).toFloat()),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Current Sun Azimuth golden orb marker on compass perimeter
                val sunRad = (sunAzimuthDeg - 90.0) * PI / 180.0
                val sunX = center.x + (radius * 0.89f * cos(sunRad)).toFloat()
                val sunY = center.y + (radius * 0.89f * sin(sunRad)).toFloat()
                drawCircle(color = GoldBright.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = Offset(sunX, sunY))
                drawCircle(color = GoldBright, radius = 4.5.dp.toPx(), center = Offset(sunX, sunY))

                // Qibla golden pointer needle pointing to exact Kaaba true bearing
                rotate(degrees = qiblaTrueBearingDeg.toFloat(), pivot = center) {
                    val needlePath = Path().apply {
                        moveTo(center.x, center.y - radius * 0.86f)
                        lineTo(center.x + 12.dp.toPx(), center.y - radius * 0.25f)
                        lineTo(center.x, center.y - radius * 0.35f)
                        lineTo(center.x - 12.dp.toPx(), center.y - radius * 0.25f)
                        close()
                    }
                    drawPath(
                        path = needlePath,
                        brush = Brush.verticalGradient(
                            colors = if (isAligned) {
                                listOf(EmeraldGlow, GoldBright)
                            } else {
                                listOf(GoldBright, GoldPrimary)
                            },
                            startY = center.y - radius * 0.86f,
                            endY = center.y
                        )
                    )
                    // Fine glowing line from center to Qibla tip
                    drawLine(
                        color = ringColor.copy(alpha = 0.9f),
                        start = center,
                        end = Offset(center.x, center.y - radius * 0.86f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Fixed top phone-heading chevron marker
            val topChevron = Path().apply {
                moveTo(center.x, center.y - radius - 8.dp.toPx())
                lineTo(center.x - 9.dp.toPx(), center.y - radius + 7.dp.toPx())
                lineTo(center.x + 9.dp.toPx(), center.y - radius + 7.dp.toPx())
                close()
            }
            drawPath(topChevron, color = ringColor)
        }

        // Kaaba medallion centered inside the astrolabe compass
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_kaaba_medallion)
        } else null

        val kaabaAngleRad = ((qiblaTrueBearingDeg + dialRotation) - 90.0) * PI / 180.0
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .graphicsLayer {
                    shadowElevation = if (isAligned) 16f else 6f
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = R.drawable.img_kaaba_medallion,
                contentDescription = kaabaCd,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
