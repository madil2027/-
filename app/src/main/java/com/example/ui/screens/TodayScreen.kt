package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AlertMode
import com.example.domain.AstronomicalEngine
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType
import com.example.ui.MihrabUiState
import com.example.ui.components.SolarArcCanvas
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AsrBottom
import com.example.ui.theme.AsrTop
import com.example.ui.theme.DhuhrBottom
import com.example.ui.theme.DhuhrTop
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.FajrBottom
import com.example.ui.theme.FajrTop
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IshaBottom
import com.example.ui.theme.IshaTop
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MaghribBottom
import com.example.ui.theme.MaghribTop
import com.example.ui.theme.SunriseBottom
import com.example.ui.theme.SunriseTop
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    uiState: MihrabUiState,
    onOpenLocationPicker: () -> Unit,
    onRefreshGps: () -> Unit,
    onOpenPrayerAlert: (PrayerType) -> Unit,
    onQuickCycleAlert: (PrayerType) -> Unit,
    modifier: Modifier = Modifier
) {
    val schedule = uiState.todaySchedule ?: return
    val nextState = uiState.nextPrayerState
    val solar = uiState.solarTelemetry
    val settings = uiState.settings

    val skyColors = when (nextState?.previousPrayer ?: PrayerType.ISHA) {
        PrayerType.FAJR -> FajrTop to FajrBottom
        PrayerType.SUNRISE -> SunriseTop to SunriseBottom
        PrayerType.DHUHR -> DhuhrTop to DhuhrBottom
        PrayerType.ASR -> AsrTop to AsrBottom
        PrayerType.MAGHRIB -> MaghribTop to MaghribBottom
        PrayerType.ISHA -> IshaTop to IshaBottom
    }
    val topSky by animateColorAsState(skyColors.first, label = "topSky")
    val bottomSky by animateColorAsState(skyColors.second, label = "bottomSky")

    val gregorianDate = SimpleDateFormat("EEEE، d MMMM yyyy", Locale.forLanguageTag("ar"))
        .format(Date(uiState.nowMillis))

    val isDaytime = solar != null && solar.currentAltitudeDeg > -0.833

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Celestial Card with Mosque Horizon Artwork & Live Solar Arc
            item(key = "hero") {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_mosque_sky)
                } else null

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_hero_mosque_sky,
                            contentDescription = stringResource(R.string.cd_hero_sky),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                        )
                        // Atmospheric dynamic time-of-day gradient veil for crisp legibility
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            topSky.copy(alpha = 0.80f),
                                            bottomSky.copy(alpha = 0.62f),
                                            Color(0xFF06161B).copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top Bar: App Title + Location Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = GoldBright
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.36f),
                                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .clickable(onClick = onOpenLocationPicker)
                                            .testTag("location_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = stringResource(R.string.cd_location_button),
                                                tint = GoldBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = settings.location.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = onRefreshGps,
                                        modifier = Modifier.testTag("hero_gps_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MyLocation,
                                            contentDescription = stringResource(R.string.cd_refresh_gps),
                                            tint = if (settings.location.isFromGps) EmeraldGlow else Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Dates & Calculation Method Badge
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = schedule.hijriDate.formattedArabic,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                    color = GoldBright
                                )
                                Text(
                                    text = "$gregorianDate  •  ${settings.calculationMethod.shortName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }

                            // Countdown Block
                            if (nextState != null) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.Black.copy(alpha = 0.34f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (nextState.isNextDay) "الصلاة القادمة (غداً)" else "الصلاة القادمة",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = EmeraldGlow
                                            )
                                            Text(
                                                text = nextState.nextPrayer.arabicName,
                                                style = MaterialTheme.typography.headlineLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = AstronomicalEngine.formatEpochTime(
                                                    nextState.nextPrayerEpochMillis,
                                                    settings.location.timeZoneId,
                                                    settings.use24HourFormat
                                                ),
                                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = GoldBright
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "المتبقي للأذان",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                            Text(
                                                text = AstronomicalEngine.formatCountdown(nextState.remainingMillis),
                                                style = MaterialTheme.typography.displayMedium,
                                                color = GoldBright,
                                                modifier = Modifier.testTag("next_prayer_countdown")
                                            )
                                        }
                                    }
                                }
                            }

                            // Live Solar Arc Visualization
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                SolarArcCanvas(
                                    sunDayProgress = solar?.sunDayProgress ?: 0f,
                                    isDaytime = isDaytime,
                                    segmentProgress = nextState?.segmentProgress ?: 0f
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الشروق ${AstronomicalEngine.formatMinutes(schedule.entries.getValue(PrayerType.SUNRISE).timeMinutesFromMidnight, settings.use24HourFormat)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = "ارتفاع الشمس ${String.format(Locale.US, "%.1f°", solar?.currentAltitudeDeg ?: 0.0)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = GoldBright.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = "المغرب ${AstronomicalEngine.formatMinutes(schedule.entries.getValue(PrayerType.MAGHRIB).timeMinutesFromMidnight, settings.use24HourFormat)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Coordinates & Elevation subtle strip
            item(key = "coords_strip") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLocationPicker)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = settings.location.formattedCoordinates,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "ارتفاع ${settings.location.elevationMeters.toInt()} م",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Section Title for Prayer Cards
            item(key = "section_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مواقيت الصلاة اليوم",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "اضغط على الصلاة لضبط صوت الأذان",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Prayer Time Rows with per-prayer Adhan Sound & Pre-Alert Summary
            itemsIndexed(PrayerType.entries, key = { _, p -> p.name }) { index, prayer ->
                val entry = schedule.entries.getValue(prayer)
                val alertConfig = settings.prayerAlerts[prayer] ?: PrayerAlertConfig(prayer)
                val isNext = nextState?.nextPrayer == prayer && !nextState.isNextDay
                val isPassed = entry.epochMillis <= uiState.nowMillis

                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + slideInVertically { it / (index + 2) }
                ) {
                    PrayerRowCard(
                        prayer = prayer,
                        timeText = AstronomicalEngine.formatMinutes(
                            entry.timeMinutesFromMidnight,
                            settings.use24HourFormat
                        ),
                        alertConfig = alertConfig,
                        isNext = isNext,
                        isPassed = isPassed,
                        onOpenAlertSettings = { onOpenPrayerAlert(prayer) },
                        onQuickToggleAlert = { onQuickCycleAlert(prayer) }
                    )
                }
            }

            // Islamic Night Divisions Card (الثلث الأول • منتصف الليل • الثلث الأخير)
            item(key = "night_divisions") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NightsStay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "أثلاث الليل الشرعية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "مدة الليل: ${AstronomicalEngine.formatDurationArabic(schedule.nightDurationMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NightDivisionPill(
                                label = "نهاية الثلث الأول",
                                time = AstronomicalEngine.formatEpochTime(
                                    schedule.firstThirdEndEpochMillis,
                                    settings.location.timeZoneId,
                                    settings.use24HourFormat
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            NightDivisionPill(
                                label = "منتصف الليل",
                                time = AstronomicalEngine.formatEpochTime(
                                    schedule.islamicMidnightEpochMillis,
                                    settings.location.timeZoneId,
                                    settings.use24HourFormat
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            NightDivisionPill(
                                label = "الثلث الأخير",
                                time = AstronomicalEngine.formatEpochTime(
                                    schedule.lastThirdStartEpochMillis,
                                    settings.location.timeZoneId,
                                    settings.use24HourFormat
                                ),
                                highlighted = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerRowCard(
    prayer: PrayerType,
    timeText: String,
    alertConfig: PrayerAlertConfig,
    isNext: Boolean,
    isPassed: Boolean,
    onOpenAlertSettings: () -> Unit,
    onQuickToggleAlert: () -> Unit
) {
    val containerColor = when {
        isNext -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isNext -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val contentAlpha = if (isPassed && !isNext) 0.65f else 1f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(if (isNext) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAlertSettings)
            .testTag("prayer_card_${prayer.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = prayerIcon(prayer),
                    contentDescription = null,
                    tint = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = prayer.arabicName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold
                    )
                    if (isNext) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "القادمة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Subtitle showing active sound & pre-alert minutes!
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val soundLabel = when (alertConfig.mode) {
                        AlertMode.ADHAN -> alertConfig.activeSoundLabel
                        AlertMode.CHIME -> "نغمة هادئة"
                        AlertMode.SILENT -> "إشعار صامت"
                        AlertMode.OFF -> "التنبيه متوقف"
                    }
                    Text(
                        text = soundLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (alertConfig.mode != AlertMode.OFF && alertConfig.preAlertEnabled) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Alarm,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "-${alertConfig.preAlertMinutes} د",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = timeText,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                fontWeight = FontWeight.Bold
            )

            IconButton(
                onClick = onQuickToggleAlert,
                modifier = Modifier.testTag("prayer_bell_${prayer.name.lowercase()}")
            ) {
                val icon = when (alertConfig.mode) {
                    AlertMode.ADHAN -> Icons.Filled.GraphicEq
                    AlertMode.CHIME -> Icons.Filled.NotificationsActive
                    AlertMode.SILENT -> Icons.Outlined.Notifications
                    AlertMode.OFF -> Icons.Filled.NotificationsOff
                }
                val tint = when (alertConfig.mode) {
                    AlertMode.ADHAN -> MaterialTheme.colorScheme.primary
                    AlertMode.CHIME -> MaterialTheme.colorScheme.secondary
                    AlertMode.SILENT -> MaterialTheme.colorScheme.onSurfaceVariant
                    AlertMode.OFF -> MaterialTheme.colorScheme.outline
                }
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_alert_settings),
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun NightDivisionPill(
    label: String,
    time: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = time,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun prayerIcon(prayer: PrayerType): ImageVector = when (prayer) {
    PrayerType.FAJR -> Icons.Outlined.WbTwilight
    PrayerType.SUNRISE -> Icons.Filled.WbTwilight
    PrayerType.DHUHR -> Icons.Filled.WbSunny
    PrayerType.ASR -> Icons.Filled.LightMode
    PrayerType.MAGHRIB -> Icons.Filled.WbTwilight
    PrayerType.ISHA -> Icons.Filled.Bedtime
}
