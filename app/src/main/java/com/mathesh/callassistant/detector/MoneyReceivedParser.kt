package com.mathesh.callassistant.detector

import java.text.NumberFormat
import java.util.Locale

data class MoneyExtraDetails(
    val bankName: String,
    val accountNumber: String? = null,
    val availableBalance: String? = null,
    val upiId: String? = null,
    val category: String = "BANK CREDIT"
)

object MoneyReceivedParser {

    private val CREDIT_KEYWORDS = Regex(
        "(?:\\b(?:credited|received|deposited|credit alert|credited with|sent you|paid you|added to your)\\b|\\bcr\\.(?!\\w))",
        RegexOption.IGNORE_CASE
    )

    private val NEGATIVE_KEYWORDS = Regex(
        "\\b(debited|spent|withdrawn|paid to|sent to|request|requested|collect|approve to pay|otp|one time password|pre-?approved loan|instant loan|loan offer|cashback up to|win up to|emi due|bill due|declined|failed|reversed)\\b",
        RegexOption.IGNORE_CASE
    )

    private val AMOUNT_REGEX = Regex(
        "(?:₹|Rs\\.?|INR|USD|\\$)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE
    )

    private val TRAILING_AMOUNT_REGEX = Regex(
        "\\b([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s*(?:₹|Rs\\.?|INR|USD|\\$)",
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

    private val ACCOUNT_REGEX = Regex(
        "(?:A/c|Acct|Account|Card)(?:\\s*(?:No\\.?|ending|number))?[:\\s#-]*([Xx*]*[0-9]{3,6})",
        RegexOption.IGNORE_CASE
    )

    private val BALANCE_REGEX = Regex(
        "(?:Avl\\.?\\s*Bal(?:ance)?|Available\\s*Bal(?:ance)?|Total\\s*Bal|Bal(?:ance)?)[:\\s-]*(?:is\\s*)?(₹|Rs\\.?|INR|USD|\\$)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE
    )

    private val BOB_BANK_REGEX = Regex("\\bBOB\\b")

    private val UPI_ID_REGEX = Regex("\\b([A-Za-z0-9._-]+@[A-Za-z0-9]{2,})\\b")

    fun extractDetails(
        smsSender: String,
        rawMessage: String,
        paymentMethod: String
    ): MoneyExtraDetails {
        val bankName = detectBankName(smsSender, rawMessage)
        val account = ACCOUNT_REGEX.find(rawMessage)?.groupValues?.getOrNull(1)?.uppercase()
        val balMatch = BALANCE_REGEX.find(rawMessage)
        val balCurrency = balMatch?.groupValues?.getOrNull(1)?.uppercase().orEmpty()
        val balNum = balMatch?.groupValues?.getOrNull(2)
        val balSymbol = if (balCurrency == "$" || balCurrency == "USD") "$" else "₹"
        val availableBalance = balNum?.let { "$balSymbol$it" }
        val upiId = UPI_ID_REGEX.find(rawMessage)?.groupValues?.getOrNull(1)
        val category = classifyIncomeCategory(rawMessage, paymentMethod)
        return MoneyExtraDetails(
            bankName = bankName,
            accountNumber = account,
            availableBalance = availableBalance,
            upiId = upiId,
            category = category
        )
    }

    private fun detectBankName(sender: String, body: String): String {
        val combined = "$sender $body".uppercase()
        return when {
            combined.contains("HDFC") -> "HDFC Bank"
            combined.contains("SBI") -> "State Bank of India"
            combined.contains("ICICI") -> "ICICI Bank"
            combined.contains("AXIS") -> "Axis Bank"
            combined.contains("KOTAK") -> "Kotak Mahindra"
            combined.contains("CANARA") -> "Canara Bank"
            combined.contains("IOB") -> "Indian Overseas Bank"
            combined.contains("UNION") -> "Union Bank"
            sender.uppercase().contains("BOB") || BOB_BANK_REGEX.containsMatchIn(body) || combined.contains("BARODA") -> "Bank of Baroda"
            combined.contains("PNB") -> "Punjab National Bank"
            combined.contains("IDFC") -> "IDFC First Bank"
            combined.contains("INDUS") -> "IndusInd Bank"
            combined.contains("YESB") || combined.contains("YES BANK") -> "Yes Bank"
            combined.contains("PHONEPE") -> "PhonePe Wallet"
            combined.contains("GPAY") || combined.contains("GOOGLE PAY") -> "Google Pay"
            combined.contains("PAYTM") -> "Paytm Bank / Wallet"
            else -> sender.ifBlank { "Bank / UPI" }
        }
    }

    private fun classifyIncomeCategory(body: String, paymentMethod: String): String {
        val lower = body.lowercase()
        return when {
            lower.contains("salary") || lower.contains("payroll") || lower.contains("stipend") -> "SALARY"
            lower.contains("refund") || lower.contains("cashback") || lower.contains("reward") -> "REFUND / REWARD"
            lower.contains("interest") || lower.contains("dividend") -> "INTEREST / YIELD"
            paymentMethod in listOf("NEFT", "RTGS", "IMPS") -> "BANK TRANSFER"
            paymentMethod in listOf("Google Pay", "PhonePe", "Paytm", "BHIM UPI", "UPI") -> "UPI INCOME"
            else -> "DIRECT CREDIT"
        }
    }

    fun parse(sender: String, body: String): MoneyTransactionResult {
        val safeBody = body.take(1500)
        if (safeBody.isBlank()) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = safeBody)
        }

        // Reject debits, OTPs, payment requests, loan promos, failed txns
        if (NEGATIVE_KEYWORDS.containsMatchIn(safeBody)) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = safeBody)
        }

        // Require credit indicator
        if (!CREDIT_KEYWORDS.containsMatchIn(safeBody)) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = safeBody)
        }

        val amountMatch = AMOUNT_REGEX.find(safeBody)
            ?: TRAILING_AMOUNT_REGEX.find(safeBody)
            ?: return MoneyTransactionResult(isMoneyReceived = false, rawMessage = safeBody)

        val numericText = amountMatch.groupValues[1].replace(",", "")
        val amount = numericText.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            return MoneyTransactionResult(isMoneyReceived = false, rawMessage = safeBody)
        }

        val rawCurrency = CURRENCY_REGEX.find(amountMatch.value)?.value?.uppercase() ?: "INR"
        val currency = when {
            rawCurrency.contains("USD") || rawCurrency == "$" -> "USD"
            else -> "INR"
        }

        val formattedAmount = formatAmount(amount, currency)
        val paymentMethod = detectPaymentMethod(safeBody, sender)
        val source = extractSource(safeBody, sender)
        val refId = UTR_REGEX.find(safeBody)?.groupValues?.getOrNull(1)?.trim()

        return MoneyTransactionResult(
            isMoneyReceived = true,
            amount = amount,
            formattedAmount = formattedAmount,
            currency = currency,
            senderSource = source,
            paymentMethod = paymentMethod,
            referenceId = refId,
            rawMessage = safeBody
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
