package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AlertMode
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType

object AdhanNotificationHelper {

    const val CHANNEL_ADHAN = "mihrab_adhan_channel_v2"
    const val CHANNEL_PRE_ALERT = "mihrab_pre_alert_channel_v2"

    const val ACTION_STOP_ADHAN = "com.example.ACTION_STOP_ADHAN"
    const val ACTION_SNOOZE_ADHAN = "com.example.ACTION_SNOOZE_ADHAN"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_IS_PRE_ALERT = "extra_is_pre_alert"
    const val EXTRA_PRE_MINUTES = "extra_pre_minutes"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // We handle per-prayer custom sound via AdhanAudioPlayer for full dynamic sound switching
            val adhanChannel = NotificationChannel(
                CHANNEL_ADHAN,
                context.getString(R.string.channel_adhan_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_adhan_desc)
                setSound(null, null)
                enableVibration(false)
                setBypassDnd(true)
            }

            val preAlertChannel = NotificationChannel(
                CHANNEL_PRE_ALERT,
                context.getString(R.string.channel_pre_alert_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_pre_alert_desc)
                setSound(null, null)
                enableVibration(false)
            }

            manager.createNotificationChannel(adhanChannel)
            manager.createNotificationChannel(preAlertChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun showAdhanNotification(
        context: Context,
        prayer: PrayerType,
        config: PrayerAlertConfig,
        timeFormatted: String,
        cityName: String
    ) {
        ensureChannels(context)
        val notificationId = 2000 + prayer.ordinal

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context, notificationId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, AdhanActionReceiver::class.java).apply {
            action = ACTION_STOP_ADHAN
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val stopPending = PendingIntent.getBroadcast(
            context, notificationId + 100, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AdhanActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_ADHAN
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(EXTRA_PRAYER_NAME, prayer.name)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context, notificationId + 200, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (prayer == PrayerType.SUNRISE) {
            "حان الآن وقت الشروق"
        } else {
            "حان الآن وقت صلاة ${prayer.arabicName}"
        }
        val body = buildString {
            append("$cityName • $timeFormatted")
            if (config.mode != AlertMode.SILENT) {
                append("\nالصوت: ${config.activeSoundLabel}")
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ADHAN)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.notif_action_snooze), snoozePending)

        if (config.mode == AlertMode.ADHAN || config.mode == AlertMode.CHIME) {
            builder.addAction(0, context.getString(R.string.notif_action_stop), stopPending)
        }

        if (hasNotificationPermission(context)) {
            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            }
        }
    }

    fun showPreAlertNotification(
        context: Context,
        prayer: PrayerType,
        minutesBefore: Int,
        timeFormatted: String,
        cityName: String
    ) {
        ensureChannels(context)
        val notificationId = 3000 + prayer.ordinal

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context, notificationId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "اقترب موعد صلاة ${prayer.arabicName}"
        val body = "متبقٍ $minutesBefore دقيقة على الأذان ($timeFormatted) في $cityName"

        val builder = NotificationCompat.Builder(context, CHANNEL_PRE_ALERT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .setAutoCancel(true)

        if (hasNotificationPermission(context)) {
            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            }
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }
}
