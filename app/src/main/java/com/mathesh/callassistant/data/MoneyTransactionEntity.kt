package com.mathesh.callassistant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "money_transactions")
data class MoneyTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val formattedAmount: String,
    val currency: String = "INR",
    val senderSource: String,
    val paymentMethod: String,
    val referenceId: String? = null,
    val smsSender: String,
    val rawMessage: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
