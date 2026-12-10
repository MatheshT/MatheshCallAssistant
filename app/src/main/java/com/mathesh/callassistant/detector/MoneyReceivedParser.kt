package com.mathesh.callassistant.detector

import java.text.NumberFormat
import java.util.Locale

object MoneyReceivedParser {

    private val CREDIT_KEYWORDS = Regex(
        "\\b(credited|received|deposited|credit alert|credited with|sent you|paid you|added to your|cr\\.)\\b",
        RegexOption.IGNORE_CASE
    )

    private val NEGATIVE_KEYWORDS = Regex(
        "\\b(debited|spent|withdrawn|paid to|sent to|request|requested|collect|approve to pay|otp|one time password|pre-?approved loan|instant loan|loan offer|cashback up to|win up to|emi due|bill due|declined|failed|reversed)\\b",
        RegexOption.IGNORE_CASE
    )

    private val AMOUNT_REGEX = Regex(
        "(?:₹|Rs\\.?|INR|USD|\\$)\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE
    )

    private val CURRENCY_REGEX = Regex("(₹|Rs\\.?|INR|USD|\\$)", RegexOption.IGNORE_CASE)

    private val FROM_SOURCE_REGEX = Regex(
        "(?:from|by)\\s+(?:VPA\\s+)?([A-Za-z0-9._@-]+(?:\\s+(?!(?:via|on|in|to|ref|utr|txn|upi|at)\\b)[A-Za-z0-9._-]+){0,3})",
        RegexOption.IGNORE_CASE
    )

    private val UTR_REGEX = Regex(
        "(?:UTR|Ref(?:erence)?(?:\\s*No\\.?)?|Txn\\s*ID|IMPS\\s*Ref)[:\\s#-]*([A-Za-z0-9]{6,22})",
        RegexOption.IGNORE_CASE
    )

    fun parse(sender: String, body: String): MoneyTransactionResult {
        if (body.isBlank()) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = body)
        }

        // Reject debits, OTPs, payment requests, loan promos, failed txns
        if (NEGATIVE_KEYWORDS.containsMatchIn(body)) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = body)
        }

        // Require credit indicator
        if (!CREDIT_KEYWORDS.containsMatchIn(body)) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = body)
        }

        val amountMatch = AMOUNT_REGEX.find(body)
            ?: return MoneyTransactionResult(isMoneyReceived = false, rawMessage = body)

        val numericText = amountMatch.groupValues[1].replace(",", "")
        val amount = numericText.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = body)
        }

        val rawCurrency = CURRENCY_REGEX.find(amountMatch.value)?.value?.uppercase() ?: "INR"
        val currency = when {
            rawCurrency.contains("USD") || rawCurrency == "$" -> "USD"
            else -> "INR"
        }

        val formattedAmount = formatAmount(amount, currency)
        val paymentMethod = detectPaymentMethod(body, sender)
        val source = extractSource(body, sender)
        val refId = UTR_REGEX.find(body)?.groupValues?.getOrNull(1)?.trim()

        return MoneyTransactionResult(
            isMoneyReceived = true,
            amount = amount,
            formattedAmount = formattedAmount,
            currency = currency,
            senderSource = source,
            paymentMethod = paymentMethod,
            referenceId = refId,
            rawMessage = body
        )
    }

    private fun detectPaymentMethod(body: String, sender: String): String {
        val combined = "$sender $body".lowercase()
        return when {
            combined.contains("gpay") || combined.contains("google pay") -> "Google Pay"
            combined.contains("phonepe") -> "PhonePe"
            combined.contains("paytm") -> "Paytm"
            combined.contains("bhim") -> "BHIM UPI"
            combined.contains("upi") -> "UPI"
            combined.contains("imps") -> "IMPS"
            combined.contains("neft") -> "NEFT"
            combined.contains("rtgs") -> "RTGS"
            else -> "Bank Transfer"
        }
    }

    private fun extractSource(body: String, sender: String): String {
        val match = FROM_SOURCE_REGEX.find(body)
        val candidate = match?.groupValues?.getOrNull(1)?.trim()?.trimEnd('.', ',', ';')
        if (!candidate.isNullOrBlank() && !candidate.equals("UPI", ignoreCase = true)) {
            return candidate
        }
        return sender.ifBlank { "Bank / UPI" }
    }

    fun formatAmount(amount: Double, currency: String = "INR"): String {
        return if (currency == "USD") {
            val nf = NumberFormat.getCurrencyInstance(Locale.US)
            nf.format(amount)
        } else {
            val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
                maximumFractionDigits = 2
            }
            "₹${nf.format(amount)}"
        }
    }
}
