package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AstronomicalEngine
import com.example.domain.CalculationMethod
import com.example.domain.DailyPrayerSchedule
import com.example.domain.PrayerType
import com.example.ui.MihrabUiState
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TwilightCopper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarAstronomyScreen(
    uiState: MihrabUiState,
    onShiftMonth: (Int) -> Unit,
    onSelectMethod: (CalculationMethod) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val settings = uiState.settings
    val solar = uiState.solarTelemetry
    val today = uiState.todaySchedule

    val (selMonth, selYear) = uiState.selectedMonthYear
    val monthTitle = remember(selMonth, selYear) {
        val c = Calendar.getInstance().apply { set(selYear, selMonth - 1, 1) }
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("ar")).format(c.time)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "المرصد الفلكي والتقويم",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${settings.location.name} • ${settings.calculationMethod.arabicName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("البيانات الفلكية") },
                        icon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("مقارنة الطرق") },
                        icon = { Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("الجدول الشهري") },
                        icon = { Icon(Icons.Filled.Timeline, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    // Live Solar Ephemeris Cards
                    if (solar != null && today != null) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AstroMetricCard(
                                        label = "اليوم اليولياني (JD)",
                                        value = String.format(Locale.US, "%.3f", solar.julianDay),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AstroMetricCard(
                                        label = "ميل الشمس (Declination)",
                                        value = String.format(Locale.US, "%+.2f°", solar.solarDeclinationDeg),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AstroMetricCard(
                                        label = "معادلة الزمن (EoT)",
                                        value = String.format(Locale.US, "%+.2f د", solar.equationOfTimeMinutes),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AstroMetricCard(
                                        label = "وقت الزوال (Solar Noon)",
                                        value = AstronomicalEngine.formatMinutes(today.solarNoonMinutes, settings.use24HourFormat),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AstroMetricCard(
                                        label = "ارتفاع الشمس الحالي",
                                        value = String.format(Locale.US, "%.2f°", solar.currentAltitudeDeg),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AstroMetricCard(
                                        label = "سمت الشمس (Azimuth)",
                                        value = String.format(Locale.US, "%.1f°", solar.currentAzimuthDeg),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Day vs Night Balance Bar
                        item {
                            val totalMin = (today.daylightDurationMinutes + today.nightDurationMinutes).coerceAtLeast(1.0)
                            val dayRatio = (today.daylightDurationMinutes / totalMin).toFloat().coerceIn(0f, 1f)
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("توازن النهار والليل اليوم", style = MaterialTheme.typography.titleMedium)
                                    LinearProgressIndicator(
                                        progress = { dayRatio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp),
                                        color = GoldBright,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "النهار: ${AstronomicalEngine.formatDurationArabic(today.daylightDurationMinutes)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = GoldBright
                                        )
                                        Text(
                                            "الليل: ${AstronomicalEngine.formatDurationArabic(today.nightDurationMinutes)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EmeraldGlow
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Monthly Prayer Curve Chart
                    if (uiState.monthSchedules.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "منحنى تغير المواقيت خلال $monthTitle",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    MonthlyPrayerCurvesCanvas(
                                        schedules = uiState.monthSchedules,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        LegendDot("الفجر", EmeraldGlow)
                                        LegendDot("الظهر", GoldBright)
                                        LegendDot("المغرب", TwilightCopper)
                                        LegendDot("العشاء", Color(0xFF7EA6FF))
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Text(
                            text = "قارن أوقات الفجر والمغرب والعشاء لليوم حسب مختلف الهيئات الفلكية، واضغط على أي طريقة لاعتمادها مباشرة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(uiState.methodComparisons, key = { it.methodUsed.name }) { sched ->
                        val isActive = sched.methodUsed == settings.calculationMethod
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                if (isActive) 1.5.dp else 1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectMethod(sched.methodUsed) }
                                .testTag("compare_method_${sched.methodUsed.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            sched.methodUsed.arabicName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            sched.methodUsed.region,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                "مفعّلة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MiniTimeCol("الفجر", AstronomicalEngine.formatMinutes(sched.entries.getValue(PrayerType.FAJR).timeMinutesFromMidnight, settings.use24HourFormat))
                                    MiniTimeCol("الظهر", AstronomicalEngine.formatMinutes(sched.entries.getValue(PrayerType.DHUHR).timeMinutesFromMidnight, settings.use24HourFormat))
                                    MiniTimeCol("العصر", AstronomicalEngine.formatMinutes(sched.entries.getValue(PrayerType.ASR).timeMinutesFromMidnight, settings.use24HourFormat))
                                    MiniTimeCol("المغرب", AstronomicalEngine.formatMinutes(sched.entries.getValue(PrayerType.MAGHRIB).timeMinutesFromMidnight, settings.use24HourFormat))
                                    MiniTimeCol("العشاء", AstronomicalEngine.formatMinutes(sched.entries.getValue(PrayerType.ISHA).timeMinutesFromMidnight, settings.use24HourFormat))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onShiftMonth(-1) },
                                    modifier = Modifier.testTag("prev_month_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الشهر السابق")
                                }
                                Text(
                                    text = monthTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { onShiftMonth(1) },
                                    modifier = Modifier.testTag("next_month_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "الشهر التالي")
                                }
                            }
                        }
                    }

                    // Table header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("اليوم", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.6f), textAlign = TextAlign.Center)
                            Text("الفجر", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("الظهر", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("العصر", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("المغرب", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("العشاء", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        }
                    }

                    items(uiState.monthSchedules, key = { "${it.year}-${it.month}-${it.day}" }) { row ->
                        val isToday = today != null && row.year == today.year && row.month == today.month && row.day == today.day
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.surface,
                            border = if (isToday) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.day}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(0.6f),
                                    textAlign = TextAlign.Center
                                )
                                listOf(
                                    PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA
                                ).forEach { p ->
                                    Text(
                                        text = AstronomicalEngine.formatMinutes(
                                            row.entries.getValue(p).timeMinutesFromMidnight,
                                            use24Hour = true
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun AstroMetricCard(
    label: String,
    value: String,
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
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MiniTimeCol(label: String, time: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            time,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(50))
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MonthlyPrayerCurvesCanvas(
    schedules: List<DailyPrayerSchedule>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        if (schedules.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val pad = 12.dp.toPx()

        // Horizontal reference grid lines (0h, 6h, 12h, 18h, 24h)
        for (i in 0..4) {
            val y = pad + (h - pad * 2) * (i / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val series = listOf(
            PrayerType.FAJR to EmeraldGlow,
            PrayerType.DHUHR to GoldBright,
            PrayerType.MAGHRIB to TwilightCopper,
            PrayerType.ISHA to Color(0xFF7EA6FF)
        )

        series.forEach { (prayer, color) ->
            val path = Path()
            schedules.forEachIndexed { idx, sched ->
                val x = w * (idx.toFloat() / (schedules.size - 1).coerceAtLeast(1))
                val minutes = sched.entries.getValue(prayer).timeMinutesFromMidnight
                val normalized = (minutes / 1440.0).coerceIn(0.0, 1.0).toFloat()
                val y = (h - pad) - normalized * (h - pad * 2)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
