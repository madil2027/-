package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.AlertMode
import com.example.domain.AppSettings
import com.example.domain.AstronomicalEngine
import com.example.domain.PrayerType
import java.util.Calendar
import java.util.TimeZone

object AdhanAlarmScheduler {

    private const val REQ_BASE_ADHAN = 4100
    private const val REQ_BASE_PRE_ALERT = 4200
    private const val REQ_BASE_SNOOZE = 4300

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else true
    }

    fun rescheduleAll(context: Context, settings: AppSettings) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tz = TimeZone.getTimeZone(settings.location.timeZoneId)
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance(tz).apply { timeInMillis = now }

        val todaySchedule = AstronomicalEngine.calculateDailySchedule(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            settings
        )

        val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowSchedule = AstronomicalEngine.calculateDailySchedule(
            tomorrowCal.get(Calendar.YEAR),
            tomorrowCal.get(Calendar.MONTH) + 1,
            tomorrowCal.get(Calendar.DAY_OF_MONTH),
            settings
        )

        PrayerType.entries.forEach { prayer ->
            val config = settings.prayerAlerts[prayer] ?: return@forEach

            // Cancel existing before rescheduling
            cancelRequest(context, am, REQ_BASE_ADHAN + prayer.ordinal)
            cancelRequest(context, am, REQ_BASE_PRE_ALERT + prayer.ordinal)

            if (config.mode != AlertMode.OFF) {
                val todayEntry = todaySchedule.entries.getValue(prayer)
                val targetMs = if (todayEntry.epochMillis > now + 5_000L) {
                    todayEntry.epochMillis
                } else {
                    tomorrowSchedule.entries.getValue(prayer).epochMillis
                }

                val adhanIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                    putExtra(AdhanNotificationHelper.EXTRA_PRAYER_NAME, prayer.name)
                    putExtra(AdhanNotificationHelper.EXTRA_IS_PRE_ALERT, false)
                }
                scheduleExactOrFallback(context, am, REQ_BASE_ADHAN + prayer.ordinal, targetMs, adhanIntent)

                if (config.preAlertEnabled && config.preAlertMinutes > 0) {
                    val todayPreMs = todayEntry.epochMillis - config.preAlertMinutes * 60_000L
                    val tomorrowPreMs = tomorrowSchedule.entries.getValue(prayer).epochMillis - config.preAlertMinutes * 60_000L
                    val preTargetMs = if (todayPreMs > now + 5_000L) todayPreMs else tomorrowPreMs

                    val preIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                        putExtra(AdhanNotificationHelper.EXTRA_PRAYER_NAME, prayer.name)
                        putExtra(AdhanNotificationHelper.EXTRA_IS_PRE_ALERT, true)
                        putExtra(AdhanNotificationHelper.EXTRA_PRE_MINUTES, config.preAlertMinutes)
                    }
                    scheduleExactOrFallback(context, am, REQ_BASE_PRE_ALERT + prayer.ordinal, preTargetMs, preIntent)
                }
            }
        }
    }

    fun scheduleSnooze(context: Context, prayer: PrayerType, delayMinutes: Int = 5) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerMs = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(AdhanNotificationHelper.EXTRA_PRAYER_NAME, prayer.name)
            putExtra(AdhanNotificationHelper.EXTRA_IS_PRE_ALERT, false)
        }
        scheduleExactOrFallback(context, am, REQ_BASE_SNOOZE + prayer.ordinal, triggerMs, intent)
    }

    private fun scheduleExactOrFallback(
        context: Context,
        am: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        intent: Intent
    ) {
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            if (canScheduleExactAlarms(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }.onFailure {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    private fun cancelRequest(context: Context, am: AlarmManager, requestCode: Int) {
        val intent = Intent(context, AdhanAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            am.cancel(pending)
            pending.cancel()
        }
    }
}
