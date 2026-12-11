package com.mathesh.callassistant.util

import android.content.Context
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import java.util.Locale

object MoneyVoiceAnnouncer {

    fun speak(context: Context, ownerName: String, formattedAmount: String, senderSource: String) {
        val spokenAmount = formattedAmount.replace("₹", "rupees ")
        val text = "$ownerName, you have received $spokenAmount from $senderSource."
        speakPlain(context, text)
    }

    fun speakPlain(context: Context, message: String) {
        val appCtx = context.applicationContext
        val wakeLock = try {
            val pm = appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MatheshPowerHouse::VoiceAlert").apply {
                acquire(12_000L)
            }
        } catch (_: Exception) {
            null
        }

        var tts: TextToSpeech? = null
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
                tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "alert_${System.currentTimeMillis()}")
            } else {
                try {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                } catch (_: Exception) {}
            }
        }
    }
}
