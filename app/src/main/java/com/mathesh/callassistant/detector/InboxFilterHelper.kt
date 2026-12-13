package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.CallLogEntity

enum class InboxFilter(val key: String, val label: String) {
    ALL("ALL", "ALL"),
    CALLS_RECEIVED("CALLS_IN", "CALL RECEIVED"),
    CALLS_SENT("CALLS_OUT", "CALL SENT"),
    MESSAGES_RECEIVED("MSG_IN", "MSG RECEIVED"),
    MESSAGES_SENT("MSG_OUT", "MSG SENT"),
    URGENT("URGENT", "URGENT")
}

object InboxFilterHelper {

    fun isCallReceived(log: CallLogEntity): Boolean {
        return !log.isSpam && log.callType in setOf("INCOMING", "MISSED", "REJECTED")
    }

    fun isCallSent(log: CallLogEntity): Boolean {
        return !log.isSpam && log.callType == "OUTGOING"
    }

    fun isMessageReceived(log: CallLogEntity): Boolean {
        return !log.isSpam && (!log.callerReplyMessage.isNullOrBlank() || log.callType == "SMS")
    }

    fun isMessageSent(log: CallLogEntity): Boolean {
        return !log.isSpam && (log.autoReplySent || log.callType == "SMS_OUTGOING")
    }

    fun filter(
        logs: List<CallLogEntity>,
        filter: InboxFilter,
        query: String = ""
    ): List<CallLogEntity> {
        val q = query.trim()
        return logs.filter { log ->
            val matchesFilter = when (filter) {
                InboxFilter.ALL -> true
                InboxFilter.CALLS_RECEIVED -> isCallReceived(log)
                InboxFilter.CALLS_SENT -> isCallSent(log)
                InboxFilter.MESSAGES_RECEIVED -> isMessageReceived(log)
                InboxFilter.MESSAGES_SENT -> isMessageSent(log)
                InboxFilter.URGENT -> log.isUrgent
            }
            val matchesQuery = q.isEmpty() ||
                log.phoneNumber.contains(q, ignoreCase = true) ||
                (log.contactName?.contains(q, ignoreCase = true) == true) ||
                (log.callerReplyMessage?.contains(q, ignoreCase = true) == true) ||
                (log.autoReplyContent?.contains(q, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
    }

    fun countFor(logs: List<CallLogEntity>, filter: InboxFilter): Int {
        return when (filter) {
            InboxFilter.ALL -> logs.size
            InboxFilter.CALLS_RECEIVED -> logs.count { isCallReceived(it) }
            InboxFilter.CALLS_SENT -> logs.count { isCallSent(it) }
            InboxFilter.MESSAGES_RECEIVED -> logs.count { isMessageReceived(it) }
            InboxFilter.MESSAGES_SENT -> logs.count { isMessageSent(it) }
            InboxFilter.URGENT -> logs.count { it.isUrgent }
        }
    }
}
