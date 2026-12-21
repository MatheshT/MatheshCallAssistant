package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.data.TopPriorityEntity
import org.junit.Assert.*
import org.junit.Test

class PriorityMatcherTest {

    private val priorities = listOf(
        TopPriorityEntity(id = 1, displayName = "Mom", phoneNumber = "+91 98765 43210", relationTag = "FAMILY"),
        TopPriorityEntity(id = 2, displayName = "Arun Kumar", phoneNumber = null, relationTag = "BOSS")
    )

    @Test
    fun `matches priority by phone number regardless of formatting`() {
        val hit = PriorityMatcher.findMatch("9876543210", null, priorities)
        assertNotNull(hit)
        assertEquals("Mom", hit?.displayName)
    }

    @Test
    fun `matches priority by caller name even without phone number`() {
        val hit = PriorityMatcher.findMatch("+919000011111", "Arun Kumar Office", priorities)
        assertNotNull(hit)
        assertEquals("BOSS", hit?.relationTag)
    }

    @Test
    fun `matches money transaction by sender source and builds unified feed`() {
        val calls = listOf(
            CallLogEntity(id = 10, phoneNumber = "+919876543210", contactName = "Mom", timestamp = 1000L),
            CallLogEntity(id = 11, phoneNumber = "+919999988888", contactName = "Stranger", timestamp = 2000L)
        )
        val txns = listOf(
            MoneyTransactionEntity(
                id = 20,
                amount = 2500.0,
                formattedAmount = "₹2,500",
                senderSource = "ARUN KUMAR",
                paymentMethod = "Google Pay",
                smsSender = "AD-HDFCBK",
                rawMessage = "Rs.2500 credited from ARUN KUMAR",
                timestamp = 3000L
            ),
            MoneyTransactionEntity(
                id = 21,
                amount = 100.0,
                formattedAmount = "₹100",
                senderSource = "Random Shop",
                paymentMethod = "PhonePe",
                smsSender = "VM-SBI",
                rawMessage = "Rs.100 credited",
                timestamp = 4000L
            )
        )

        val feed = PriorityMatcher.buildUnifiedFeed(priorities, calls, txns)
        assertEquals(2, feed.size)
        assertTrue(feed[0] is PriorityFeedItem.MoneyReceived)
        assertTrue(feed[1] is PriorityFeedItem.CallOrMessage)
    }

    @Test
    fun `money matcher ignores punctuated phone entries with fewer than six digits`() {
        val noisyPriorities = listOf(
            TopPriorityEntity(id = 9, displayName = "TestEntry", phoneNumber = "  - 123", relationTag = "VIP")
        )
        val txn = MoneyTransactionEntity(
            id = 30,
            amount = 1234.0,
            formattedAmount = "₹1,234",
            senderSource = "OTHER",
            paymentMethod = "UPI",
            smsSender = "AD-HDFCBK",
            rawMessage = "Rs.1234 credited to A/c XX1230"
        )
        assertNull(PriorityMatcher.findMoneyMatch(txn, noisyPriorities))
    }
}
