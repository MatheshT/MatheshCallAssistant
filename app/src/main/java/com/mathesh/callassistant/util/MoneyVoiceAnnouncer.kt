package com.mathesh.callassistant.util

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.mathesh.callassistant.detector.VoiceDecision
import com.mathesh.callassistant.detector.VoicePolicyEvaluator
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

object MoneyVoiceAnnouncer {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun evaluatePolicy(
        context: Context,
        isVip: Boolean,
        vipMemberEnabled: Boolean = true
    ): VoiceDecision {
        val prefs = PreferenceHelper(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ringerMode = PhoneController.getCurrentRingerMode(context)
        return VoicePolicyEvaluator.evaluate(
            isVipEvent = isVip,
            vipMemberAlertEnabled = vipMemberEnabled,
            normalModeOnlyEnabled = prefs.voiceNormalModeOnly,
            vipVoiceInSilentVibrateEnabled = prefs.vipVoiceInSilentVibrate,
            vipVoiceOnlyNoAlarm = prefs.vipVoiceOnlyNoAlarm,
            ringerMode = ringerMode,
            interruptionFilter = nm.currentInterruptionFilter
        )
    }

    fun speak(
        context: Context,
        ownerName: String,
        formattedAmount: String,
        senderSource: String,
        isVip: Boolean = false,
        vipMemberEnabled: Boolean = true
    ): VoiceDecision {
        val spokenAmount = formattedAmount.replace("₹", "rupees ")
        val prefix = if (isVip) "Priority credit. " else ""
        val text = "$prefix$ownerName, you have received $spokenAmount from $senderSource."
        return announceWithPolicy(
            context = context,
            message = text,
            isVip = isVip,
            vipMemberEnabled = vipMemberEnabled
        )
    }

    fun speakPlain(
        context: Context,
        message: String,
        isVip: Boolean = false,
        vipMemberEnabled: Boolean = true
    ): VoiceDecision {
        return announceWithPolicy(
            context = context,
            message = message,
            isVip = isVip,
            vipMemberEnabled = vipMemberEnabled
        )
    }

    fun announceWithPolicy(
        context: Context,
        message: String,
        isVip: Boolean,
        vipMemberEnabled: Boolean = true,
        onComplete: (() -> Unit)? = null
    ): VoiceDecision {
        val decision = evaluatePolicy(context, isVip = isVip, vipMemberEnabled = vipMemberEnabled)
        if (!decision.shouldSpeak) {
            onComplete?.invoke()
            return decision
        }
        speakInternal(
            context = context,
            message = message,
            useAlarmStream = decision.useAlarmStream,
            onComplete = onComplete
        )
        return decision
    }

    private fun speakInternal(
        context: Context,
        message: String,
        useAlarmStream: Boolean,
        onComplete: (() -> Unit)?
    ) {
        val appCtx = context.applicationContext
        val prefs = PreferenceHelper(appCtx)
        val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val wakeLock = try {
            val pm = appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RingMind::VoiceAlert").apply {
                acquire(14_000L)
            }
        } catch (_: Exception) {
            null
        }

        val speechAttrs = if (useAlarmStream) {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        } else {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        }

        var originalAlarmVolume = -1
        if (useAlarmStream) {
            try {
                if (nm.isNotificationPolicyAccessGranted &&
                    nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
                ) {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                }
            } catch (_: Exception) {}

            try {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
                val targetVol = ((prefs.loudAlertVolumePercent.coerceIn(20, 100) / 100f) * maxVol)
                    .roundToInt()
                    .coerceIn(1, maxVol)
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)
            } catch (_: Exception) {
                originalAlarmVolume = -1
            }
        }

        var focusRequest: AudioFocusRequest? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(speechAttrs)
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            }
        } catch (_: Exception) {}

        val finished = AtomicBoolean(false)
        var ttsRef: TextToSpeech? = null
        var timeoutRunnable: Runnable? = null

        fun cleanup() {
            if (!finished.compareAndSet(false, true)) return
            timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                }
            } catch (_: Exception) {}
            if (originalAlarmVolume >= 0) {
                try {
                    audioManager.setStreamVolume(AudioManager.STREAM_ALARM, originalAlarmVolume, 0)
                } catch (_: Exception) {}
            }
            try {
                if (wakeLock?.isHeld == true) wakeLock.release()
            } catch (_: Exception) {}
            try {
                ttsRef?.shutdown()
            } catch (_: Exception) {}
            ttsRef = null
            onComplete?.invoke()
        }

        val guard = Runnable { cleanup() }
        timeoutRunnable = guard
        mainHandler.postDelayed(guard, 12_000L)

        val utteranceId = "ringmind_voice_${System.currentTimeMillis()}"
        ttsRef = TextToSpeech(appCtx) { status ->
            val engine = ttsRef
            if (status == TextToSpeech.SUCCESS && engine != null) {
                try {
                    engine.language = Locale("en", "IN")
                    engine.setAudioAttributes(speechAttrs)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) {}
                        override fun onDone(id: String?) {
                            mainHandler.post { cleanup() }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) {
                            mainHandler.post { cleanup() }
                        }

                        override fun onError(id: String?, errorCode: Int) {
                            mainHandler.post { cleanup() }
                        }
                    })
                    val params = Bundle().apply {
                        if (useAlarmStream) {
                            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
                        }
                    }
                    engine.speak(message, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                } catch (_: Exception) {
                    mainHandler.post { cleanup() }
                }
            } else {
                mainHandler.post { cleanup() }
            }
        }
    }
}
