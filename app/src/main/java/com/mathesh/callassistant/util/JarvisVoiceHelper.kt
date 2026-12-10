package com.mathesh.callassistant.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class JarvisVoiceHelper(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingSpeech: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
                isReady = true
                pendingSpeech?.let {
                    speakNow(it)
                    pendingSpeech = null
                }
            }
        }
    }

    fun speak(text: String) {
        if (isReady) {
            speakNow(text)
        } else {
            pendingSpeech = text
        }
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
