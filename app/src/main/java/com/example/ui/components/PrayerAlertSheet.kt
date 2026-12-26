package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AdhanSoundOption
import com.example.domain.AlertMode
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

/**
 * Advanced per-prayer notification bottom sheet allowing independent Adhan sound selection
 * (bundled maqam tracks, system alarm, or custom device ringtone), preview playback,
 * pre-prayer reminder minutes, volume, vibration, and silent-mode override.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerAlertSheet(
    prayer: PrayerType,
    initialConfig: PrayerAlertConfig,
    playingSoundKey: String?,
    onDismiss: () -> Unit,
    onSave: (PrayerAlertConfig) -> Unit,
    onPreviewSound: (soundId: String, customUri: String?, volume: Int, overrideSilent: Boolean, tagKey: String) -> Unit,
    onStopPreview: () -> Unit,
    onTestAdhan: (PrayerAlertConfig) -> Unit,
    onTestPreAlert: (PrayerAlertConfig) -> Unit,
    onApplySoundToAll: (soundId: String, customUri: String?, customTitle: String?) -> Unit
) {
    val context = LocalContext.current
    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                }.getOrNull() ?: "نغمة مخصصة"
                draft = draft.copy(
                    soundId = AdhanSoundOption.CUSTOM_URI_ID,
                    customSoundUri = uri.toString(),
                    customSoundTitle = title,
                    mode = AlertMode.ADHAN
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تنبيه صلاة ${prayer.arabicName}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "خصص صوت الأذان والتنبيه المسبق لهذه الصلاة بشكل مستقل",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Alert Mode Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نمط التنبيه",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlertMode.entries.forEach { mode ->
                        val selected = draft.mode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { draft = draft.copy(mode = mode) },
                            label = { Text(mode.shortLabel) },
                            leadingIcon = {
                                val icon = when (mode) {
                                    AlertMode.ADHAN -> Icons.Filled.GraphicEq
                                    AlertMode.CHIME -> Icons.Outlined.Notifications
                                    AlertMode.SILENT -> Icons.Filled.NotificationsActive
                                    AlertMode.OFF -> Icons.Filled.NotificationsOff
                                }
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("alert_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Pre-Prayer Reminder Section
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text(
                                    text = "تنبيه مسبق قبل الأذان",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (draft.preAlertEnabled) {
                                        "تذكير قبل ${draft.preAlertMinutes} دقيقة من الموعد"
                                    } else {
                                        "غير مفعل لهذه الصلاة"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = draft.preAlertEnabled,
                            onCheckedChange = { draft = draft.copy(preAlertEnabled = it) },
                            modifier = Modifier.testTag("pre_alert_switch")
                        )
                    }

                    if (draft.preAlertEnabled) {
                        // Quick preset minute chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15, 20, 30).forEach { min ->
                                FilterChip(
                                    selected = draft.preAlertMinutes == min,
                                    onClick = { draft = draft.copy(preAlertMinutes = min) },
                                    label = { Text("$min د") },
                                    modifier = Modifier.testTag("pre_alert_chip_$min")
                                )
                            }
                        }

                        // Fine stepper + slider (1..60 min)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    draft = draft.copy(preAlertMinutes = (draft.preAlertMinutes - 1).coerceAtLeast(1))
                                },
                                modifier = Modifier.testTag("pre_alert_minus")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "إنقاص دقيقة")
                            }
                            Slider(
                                value = draft.preAlertMinutes.toFloat(),
                                onValueChange = { draft = draft.copy(preAlertMinutes = it.roundToInt().coerceIn(1, 60)) },
                                valueRange = 1f..60f,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    draft = draft.copy(preAlertMinutes = (draft.preAlertMinutes + 1).coerceAtMost(60))
                                },
                                modifier = Modifier.testTag("pre_alert_plus")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "زيادة دقيقة")
                            }
                            Text(
                                text = "${draft.preAlertMinutes} د",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        OutlinedButton(
                            onClick = { onTestPreAlert(draft) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("test_pre_alert_button")
                        ) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("تجربة التنبيه المسبق")
                        }
                    }
                }
            }

            // Per-Prayer Adhan Sound Library
            if (draft.mode == AlertMode.ADHAN || draft.mode == AlertMode.CHIME) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "صوت الأذان لهذه الصلاة",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_NOTIFICATION)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر صوت أذان من الجهاز")
                                    draft.customSoundUri?.let {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                                    }
                                }
                                ringtonePickerLauncher.launch(intent)
                            },
                            modifier = Modifier.testTag("pick_device_sound_button")
                        ) {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("من الجهاز")
                        }
                    }

                    // Show custom picked ringtone row if selected
                    if (!draft.customSoundUri.isNullOrBlank()) {
                        val customSelected = draft.soundId == AdhanSoundOption.CUSTOM_URI_ID
                        val customTag = "sheet_custom_${prayer.name}"
                        val isPlaying = playingSoundKey == customTag
                        SoundChoiceRow(
                            title = draft.customSoundTitle ?: "نغمة مخصصة من الجهاز",
                            subtitle = "ملف صوتي من جهازك",
                            selected = customSelected,
                            isPlaying = isPlaying,
                            onSelect = { draft = draft.copy(soundId = AdhanSoundOption.CUSTOM_URI_ID) },
                            onTogglePlay = {
                                onPreviewSound(
                                    AdhanSoundOption.CUSTOM_URI_ID,
                                    draft.customSoundUri,
                                    draft.volumePercent,
                                    draft.overrideSilentMode,
                                    customTag
                                )
                            }
                        )
                    }

                    AdhanSoundOption.BUILT_IN.forEach { option ->
                        val selected = draft.soundId == option.id
                        val tag = "sheet_${prayer.name}_${option.id}"
                        val isPlaying = playingSoundKey == tag
                        SoundChoiceRow(
                            title = option.arabicName,
                            subtitle = option.maqamSubtitle,
                            selected = selected,
                            isPlaying = isPlaying,
                            onSelect = { draft = draft.copy(soundId = option.id) },
                            onTogglePlay = {
                                onPreviewSound(
                                    option.id,
                                    null,
                                    draft.volumePercent,
                                    draft.overrideSilentMode,
                                    tag
                                )
                            }
                        )
                    }
                }

                // Volume, Vibration, Override Silent
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("مستوى صوت الأذان", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "${draft.volumePercent}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = draft.volumePercent.toFloat(),
                            onValueChange = { draft = draft.copy(volumePercent = it.roundToInt()) },
                            valueRange = 15f..100f
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("اهتزاز عند التنبيه", style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(
                                checked = draft.vibrate,
                                onCheckedChange = { draft = draft.copy(vibrate = it) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تجاوز الوضع الصامت للأذان", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "تشغيل عبر قناة المنبه لضمان سماعه",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = draft.overrideSilentMode,
                                onCheckedChange = { draft = draft.copy(overrideSilentMode = it) }
                            )
                        }
                    }
                }

                // Apply sound to all 5 obligatory prayers
                OutlinedButton(
                    onClick = {
                        onApplySoundToAll(draft.soundId, draft.customSoundUri, draft.customSoundTitle)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_sound_all_button")
                ) {
                    Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تطبيق هذا الصوت على الصلوات الخمس")
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onTestAdhan(draft) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("test_adhan_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تجربة الآن")
                }
                Button(
                    onClick = {
                        onStopPreview()
                        onSave(draft)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_prayer_alert_button")
                ) {
                    Text("حفظ الإعدادات", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SoundChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onTogglePlay: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("preview_sound_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) {
                        stringResource(R.string.cd_stop_preview)
                    } else {
                        stringResource(R.string.cd_preview_sound)
                    },
                    tint = if (isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
