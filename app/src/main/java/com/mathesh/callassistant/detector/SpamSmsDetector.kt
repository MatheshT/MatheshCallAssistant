package com.mathesh.callassistant.detector

object SpamSmsDetector {

    private data class PatternRule(
        val regex: Regex,
        val weight: Int,
        val reason: String,
        val category: String
    )

    private val RULES = listOf(
        PatternRule(
            regex = Regex("\\b(won|winner|jackpot|lottery|lucky draw|congratulations.*prize|claim your prize|cash prize)\\b", RegexOption.IGNORE_CASE),
            weight = 50,
            reason = "Lottery or prize scam wording",
            category = "Lottery / Prize Scam"
        ),
        PatternRule(
            regex = Regex("\\b(kyc\\s*(update|expired|suspended|pending)|pan\\s*card\\s*(update|blocked)|account\\s*(suspended|blocked|will be closed)|sim\\s*(will be\\s*)?blocked|electricity.*disconnected)\\b", RegexOption.IGNORE_CASE),
            weight = 55,
            reason = "Urgent KYC or account suspension phishing",
            category = "Phishing Alert"
        ),
        PatternRule(
            regex = Regex("\\b(pre-?approved loan|instant loan|no cibil|zero interest loan|rummy|teen\\s*patti|online casino|free spins|betting bonus|earn daily rs|part time job.*daily)\\b", RegexOption.IGNORE_CASE),
            weight = 50,
            reason = "Promotional loan, gambling, or job spam",
            category = "Promo / Scam Spam"
        ),
        PatternRule(
            regex = Regex("(?:https?://|\\b)(bit\\.ly|tinyurl\\.com|t\\.co|cutt\\.ly|rb\\.gy|is\\.gd|ow\\.ly|shorturl\\.at)/\\S+", RegexOption.IGNORE_CASE),
            weight = 35,
            reason = "Contains shortened tracking/phishing link",
            category = "Suspicious Link"
        ),
        PatternRule(
            regex = Regex("https?://\\d{1,3}(\\.\\d{1,3}){3}", RegexOption.IGNORE_CASE),
            weight = 55,
            reason = "Contains raw IP address URL",
            category = "Phishing Link"
        ),
        PatternRule(
            regex = Regex("\\b(click here immediately|verify now|urgent action|share otp|limited period offer|unsubscribe|stop to opt out)\\b", RegexOption.IGNORE_CASE),
            weight = 30,
            reason = "Urgency or bulk marketing language",
            category = "Marketing / Urgency"
        )
    )

    private val PROMO_DLT_HEADER_REGEX = Regex("^[A-Za-z]{2}-[A-Za-z0-9]+-P$")

    fun analyze(
        sender: String,
        body: String,
        contactName: String? = null,
        blockedSenders: Set<String> = emptySet(),
        blockedKeywords: Set<String> = emptySet()
    ): SpamDetectionResult {
        val safeBody = body.take(1500)
        val normSender = PhoneNumberUtils.normalize(sender)

        // 1. Custom blocked senders
        if (blockedSenders.any { PhoneNumberUtils.matches(it, normSender) }) {
            return SpamDetectionResult(
                isSpam = true,
                confidence = 100,
                category = "Blocked Sender",
                reasons = listOf("Sender is in your blocklist")
            )
        }

        // 2. Saved contact is trusted
        if (!contactName.isNullOrBlank()) {
            return SpamDetectionResult(
                isSpam = false,
                confidence = 0,
                category = "Saved Contact",
                reasons = emptyList()
            )
        }

        var score = 0
        val reasons = mutableListOf<String>()
        var category = "Normal"

        // 3. User custom blocked keywords
        val lowerBody = safeBody.lowercase()
        val matchedCustom = blockedKeywords.firstOrNull { it.isNotBlank() && lowerBody.contains(it.trim().lowercase()) }
        if (matchedCustom != null) {
            score += 75
            category = "Blocked Keyword"
            reasons.add("Contains blocked keyword: \"$matchedCustom\"")
        }

        // 4. DLT Promotional header (-P suffix)
        if (PROMO_DLT_HEADER_REGEX.matches(sender.trim())) {
            score += 30
            if (category == "Normal") category = "Promotional SMS"
            reasons.add("Promotional DLT sender header")
        }

        // 5. Pattern rules
        for (rule in RULES) {
            if (rule.regex.containsMatchIn(safeBody)) {
                score += rule.weight
                if (category == "Normal" || category == "Promotional SMS") {
                    category = rule.category
                }
                reasons.add(rule.reason)
            }
        }

        val clamped = score.coerceIn(0, 100)
        return SpamDetectionResult(
            isSpam = clamped >= 50,
            confidence = clamped,
            category = category,
            reasons = reasons.distinct()
        )
    }
}
