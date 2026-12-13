package com.mathesh.callassistant.detector

/**
 * Decides whether an incoming missed/rejected call is eligible to receive an auto-reply SMS.
 *
 * Ensures auto-reply SMS messages go ONLY to authorized people (Saved Contacts, VIPs, or
 * explicitly Whitelisted numbers) and never to spam calls, telemarketers, short codes,
 * alphanumeric business IDs, toll-free numbers, or company landline/IVR lines.
 */
data class AutoReplyDecision(
    val allowed: Boolean,
    val statusLabel: String,
    val reason: String
)

object AutoReplyEligibilityEvaluator {

    private val TELEMARKETER_PREFIXES = listOf(
        "140", "0140", "+91140",
        "160", "0160", "+91160"
    )

    private val TOLL_FREE_AND_SERVICE_PREFIXES = listOf(
        "1800", "1860", "+911800", "+911860", "+1800", "+1888", "+1877", "+1866", "01800", "01860"
    )

    // Common Indian landline / corporate cloud-telephony STD prefixes (e.g. 080, 022, 011, 044, 040, 0120, 0124)
    private val LANDLINE_OR_CORPORATE_REGEX = Regex("^(?:\\+91|0)(?:1[0-9]{2,3}|2[0-9]{1,3}|3[0-9]{1,3}|4[0-9]{1,3}|5[0-9]{1,3}|79|80)[0-9]{6,8}$")

    fun isCompanyOrAutomatedNumber(phoneNumber: String): Boolean {
        val normalized = PhoneNumberUtils.normalize(phoneNumber)
        if (normalized.isBlank()) return true

        // Alphanumeric business/bank sender IDs (e.g. AD-HDFCBK)
        if (PhoneNumberUtils.isAlphanumericSender(normalized)) return true

        val digits = PhoneNumberUtils.digitsOnly(normalized)
        if (digits.isEmpty()) return true

        // Short codes, IVR extensions, emergency & service numbers (< 10 digits)
        if (digits.length < 10) return true

        // Registered DLT telemarketers (140 / 160 series)
        if (TELEMARKETER_PREFIXES.any { normalized.startsWith(it) || digits.startsWith(it.removePrefix("+")) }) {
            return true
        }

        // Toll-free corporate & customer-care lines
        if (TOLL_FREE_AND_SERVICE_PREFIXES.any { normalized.startsWith(it) || digits.startsWith(it.removePrefix("+")) }) {
            return true
        }

        // Fixed-line / corporate DID / cloud-telephony numbers (non-mobile STD codes)
        if (LANDLINE_OR_CORPORATE_REGEX.matches(normalized)) {
            return true
        }

        // Local 10-digit Indian check: valid mobile numbers start with 6, 7, 8, or 9; other 10-digit prefixes (0-5) are landline/company numbers
        val localTen = if (digits.length == 10) digits else if (digits.startsWith("91") && digits.length == 12) digits.takeLast(10) else null
        if (localTen != null && localTen[0] !in listOf('6', '7', '8', '9')) {
            return true
        }

        return false
    }

    fun evaluate(
        phoneNumber: String,
        contactName: String?,
        isTopPriority: Boolean,
        isWhitelisted: Boolean,
        isBlocked: Boolean,
        isSpam: Boolean,
        authorizedOnlyEnabled: Boolean = true,
        skipCompanyCallsEnabled: Boolean = true
    ): AutoReplyDecision {
        if (isBlocked || isSpam) {
            return AutoReplyDecision(
                allowed = false,
                statusLabel = "SPAM",
                reason = "Blocked spam or blacklisted number"
            )
        }

        val isSavedContact = !contactName.isNullOrBlank()
        val isExplicitlyAuthorized = isTopPriority || isWhitelisted || isSavedContact

        if (skipCompanyCallsEnabled && !isExplicitlyAuthorized && isCompanyOrAutomatedNumber(phoneNumber)) {
            return AutoReplyDecision(
                allowed = false,
                statusLabel = "COMPANY_SKIP",
                reason = "Skipped company, toll-free, or automated caller"
            )
        }

        if (authorizedOnlyEnabled && !isExplicitlyAuthorized) {
            return AutoReplyDecision(
                allowed = false,
                statusLabel = "UNAUTH_SKIP",
                reason = "Only authorized people (Contacts, VIP, Whitelist) receive auto-SMS"
            )
        }

        return AutoReplyDecision(
            allowed = true,
            statusLabel = "AUTHORIZED",
            reason = when {
                isTopPriority -> "Authorized VIP contact"
                isWhitelisted -> "Authorized whitelisted number"
                isSavedContact -> "Authorized saved contact"
                else -> "Auto-reply allowed"
            }
        )
    }
}
