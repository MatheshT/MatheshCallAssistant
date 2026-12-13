package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.MoneyTransactionEntity
import org.junit.Assert.*
import org.junit.Test

class MoneyAnalyticsTest {

    @Test
    fun `computes totals, top sender and payment rail breakdown`() {
        val now = 1_700_000_000_000L
        val txns = listOf(
            MoneyTransactionEntity(
                amount = 1500.0,
                formattedAmount = "₹1,500",
                senderSource = "ARUN",
                paymentMethod = "Google Pay",
                smsSender = "AD-HDFC",
                rawMessage = "credited 1500",
                timestamp = now - 1000L
            ),
            MoneyTransactionEntity(
                amount = 500.0,
                formattedAmount = "₹500",
                senderSource = "PRIYA",
                paymentMethod = "PhonePe",
                smsSender = "VM-SBI",
                rawMessage = "credited 500",
                timestamp = now - (3L * 24L * 60L * 60L * 1000L)
            )
        )

        val stats = MoneyAnalytics.computeStats(txns, nowMillis = now)
        assertEquals(1500.0, stats.todayTotal, 0.01)
        assertEquals(2000.0, stats.weekTotal, 0.01)
        assertEquals(2000.0, stats.allTimeTotal, 0.01)
        assertEquals(2, stats.totalCount)
        assertEquals(1000.0, stats.averageCredit, 0.01)
        assertEquals(1500.0, stats.highestAmount, 0.01)
        assertEquals("ARUN", stats.highestSender)
        assertEquals("ARUN", stats.topSender)
        assertEquals(2, stats.methodBreakdowns.size)
        assertEquals(2, stats.senderBreakdowns.size)
        assertEquals("Google Pay", stats.methodBreakdowns.first().method)
    }
}
