package com.mathesh.callassistant.detector

data class MoneyTransactionResult(
    val isMoneyReceived: Boolean,
    val amount: Double = 0.0,
    val formattedAmount: String = "",
    val currency: String = "INR",
    val senderSource: String = "",
    val paymentMethod: String = "Bank / UPI",
    val referenceId: String? = null,
    val rawMessage: String = ""
)
