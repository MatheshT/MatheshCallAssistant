package com.mathesh.callassistant.detector

object PhoneNumberUtils {

    private val NON_DIGIT_EXCEPT_PLUS = Regex("[^0-9+]")
    private val NON_DIGIT = Regex("[^0-9]")
    private val URI_SCHEME_PREFIX = Regex("^(?:tel|sip):", RegexOption.IGNORE_CASE)

    fun normalize(input: String): String {
        val trimmed = input.trim()
            .replaceFirst(URI_SCHEME_PREFIX, "")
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

    /**
     * Strictly sanitizes a phone number before passing to `tel:`, `smsto:`, `ACTION_CALL`,
     * or `SmsManager`. Rejects USSD/MMI characters (`*`, `#`), DTMF pauses (`;`, `,`), and
     * alphanumeric or invalid strings to prevent dialer/URI injection.
     */
    fun sanitizeDialable(input: String?): String? {
        val raw = input?.trim() ?: return null
        if (raw.isEmpty()) return null
        if (raw.contains('*') || raw.contains('#') || raw.contains(';') || raw.contains(',')) {
            return null
        }
        val norm = normalize(raw)
        if (norm.isEmpty() || isAlphanumericSender(norm)) return null
        val hasPlus = norm.startsWith("+")
        val digits = digitsOnly(norm)
        if (digits.length !in 3..15) return null
        return if (hasPlus) "+$digits" else digits
    }

    fun isSafeSmsRecipient(input: String?): Boolean {
        val sanitized = sanitizeDialable(input) ?: return false
        val digits = digitsOnly(sanitized)
        return digits.length in 10..15
    }
}
