package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.SettingsRepository
import com.example.domain.AlertMode
import com.example.domain.AstronomicalEngine
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(AdhanNotificationHelper.EXTRA_PRAYER_NAME) ?: return
        val prayer = runCatching { PrayerType.valueOf(prayerName) }.getOrNull() ?: return
        val isPreAlert = intent.getBooleanExtra(AdhanNotificationHelper.EXTRA_IS_PRE_ALERT, false)
        val preMinutes = intent.getIntExtra(AdhanNotificationHelper.EXTRA_PRE_MINUTES, 10)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SettingsRepository(context)
                val settings = repo.getSettingsOnce()
                val config = settings.prayerAlerts[prayer] ?: PrayerAlertConfig(prayer)

                if (config.mode == AlertMode.OFF) {
                    AdhanAlarmScheduler.rescheduleAll(context, settings)
                    return@launch
                }

                val tz = TimeZone.getTimeZone(settings.location.timeZoneId)
                val cal = Calendar.getInstance(tz)
                val schedule = AstronomicalEngine.calculateDailySchedule(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH),
                    settings
                )
                val entry = schedule.entries.getValue(prayer)
                val timeStr = AstronomicalEngine.formatMinutes(
                    entry.timeMinutesFromMidnight,
                    settings.use24HourFormat
                )

                if (isPreAlert) {
                    if (config.preAlertEnabled) {
                        AdhanNotificationHelper.showPreAlertNotification(
                            context, prayer, preMinutes, timeStr, settings.location.name
                        )
                        if (config.vibrate) {
                            AdhanAudioPlayer.vibratePattern(context, isPreAlert = true)
                        }
                        AdhanAudioPlayer.play(
                            context = context,
                            soundId = config.preAlertSoundId,
                            volumePercent = (config.volumePercent * 0.8f).toInt().coerceIn(20, 100),
                            overrideSilentMode = false
                        )
                    }
                } else {
                    AdhanNotificationHelper.showAdhanNotification(
                        context, prayer, config, timeStr, settings.location.name
                    )
                    if (config.vibrate) {
                        AdhanAudioPlayer.vibratePattern(context, isPreAlert = false)
                    }
                    when (config.mode) {
                        AlertMode.ADHAN -> AdhanAudioPlayer.play(
                            context = context,
                            soundId = config.soundId,
                            customUriString = config.customSoundUri,
                            volumePercent = config.volumePercent,
                            overrideSilentMode = config.overrideSilentMode
                        )
                        AlertMode.CHIME -> AdhanAudioPlayer.play(
                            context = context,
                            soundId = "adhan_takbir_short",
                            volumePercent = config.volumePercent,
                            overrideSilentMode = false
                        )
                        AlertMode.SILENT, AlertMode.OFF -> Unit
                    }
                }

                // Always schedule next occurrence
                AdhanAlarmScheduler.rescheduleAll(context, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class AdhanActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(AdhanNotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        when (intent.action) {
            AdhanNotificationHelper.ACTION_STOP_ADHAN -> {
                AdhanAudioPlayer.stop()
                if (notificationId > 0) {
                    AdhanNotificationHelper.cancelNotification(context, notificationId)
                }
            }
            AdhanNotificationHelper.ACTION_SNOOZE_ADHAN -> {
                AdhanAudioPlayer.stop()
                if (notificationId > 0) {
                    AdhanNotificationHelper.cancelNotification(context, notificationId)
                }
                val prayerName = intent.getStringExtra(AdhanNotificationHelper.EXTRA_PRAYER_NAME)
                val prayer = prayerName?.let { runCatching { PrayerType.valueOf(it) }.getOrNull() }
                if (prayer != null) {
                    AdhanAlarmScheduler.scheduleSnooze(context, prayer, delayMinutes = 5)
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = SettingsRepository(context)
                    val settings = repo.getSettingsOnce()
                    AdhanAlarmScheduler.rescheduleAll(context, settings)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
