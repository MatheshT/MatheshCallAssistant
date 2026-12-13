package com.mathesh.callassistant.util

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import com.mathesh.callassistant.detector.VoiceDecision
import com.mathesh.callassistant.detector.VoicePolicyEvaluator
import kotlin.math.roundToInt

class JarvisVoiceHelper(context: Context) {

    private val appCtx = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingSpeech: String? = null

    init {
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.let { VoiceModulationHelper.applySettings(it, PreferenceHelper(appCtx)) }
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
        val prefs = PreferenceHelper(appCtx)
        try {
            val audio = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val targetVol = ((prefs.voiceVolumePercent.coerceIn(10, 100) / 100f) * maxVol)
                .roundToInt()
                .coerceIn(1, maxVol)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
        } catch (_: Exception) {}

        tts?.let {
            VoiceModulationHelper.applySettings(it, prefs)
            it.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_${System.currentTimeMillis()}")
        }
    }

    fun getAvailableVoices(): List<Pair<String, String>> {
        return if (isReady) VoiceModulationHelper.getAvailableEnglishVoices(tts) else emptyList()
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
