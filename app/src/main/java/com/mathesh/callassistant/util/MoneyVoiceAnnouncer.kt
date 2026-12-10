package com.mathesh.callassistant.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

object MoneyVoiceAnnouncer {

    fun speak(context: Context, ownerName: String, formattedAmount: String, senderSource: String) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
                val spokenAmount = formattedAmount.replace("₹", "rupees ")
                val text = "$ownerName, you have received $spokenAmount from $senderSource."
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "money_alert_${System.currentTimeMillis()}")
            }
        }
    }
}
