package com.mathesh.callassistant.detector

import kotlin.math.roundToLong

/**
 * Formats phone numbers and monetary amounts into clear spoken strings for Android TTS.
 * - Phone numbers are spoken in clean 2-digit groups (e.g., "22, 45, 67, 89, 10") instead of
 *   being misread as millions/billions.
 * - Money amounts use Indian numbering words ("crore", "lakh", "thousand", "hundred") or USD
 *   dollars/cents so every TTS engine pronounces exact rupees and paise accurately.
 */
object SpokenTextFormatter {

    fun formatPhoneNumberForSpeech(phoneNumber: String): String {
        val trimmed = phoneNumber.trim()
        if (trimmed.isBlank()) return "unknown number"
        if (PhoneNumberUtils.isAlphanumericSender(trimmed)) {
            return trimmed.replace("-", " ")
        }

        val norm = PhoneNumberUtils.normalize(trimmed)
        val digits = PhoneNumberUtils.digitsOnly(norm)
        if (digits.isEmpty()) return trimmed

        val prefix = mutableListOf<String>()
        val coreDigits = when {
            norm.startsWith("+91") && digits.length == 12 -> {
                prefix.add("plus 9 1")
                digits.substring(2)
            }
            norm.startsWith("+") && digits.length > 10 -> {
                val ccLen = (digits.length - 10).coerceIn(1, 3)
                val cc = digits.substring(0, ccLen).toCharArray().joinToString(" ")
                prefix.add("plus $cc")
                digits.substring(ccLen)
            }
            else -> digits
        }

        val groups = mutableListOf<String>()
        var i = 0
        while (i < coreDigits.length) {
            if (i + 1 < coreDigits.length) {
                val pair = coreDigits.substring(i, i + 2)
                groups.add(speakTwoDigitGroup(pair))
                i += 2
            } else {
                groups.add(speakSingleDigit(coreDigits[i]))
                i += 1
            }
        }

        return (prefix + groups).joinToString(", ")
    }

    private fun speakTwoDigitGroup(pair: String): String {
        if (pair.length != 2) return pair
        val d1 = pair[0]
        val d2 = pair[1]
        return if (d1 == '0') {
            "${speakSingleDigit(d1)} ${speakSingleDigit(d2)}"
        } else {
            pair
        }
    }

    private fun speakSingleDigit(ch: Char): String {
        return when (ch) {
            '0' -> "zero"
            else -> ch.toString()
        }
    }

    fun formatMoneyForSpeech(amount: Double, currency: String = "INR"): String {
        val isUsd = currency.equals("USD", ignoreCase = true)
        if (!amount.isFinite() || amount <= 0.0) {
            return if (isUsd) "zero dollars" else "zero rupees"
        }

        val totalSubunits = (amount * 100.0).roundToLong()
        val major = totalSubunits / 100L
        val minor = (totalSubunits % 100L).toInt()

        if (isUsd) {
            val majorWord = if (major == 1L) "dollar" else "dollars"
            val minorWord = if (minor == 1) "cent" else "cents"
            val majorPart = "${indianNumberToWords(major)} $majorWord"
            return if (minor > 0) {
                "$majorPart and $minor $minorWord"
            } else {
                majorPart
            }
        }

        val rupeeWord = if (major == 1L) "rupee" else "rupees"
        val paiseWord = if (minor == 1) "paisa" else "paise"
        val rupeePart = if (major > 0L) "${indianNumberToWords(major)} $rupeeWord" else ""
        val paisePart = if (minor > 0) "$minor $paiseWord" else ""

        return when {
            rupeePart.isNotEmpty() && paisePart.isNotEmpty() -> "$rupeePart and $paisePart"
            rupeePart.isNotEmpty() -> rupeePart
            paisePart.isNotEmpty() -> paisePart
            else -> "zero rupees"
        }
    }

    fun indianNumberToWords(value: Long): String {
        if (value == 0L) return "zero"
        var n = value
        val parts = mutableListOf<String>()

        val crores = n / 10_000_000L
        if (crores > 0L) {
            parts.add("$crores crore")
            n %= 10_000_000L
        }

        val lakhs = n / 100_000L
        if (lakhs > 0L) {
            parts.add("$lakhs lakh")
            n %= 100_000L
        }

        val thousands = n / 1_000L
        if (thousands > 0L) {
            parts.add("$thousands thousand")
            n %= 1_000L
        }

        val hundreds = n / 100L
        if (hundreds > 0L) {
            parts.add("$hundreds hundred")
            n %= 100L
        }

        if (n > 0L) {
            parts.add(n.toString())
        }

        return parts.joinToString(" ")
    }
}
