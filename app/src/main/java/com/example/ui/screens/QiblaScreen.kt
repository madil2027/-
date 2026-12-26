package com.example.ui.screens

import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AstronomicalEngine
import com.example.ui.MihrabUiState
import com.example.ui.components.QiblaCompassCanvas
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.abs

@Composable
fun QiblaScreen(
    uiState: MihrabUiState,
    onStartCompass: () -> Unit,
    onStopCompass: () -> Unit,
    onToggleTrueNorth: (Boolean) -> Unit,
    onOpenLocationPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qibla = uiState.qiblaInfo
    val reading = uiState.compassReading
    val settings = uiState.settings
    val haptic = LocalHapticFeedback.current

    DisposableEffect(Unit) {
        onStartCompass()
        onDispose { onStopCompass() }
    }

    val activeHeading = if (settings.useTrueNorthCompass) {
        reading.trueAzimuthDeg
    } else {
        reading.magneticAzimuthDeg
    }
    val qiblaBearing = qibla?.trueBearingDeg ?: 0.0
    val signedDelta = AstronomicalEngine.signedAngularDifference(qiblaBearing, activeHeading)
    val absDelta = abs(signedDelta)
    val isAligned = reading.hasCompassSensor && absDelta <= 3.0

    // Trigger tactile confirmation when user aligns with the Qibla
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val badgeColor by animateColorAsState(
        targetValue = when {
            isAligned -> EmeraldGlow.copy(alpha = 0.2f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "qiblaStatusColor"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "بوصلة القبلة الفلكية",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = onOpenLocationPicker
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${settings.location.name} • ${settings.location.formattedCoordinates}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                        }
                    }
                }
            }

            // Alignment Status Pill
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor,
                    border = BorderStroke(
                        1.5.dp,
                        if (isAligned) EmeraldGlow else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("qibla_alignment_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isAligned) Icons.Filled.CheckCircle else Icons.Filled.Explore,
                            contentDescription = null,
                            tint = if (isAligned) EmeraldGlow else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        val guidanceText = when {
                            !reading.hasCompassSensor -> "زاوية القبلة الدقيقة من الشمال الجغرافي: ${String.format(Locale.US, "%.1f°", qiblaBearing)}"
                            isAligned -> "أنت تتجه نحو الكعبة المشرفة تماماً"
                            signedDelta > 0 -> "أدر الهاتف ${String.format(Locale.US, "%.0f°", absDelta)} باتجاه اليمين"
                            else -> "أدر الهاتف ${String.format(Locale.US, "%.0f°", absDelta)} باتجاه اليسار"
                        }
                        Text(
                            text = guidanceText,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isAligned) EmeraldGlow else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // True vs Magnetic North Toggle
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = settings.useTrueNorthCompass,
                        onClick = { onToggleTrueNorth(true) },
                        label = { Text("الشمال الحقيقي (فلكي)") },
                        modifier = Modifier.testTag("north_true_chip")
                    )
                    FilterChip(
                        selected = !settings.useTrueNorthCompass,
                        onClick = { onToggleTrueNorth(false) },
                        label = { Text("الشمال المغناطيسي") },
                        modifier = Modifier.testTag("north_magnetic_chip")
                    )
                }
            }

            // Astrolabe Compass Canvas
            item {
                QiblaCompassCanvas(
                    deviceHeadingDeg = activeHeading,
                    qiblaTrueBearingDeg = qiblaBearing,
                    sunAzimuthDeg = qibla?.sunAzimuthDeg ?: 180.0,
                    isAligned = isAligned,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                )
            }

            // Primary Telemetry Cards (2x2 grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            title = "زاوية القبلة",
                            value = String.format(Locale.US, "%.2f°", qiblaBearing),
                            subtitle = AstronomicalEngine.arabicCompassDirection(qiblaBearing),
                            icon = Icons.Filled.NearMe,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            title = "المسافة لمكة",
                            value = "${String.format(Locale.US, "%,.0f", qibla?.distanceKm ?: 0.0)} كم",
                            subtitle = "مسار الدائرة العظمى",
                            icon = Icons.Filled.LocationOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            title = "سمت الشمس الآن",
                            value = String.format(Locale.US, "%.1f°", qibla?.sunAzimuthDeg ?: 0.0),
                            subtitle = "فرق عن القبلة: ${String.format(Locale.US, "%.1f°", qibla?.sunQiblaDeltaDeg ?: 0.0)}",
                            icon = Icons.Filled.WbSunny,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            title = "الانحراف المغناطيسي",
                            value = String.format(Locale.US, "%+.2f°", reading.magneticDeclinationDeg),
                            subtitle = if (settings.useTrueNorthCompass) "مُصحح تلقائياً" else "غير مطبق",
                            icon = Icons.Filled.Explore,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Sensor calibration notice if needed
            if (!reading.hasCompassSensor || reading.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CompassCalibration,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (!reading.hasCompassSensor) {
                                    "جهازك لا يحتوي على مستشعر بوصلة نشط؛ يمكنك تحديد القبلة باستخدام زاوية الشمال الحقيقي (${String.format(Locale.US, "%.1f°", qiblaBearing)}) أو مطابقة اتجاه الشمس."
                                } else {
                                    "دقة الحساس المغناطيسي منخفضة؛ يُنصح بتحريك الهاتف على شكل رقم 8 في الهواء بعيداً عن المعادن."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.size(8.dp)) }
        }
    }
}

@Composable
private fun TelemetryTile(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
