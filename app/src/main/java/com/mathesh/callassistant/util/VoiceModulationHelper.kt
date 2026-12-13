package com.mathesh.callassistant.util

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

data class ModulationPreset(
    val id: String,
    val label: String,
    val pitch: Float,
    val rate: Float
)

object VoiceModulationHelper {

    val PRESETS = listOf(
        ModulationPreset("NATURAL", "Natural", 1.0f, 1.0f),
        ModulationPreset("DEEP", "Deep Jarvis", 0.72f, 0.94f),
        ModulationPreset("CRISP", "Crisp High", 1.24f, 1.06f),
        ModulationPreset("ROBOT", "Synth Bot", 0.58f, 1.08f)
    )

    val ACCENT_PROFILES = listOf(
        "AUTO" to "Auto (IN)",
        "IN_FEMALE" to "IN Soft",
        "IN_MALE" to "IN Deep",
        "US" to "US Eng",
        "UK" to "UK Eng"
    )

    fun applySettings(tts: TextToSpeech, prefs: PreferenceHelper) {
        val locale = when (prefs.voiceProfile) {
            "US" -> Locale.US
            "UK" -> Locale.UK
            else -> Locale("en", "IN")
        }
        tts.language = locale
        tts.setPitch(prefs.voicePitch.coerceIn(0.55f, 1.65f))
        tts.setSpeechRate(prefs.voiceSpeechRate.coerceIn(0.6f, 1.6f))

        try {
            val voices = tts.voices ?: return
            val explicit = prefs.voiceEngineName.takeIf { it.isNotBlank() }?.let { chosen ->
                voices.firstOrNull { it.name == chosen }
            }
            if (explicit != null) {
                tts.voice = explicit
                return
            }

            val matched = selectVoiceForProfile(voices, prefs.voiceProfile, locale)
            if (matched != null) {
                tts.voice = matched
            }
        } catch (_: Exception) {}
    }

    private fun selectVoiceForProfile(
        voices: Set<Voice>,
        profile: String,
        targetLocale: Locale
    ): Voice? {
        val localeVoices = voices.filter {
            it.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                (targetLocale.country.isBlank() || it.locale.country.equals(targetLocale.country, ignoreCase = true))
        }
        val pool = if (localeVoices.isNotEmpty()) localeVoices else voices.filter {
            it.locale.language.equals("en", ignoreCase = true)
        }
        if (pool.isEmpty()) return null

        return when (profile) {
            "IN_FEMALE" -> pool.firstOrNull {
                val n = it.name.lowercase()
                n.contains("female") || n.contains("-ena") || n.contains("-end") || n.contains("sfg")
            } ?: pool.firstOrNull()
            "IN_MALE" -> pool.firstOrNull {
                val n = it.name.lowercase()
                n.contains("male") && !n.contains("female") || n.contains("-enc") || n.contains("-ene")
            } ?: pool.lastOrNull()
            else -> pool.firstOrNull()
        }
    }

    fun getAvailableEnglishVoices(tts: TextToSpeech?): List<Pair<String, String>> {
        if (tts == null) return emptyList()
        return try {
            (tts.voices ?: emptySet())
                .filter { it.locale.language.equals("en", ignoreCase = true) }
                .sortedWith(compareBy({ it.locale.country }, { it.name }))
                .take(12)
                .map { voice ->
                    val netTag = if (voice.isNetworkConnectionRequired) "Net" else "Offline"
                    val shortCode = voice.name.takeLast(10)
                    voice.name to "${voice.locale.country.ifBlank { "EN" }} ($netTag • $shortCode)"
                }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
