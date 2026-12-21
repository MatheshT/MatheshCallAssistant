package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.data.TopPriorityEntity

sealed class PriorityFeedItem(val timestamp: Long) {
    data class CallOrMessage(
        val log: CallLogEntity,
        val matchedPriority: TopPriorityEntity
    ) : PriorityFeedItem(log.replyTimestamp ?: log.timestamp)

    data class MoneyReceived(
        val transaction: MoneyTransactionEntity,
        val matchedPriority: TopPriorityEntity
    ) : PriorityFeedItem(transaction.timestamp)
}

object PriorityMatcher {

    fun findMatch(
        phoneOrSender: String?,
        contactName: String?,
        priorities: List<TopPriorityEntity>
    ): TopPriorityEntity? {
        if (priorities.isEmpty()) return null
        val cleanPhone = phoneOrSender?.trim().orEmpty()
        val cleanName = contactName?.trim().orEmpty()

        return priorities.firstOrNull { entry ->
            val phoneMatches = !entry.phoneNumber.isNullOrBlank() &&
                cleanPhone.isNotBlank() &&
                PhoneNumberUtils.matches(entry.phoneNumber, cleanPhone)

            val nameMatches = entry.displayName.isNotBlank() && (
                (cleanName.isNotBlank() && cleanName.contains(entry.displayName, ignoreCase = true)) ||
                    (cleanPhone.isNotBlank() && cleanPhone.contains(entry.displayName, ignoreCase = true))
                )

            phoneMatches || nameMatches
        }
    }

    fun findMoneyMatch(
        txn: MoneyTransactionEntity,
        priorities: List<TopPriorityEntity>
    ): TopPriorityEntity? {
        if (priorities.isEmpty()) return null
        return priorities.firstOrNull { entry ->
            val name = entry.displayName.trim()
            val phone = entry.phoneNumber?.trim().orEmpty()
            val nameHit = name.length >= 2 && (
                txn.senderSource.contains(name, ignoreCase = true) ||
                    txn.smsSender.contains(name, ignoreCase = true) ||
                    txn.rawMessage.contains(name, ignoreCase = true)
                )
            val phoneDigits = PhoneNumberUtils.digitsOnly(phone)
            val phoneHit = phoneDigits.length >= 6 && (
                txn.rawMessage.contains(phoneDigits.takeLast(10)) ||
                    PhoneNumberUtils.matches(phone, txn.smsSender)
                )
            nameHit || phoneHit
        }
    }

    fun buildUnifiedFeed(
        priorities: List<TopPriorityEntity>,
        callLogs: List<CallLogEntity>,
        transactions: List<MoneyTransactionEntity>
    ): List<PriorityFeedItem> {
        if (priorities.isEmpty()) return emptyList()

        val callItems = callLogs.mapNotNull { log ->
            val match = findMatch(log.phoneNumber, log.contactName, priorities)
            if (match != null) PriorityFeedItem.CallOrMessage(log, match) else null
        }

        val moneyItems = transactions.mapNotNull { txn ->
            val match = findMoneyMatch(txn, priorities)
            if (match != null) PriorityFeedItem.MoneyReceived(txn, match) else null
        }

        return (callItems + moneyItems).sortedByDescending { it.timestamp }
    }
}
