package com.mathesh.callassistant.detector

object PhoneNumberUtils {

    private val NON_DIGIT_EXCEPT_PLUS = Regex("[^0-9+]")
    private val NON_DIGIT = Regex("[^0-9]")

    fun normalize(input: String): String {
        val trimmed = input.trim()
            .removePrefix("tel:")
            .removePrefix("TEL:")
            .removePrefix("sip:")
            .trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.any { it.isLetter() }) {
            trimmed.uppercase()
        } else {
            val cleaned = NON_DIGIT_EXCEPT_PLUS.replace(trimmed, "")
            if (cleaned.startsWith("00") && cleaned.length > 4) {
                "+" + cleaned.substring(2)
            } else {
                cleaned
            }
        }
    }

    fun digitsOnly(input: String): String = NON_DIGIT.replace(input, "")

    fun matches(first: String, second: String): Boolean {
        val normA = normalize(first)
        val normB = normalize(second)
        if (normA.isEmpty() || normB.isEmpty()) return false
        if (normA == normB) return true

        val digitsA = digitsOnly(normA)
        val digitsB = digitsOnly(normB)
        if (digitsA.length >= 10 && digitsB.length >= 10) {
            return digitsA.takeLast(10) == digitsB.takeLast(10)
        }
        return false
    }

    fun isAlphanumericSender(sender: String): Boolean {
        return sender.any { it.isLetter() }
    }

    fun isShortCode(number: String): Boolean {
        if (isAlphanumericSender(number)) return false
        val digits = digitsOnly(number)
        return digits.length in 3..6
    }

    fun isInternational(number: String, localCountryCode: String = "91"): Boolean {
        val norm = normalize(number)
        if (!norm.startsWith("+")) return false
        return !norm.startsWith("+$localCountryCode")
    }
}
