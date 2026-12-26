package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AlertMode
import com.example.domain.AsrMethod
import com.example.domain.CalculationMethod
import com.example.domain.HighLatitudeRule
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType
import com.example.domain.ThemeMode
import com.example.ui.MihrabUiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SettingsScreen(
    uiState: MihrabUiState,
    onOpenPrayerAlert: (PrayerType) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onSelectMethod: (CalculationMethod) -> Unit,
    onSelectAsrMethod: (AsrMethod) -> Unit,
    onSelectHighLatRule: (HighLatitudeRule) -> Unit,
    onUpdateCustomAngles: (Double, Double) -> Unit,
    onToggleRamadanPlus30: (Boolean) -> Unit,
    onUpdatePrayerOffset: (PrayerType, Int) -> Unit,
    onApplyPreAlertToAll: (Boolean, Int) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onUpdateHijriAdjust: (Int) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 660.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "الإعدادات ونظام التنبيهات",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Permissions status banner if Notification or Exact Alarm not granted
            if (!uiState.notificationPermissionGranted || !uiState.exactAlarmGranted) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text("تفعيل وصول الأذان في موعده الدقيق", style = MaterialTheme.typography.titleMedium)
                            }
                            if (!uiState.notificationPermissionGranted) {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("السماح بإشعارات الأذان")
                                }
                            }
                            if (!uiState.exactAlarmGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                    data = Uri.parse("package:${context.packageName}")
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.AlarmOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("تفعيل المنبهات الدقيقة من النظام")
                                }
                            }
                        }
                    }
                }
            }

            // Advanced Per-Prayer Adhan Sound & Pre-Alert Hub
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("أصوات الأذان والتنبيه المسبق لكل صلاة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "اضغط على أي صلاة لتخصيص صوت أذان مستقل لها (مكة، المدينة، القاهرة، الأقصى، أو نغمة من جهازك) وضبط دقائق التنبيه المسبق.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Quick apply pre-alert chips for all obligatory prayers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تطبيق مسبق للكل:", style = MaterialTheme.typography.labelMedium)
                            listOf(5, 10, 15, 20).forEach { m ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onApplyPreAlertToAll(true, m) },
                                    label = { Text("قبل $m د") }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        PrayerType.entries.forEach { prayer ->
                            val config = settings.prayerAlerts[prayer] ?: PrayerAlertConfig(prayer)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPrayerAlert(prayer) }
                                    .padding(vertical = 8.dp)
                                    .testTag("settings_alert_row_${prayer.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = if (config.mode == AlertMode.OFF) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prayer.arabicName, style = MaterialTheme.typography.titleMedium)
                                    val detail = buildString {
                                        append(if (config.mode == AlertMode.OFF) "مغلق" else config.activeSoundLabel)
                                        if (config.mode != AlertMode.OFF && config.preAlertEnabled) {
                                            append(" • قبلها بـ ${config.preAlertMinutes} د")
                                        }
                                    }
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Location Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLocationPicker)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الموقع والإحداثيات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${settings.location.name} (${settings.location.country})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                settings.location.formattedCoordinates,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                    }
                }
            }

            // Astronomical Calculation Method Selector
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("طريقة الحساب الفلكي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        CalculationMethod.entries.forEach { method ->
                            val selected = settings.calculationMethod == method
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectMethod(method) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = { onSelectMethod(method) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(method.arabicName, style = MaterialTheme.typography.bodyLarge)
                                    val angleText = if (method.ishaIntervalMinutes != null) {
                                        "الفجر ${method.fajrAngle}° • العشاء +${method.ishaIntervalMinutes} دقيقة"
                                    } else if (method == CalculationMethod.CUSTOM) {
                                        "الفجر ${settings.customFajrAngle}° • العشاء ${settings.customIshaAngle}°"
                                    } else {
                                        "الفجر ${method.fajrAngle}° • العشاء ${method.ishaAngle}°"
                                    }
                                    Text(
                                        "${method.region} • $angleText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Custom angle sliders
                        if (settings.calculationMethod == CalculationMethod.CUSTOM) {
                            var fajrDeg by remember(settings.customFajrAngle) { mutableDoubleStateOf(settings.customFajrAngle) }
                            var ishaDeg by remember(settings.customIshaAngle) { mutableDoubleStateOf(settings.customIshaAngle) }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("زاوية الفجر: ${String.format(java.util.Locale.US, "%.1f°", fajrDeg)}", style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = fajrDeg.toFloat(),
                                onValueChange = { fajrDeg = (it * 2).toInt() / 2.0 },
                                onValueChangeFinished = { onUpdateCustomAngles(fajrDeg, ishaDeg) },
                                valueRange = 12f..22f
                            )
                            Text("زاوية العشاء: ${String.format(java.util.Locale.US, "%.1f°", ishaDeg)}", style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = ishaDeg.toFloat(),
                                onValueChange = { ishaDeg = (it * 2).toInt() / 2.0 },
                                onValueChangeFinished = { onUpdateCustomAngles(fajrDeg, ishaDeg) },
                                valueRange = 12f..22f
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        // Asr Juristic Method
                        Text("مذهب حساب العصر", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsrMethod.entries.forEach { asr ->
                                FilterChip(
                                    selected = settings.asrMethod == asr,
                                    onClick = { onSelectAsrMethod(asr) },
                                    label = { Text(if (asr == AsrMethod.STANDARD) "الجمهور (1×)" else "الحنفي (2×)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // High-latitude rule
                        Text("قواعد خطوط العرض العليا", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HighLatitudeRule.entries.forEach { rule ->
                                FilterChip(
                                    selected = settings.highLatitudeRule == rule,
                                    onClick = { onSelectHighLatRule(rule) },
                                    label = { Text(rule.arabicName) }
                                )
                            }
                        }

                        // Ramadan +30 for Umm al-Qura
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("زيادة العشاء في رمضان (+30 د)", style = MaterialTheme.typography.bodyLarge)
                                Text("خاص بطريقة أم القرى (120 دقيقة بعد المغرب)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = settings.ramadanIshaPlus30, onCheckedChange = onToggleRamadanPlus30)
                        }
                    }
                }
            }

            // Manual Minute Offsets Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("التصحيح اليدوي للدقائق (احتياط)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        PrayerType.entries.forEach { prayer ->
                            val offset = settings.prayerOffsetsMinutes[prayer] ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(prayer.arabicName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onUpdatePrayerOffset(prayer, offset - 1) }) {
                                    Icon(Icons.Filled.Remove, contentDescription = "إنقاص دقيقة")
                                }
                                Text(
                                    text = if (offset >= 0) "+$offset د" else "$offset د",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (offset != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(onClick = { onUpdatePrayerOffset(prayer, offset + 1) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "زيادة دقيقة")
                                }
                            }
                        }
                    }
                }
            }

            // Appearance & Display Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("المظهر والتنسيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    label = { Text(mode.arabicName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نظام 24 ساعة", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = settings.use24HourFormat, onCheckedChange = onToggle24Hour)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تعديل التاريخ الهجري", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onUpdateHijriAdjust(settings.hijriAdjustmentDays - 1) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "إنقاص يوم")
                            }
                            Text(
                                text = "${if (settings.hijriAdjustmentDays >= 0) "+" else ""}${settings.hijriAdjustmentDays} يوم",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                            IconButton(onClick = { onUpdateHijriAdjust(settings.hijriAdjustmentDays + 1) }) {
                                Icon(Icons.Filled.Add, contentDescription = "زيادة يوم")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }
}
