package com.mathesh.callassistant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val phoneNumber: String,
    val contactName: String?,
    val timestamp: Long = System.currentTimeMillis(),
    val callType: String = "MISSED", // MISSED, REJECTED, SMS, SMS_SPAM, SPAM_CALL
    val autoReplySent: Boolean = false,
    val autoReplyContent: String? = null,
    val callerReplyMessage: String? = null,
    val replyTimestamp: Long? = null,
    val status: String = "PENDING", // PENDING, SMS_SENT, REPLIED, SPAM, DISMISSED
    val isSpam: Boolean = false,
    val spamScore: Int = 0,
    val spamCategory: String? = null,
    val spamReason: String? = null,
    val intentTag: String? = null, // URGENT, DELIVERY, WORK, CALLBACK, MESSAGE
    val isUrgent: Boolean = false,
    val repeatCount: Int = 1
)
