package com.mathesh.callassistant.util

import android.app.NotificationManager
import android.content.Context
import android.speech.tts.TextToSpeech
import com.mathesh.callassistant.detector.VoiceDecision
import com.mathesh.callassistant.detector.VoicePolicyEvaluator
import java.util.Locale

class JarvisVoiceHelper(context: Context) {

    private val appCtx = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingSpeech: String? = null

    init {
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
                isReady = true
                pendingSpeech?.let { queued ->
                    if (evaluateVoiceAllowed().shouldSpeak) {
                        speakNow(queued)
                    }
                    pendingSpeech = null
                }
            }
        }
    }

    fun evaluateVoiceAllowed(): VoiceDecision {
        val prefs = PreferenceHelper(appCtx)
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ringerMode = PhoneController.getCurrentRingerMode(appCtx)
        return VoicePolicyEvaluator.evaluate(
            isVipEvent = false,
            normalModeOnlyEnabled = prefs.voiceNormalModeOnly,
            ringerMode = ringerMode,
            interruptionFilter = nm.currentInterruptionFilter
        )
    }

    fun speak(text: String): VoiceDecision {
        val decision = evaluateVoiceAllowed()
        if (!decision.shouldSpeak) {
            stop()
            return decision
        }
        if (isReady) {
            speakNow(text)
        } else {
            pendingSpeech = text
        }
        return decision
    }

    private fun speakNow(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_${System.currentTimeMillis()}")
    }

    fun stop() {
        pendingSpeech = null
        tts?.stop()
    }

    fun shutdown() {
        pendingSpeech = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
