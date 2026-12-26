package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.AdhanSoundOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Centralized audio player supporting diverse bundled maqam Adhan melodies,
 * pre-prayer gentle chimes, default system alarm sounds, and custom user audio URIs.
 */
object AdhanAudioPlayer {

    private var mediaPlayer: MediaPlayer? = null
    private val _playingSoundKey = MutableStateFlow<String?>(null)
    val playingSoundKey: StateFlow<String?> = _playingSoundKey.asStateFlow()

    fun play(
        context: Context,
        soundId: String,
        customUriString: String? = null,
        volumePercent: Int = 90,
        overrideSilentMode: Boolean = true,
        tagKey: String = soundId,
        onCompleted: (() -> Unit)? = null
    ) {
        stop()
        val appContext = context.applicationContext
        val option = AdhanSoundOption.findById(soundId)
        val usage = if (overrideSilentMode) {
            AudioAttributes.USAGE_ALARM
        } else {
            AudioAttributes.USAGE_NOTIFICATION
        }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val vol = (volumePercent.coerceIn(10, 100) / 100f)

        val player = runCatching {
            val mp = MediaPlayer()
            mp.setAudioAttributes(audioAttrs)
            when {
                option.isCustomUri && !customUriString.isNullOrBlank() -> {
                    mp.setDataSource(appContext, Uri.parse(customUriString))
                    mp.prepare()
                }
                option.isSystemDefault -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    mp.setDataSource(appContext, uri)
                    mp.prepare()
                }
                option.rawResId != null -> {
                    val afd = appContext.resources.openRawResourceFd(option.rawResId)
                        ?: return@runCatching null
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    mp.prepare()
                }
                else -> {
                    val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    mp.setDataSource(appContext, fallback)
                    mp.prepare()
                }
            }
            mp.setVolume(vol, vol)
            mp.setOnCompletionListener {
                stop()
                onCompleted?.invoke()
            }
            mp.setOnErrorListener { _, _, _ ->
                stop()
                onCompleted?.invoke()
                true
            }
            mp.start()
            mp
        }.getOrNull()

        if (player != null) {
            mediaPlayer = player
            _playingSoundKey.value = tagKey
        } else {
            _playingSoundKey.value = null
            onCompleted?.invoke()
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
        _playingSoundKey.value = null
    }

    fun vibratePattern(context: Context, isPreAlert: Boolean) {
        val pattern = if (isPreAlert) {
            longArrayOf(0, 180, 120, 180)
        } else {
            longArrayOf(0, 350, 200, 350, 200, 500)
        }
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            }
        }
    }
}
