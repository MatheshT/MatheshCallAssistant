package com.mathesh.callassistant.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.mathesh.callassistant.MainActivity
import com.mathesh.callassistant.R
import com.mathesh.callassistant.receiver.LoudAlertStopReceiver
import kotlin.math.roundToInt

object LoudAlertPlayer {

    private const val CHANNEL_ID = "top_priority_loud_ring"
    private const val NOTIF_ID = 9091

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var toneGenerator: ToneGenerator? = null
    private var toneLoopRunnable: Runnable? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var focusRequest: AudioFocusRequest? = null
    private var originalAlarmVolume: Int = -1
    private var stopRunnable: Runnable? = null
    private var appContext: Context? = null

    @Volatile
    var isPlaying: Boolean = false
        private set

    fun start(context: Context, title: String, subtitle: String) {
        val ctx = context.applicationContext
        appContext = ctx
        val prefs = PreferenceHelper(ctx)
        val durationSec = prefs.loudAlertDurationSeconds.coerceIn(3, 180)
        val volumePct = prefs.loudAlertVolumePercent.coerceIn(20, 100)

        mainHandler.post {
            stopInternal(cancelNotification = false)
            isPlaying = true
            acquireWakeLock(ctx, (durationSec + 5) * 1000L)
            showAlertNotification(ctx, title, subtitle, durationSec)
            playAlarmAudio(ctx, volumePct)
            startVibration(ctx)

            val r = Runnable { stop(ctx) }
            stopRunnable = r
            mainHandler.postDelayed(r, durationSec * 1000L)
        }
    }

    fun stop(context: Context) {
        val ctx = context.applicationContext
        mainHandler.post {
            stopInternal(cancelNotification = true, ctx = ctx)
        }
    }

    private fun stopInternal(cancelNotification: Boolean, ctx: Context? = appContext) {
        isPlaying = false
        stopRunnable?.let { mainHandler.removeCallbacks(it) }
        stopRunnable = null

        toneLoopRunnable?.let { mainHandler.removeCallbacks(it) }
        toneLoopRunnable = null

        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null

        try {
            fallbackRingtone?.stop()
        } catch (_: Exception) {}
        fallbackRingtone = null

        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        } catch (_: Exception) {}
        toneGenerator = null

        try {
            vibrator?.cancel()
        } catch (_: Exception) {}

        if (ctx != null) {
            try {
                val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                }
                if (originalAlarmVolume >= 0) {
                    audioManager.setStreamVolume(AudioManager.STREAM_ALARM, originalAlarmVolume, 0)
                }
            } catch (_: Exception) {}
            if (cancelNotification) {
                try {
                    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(NOTIF_ID)
                } catch (_: Exception) {}
            }
        }
        focusRequest = null
        originalAlarmVolume = -1

        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        wakeLock = null
    }

    private fun playAlarmAudio(ctx: Context, volumePct: Int) {
        val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // If Total Silence DND is active and we have DND access, allow alarms through
        try {
            if (nm.isNotificationPolicyAccessGranted &&
                nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
            ) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            }
        } catch (_: Exception) {}

        // Isolate volume boost so SecurityException on DND does not block MediaPlayer playback
        try {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val targetVol = ((volumePct / 100f) * maxVol).roundToInt().coerceIn(1, maxVol)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)
        } catch (_: Exception) {
            originalAlarmVolume = -1
        }

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(alarmAttrs)
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            }
        } catch (_: Exception) {}

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        if (alarmUri != null) {
            try {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(alarmAttrs)
                    setDataSource(ctx, alarmUri)
                    isLooping = true
                    prepare()
                    start()
                }
                return
            } catch (_: Exception) {
                try {
                    mediaPlayer?.release()
                } catch (_: Exception) {}
                mediaPlayer = null
            }

            try {
                val rt = RingtoneManager.getRingtone(ctx, alarmUri)
                if (rt != null) {
                    rt.audioAttributes = alarmAttrs
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        rt.isLooping = true
                    }
                    rt.play()
                    fallbackRingtone = rt
                    return
                }
            } catch (_: Exception) {}
        }

        // Fallback tone on STREAM_ALARM
        try {
            val tg = ToneGenerator(AudioManager.STREAM_ALARM, 100)
            toneGenerator = tg
            val loop = object : Runnable {
                override fun run() {
                    if (!isPlaying) return
                    try {
                        tg.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 700)
                    } catch (_: Exception) {}
                    mainHandler.postDelayed(this, 1000L)
                }
            }
            toneLoopRunnable = loop
            mainHandler.post(loop)
        } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    private fun startVibration(ctx: Context) {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 500, 250, 500, 250, 700, 400)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {}
    }

    private fun acquireWakeLock(ctx: Context, timeoutMs: Long) {
        try {
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MatheshPowerHouse::LoudAlert").apply {
                acquire(timeoutMs)
            }
        } catch (_: Exception) {}
    }

    private fun showAlertNotification(ctx: Context, title: String, subtitle: String, durationSec: Int) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Top Priority Loud Ring",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Plays a loud alarm ring even in Silent/Vibrate mode for Top Priority alerts"
                setBypassDnd(true)
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_tab", "priority")
        }
        val openPi = PendingIntent.getActivity(
            ctx,
            501,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(ctx, LoudAlertStopReceiver::class.java)
        val stopPi = PendingIntent.getBroadcast(
            ctx,
            502,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("🔊 $title")
            .setContentText("$subtitle (${durationSec}s)")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "STOP SOUND", stopPi)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIF_ID, notification)
    }
}
