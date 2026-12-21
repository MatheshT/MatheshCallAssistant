package com.mathesh.callassistant.detector

object SpamCallDetector {

    private val TELEMARKETER_PREFIXES = listOf(
        "140", "0140", "+91140",
        "160", "0160", "+91160"
    )

    private val TOLL_FREE_MARKETING_PREFIXES = listOf(
        "1800", "1860", "+911800", "+911860", "+1800", "+1888", "+1877", "+1866"
    )

    private val EMERGENCY_NUMBERS = setOf("100", "101", "102", "108", "112", "198", "1930", "911")

    private val REPEATING_DIGITS_REGEX = Regex("(\\d)\\1{5,}")
    private val SEQUENTIAL_DIGITS_REGEX = Regex("012345|123456|234567|345678|456789|987654|876543")

    fun analyze(
        phoneNumber: String,
        contactName: String? = null,
        blockedNumbers: Set<String> = emptySet(),
        allowedNumbers: Set<String> = emptySet(),
        blockUnknownInternational: Boolean = false
    ): SpamDetectionResult {
        val normalized = PhoneNumberUtils.normalize(phoneNumber)
        val digits = PhoneNumberUtils.digitsOnly(normalized)

        // 1. Whitelist / VIP always wins
        if (allowedNumbers.any { PhoneNumberUtils.matches(it, normalized) }) {
            return SpamDetectionResult(
                isSpam = false,
                confidence = 0,
                category = "Trusted VIP",
                reasons = emptyList()
            )
        }

        // 2. User custom blocklist always blocks
        if (blockedNumbers.any {
                val blockedDigits = PhoneNumberUtils.digitsOnly(it)
                PhoneNumberUtils.matches(it, normalized) ||
                    (blockedDigits.length >= 3 && digits.startsWith(blockedDigits))
            }
        ) {
            return SpamDetectionResult(
                isSpam = true,
                confidence = 100,
                category = "Blocked Number",
                reasons = listOf("Matches your custom blocklist")
            )
        }

        // 3. Saved contacts are trusted unless explicitly blocked above
        if (!contactName.isNullOrBlank()) {
            return SpamDetectionResult(
                isSpam = false,
                confidence = 0,
                category = "Saved Contact",
                reasons = emptyList()
            )
        }

        if (digits in EMERGENCY_NUMBERS) {
            return SpamDetectionResult(
                isSpam = false,
                confidence = 0,
                category = "Emergency / Service",
                reasons = emptyList()
            )
        }

        var score = 0
        val reasons = mutableListOf<String>()
        var category = "Normal"

        // 4. DLT Telemarketer Prefixes (140 / 160 series)
        if (TELEMARKETER_PREFIXES.any { normalized.startsWith(it) || digits.startsWith(it.removePrefix("+")) }) {
            score += 80
            category = "Telemarketer"
            reasons.add("Registered telemarketing prefix (140/160)")
        }

        // 5. Unsaved Toll-Free Marketing
        if (TOLL_FREE_MARKETING_PREFIXES.any { normalized.startsWith(it) || digits.startsWith(it.removePrefix("+")) }) {
            score += 55
            if (category == "Normal") category = "Automated / Toll-Free"
            reasons.add("Unsaved toll-free promotional line")
        }

        // 6. Repeating or sequential spoofed numbers
        if (REPEATING_DIGITS_REGEX.containsMatchIn(digits) || SEQUENTIAL_DIGITS_REGEX.containsMatchIn(digits)) {
            score += 65
            if (category == "Normal") category = "Suspected Spoof"
            reasons.add("Suspicious repeating/sequential digit pattern")
        }

        // 7. Short malformed numeric caller ID
        if (digits.length in 1..6 && !PhoneNumberUtils.isAlphanumericSender(normalized)) {
            score += 55
            if (category == "Normal") category = "Unknown Short ID"
            reasons.add("Unusually short caller number")
        }

        // 8. Optional strict check for unsaved international numbers
        if (blockUnknownInternational && PhoneNumberUtils.isInternational(normalized)) {
            score += 60
            if (category == "Normal") category = "Unknown International"
            reasons.add("Unsaved international caller")
        }

        val clampedScore = score.coerceIn(0, 100)
        return SpamDetectionResult(
            isSpam = clampedScore >= 50,
            confidence = clampedScore,
            category = category,
            reasons = reasons
        )
    }
}
