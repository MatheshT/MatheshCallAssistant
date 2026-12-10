package com.mathesh.callassistant.jarvis

import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import org.junit.Assert.*
import org.junit.Test

class JarvisEngineTest {

    private val sampleCalls = listOf(
        CallLogEntity(
            phoneNumber = "+919876543210",
            contactName = "Karthik",
            callerReplyMessage = "Urgent delivery waiting at gate",
            intentTag = "DELIVERY",
            isUrgent = true,
            autoReplySent = true
        ),
        CallLogEntity(
            phoneNumber = "+919111111111",
            contactName = "Priya",
            autoReplySent = true
        )
    )

    private val sampleSpam = listOf(
        CallLogEntity(
            phoneNumber = "1409876543",
            contactName = null,
            callType = "SPAM_CALL",
            isSpam = true,
            spamScore = 85,
            spamCategory = "Telemarketer"
        )
    )

    private val sampleMoney = listOf(
        MoneyTransactionEntity(
            amount = 1500.0,
            formattedAmount = "₹1,500",
            senderSource = "ARUN",
            paymentMethod = "Google Pay",
            smsSender = "AD-HDFCBK",
            rawMessage = "Rs.1500 credited"
        )
    )

    @Test
    fun `daily briefing summarizes calls, spam, and money`() {
        val res = JarvisEngine.buildDailyBriefing("Mathesh", sampleCalls, sampleSpam, sampleMoney, speak = true)
        assertEquals("BRIEFING", res.badge)
        assertTrue(res.reply.contains("Missed Calls Logged: 2"))
        assertTrue(res.reply.contains("Spam Shield Blocked: 1"))
        assertTrue(res.reply.contains("₹1,500"))
        assertTrue(res.action is JarvisAction.SpeakText)
    }

    @Test
    fun `money query filters by sender name`() {
        val res = JarvisEngine.processCommand("How much money from Arun?", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals("MONEY", res.badge)
        assertTrue(res.reply.contains("₹1,500"))
        assertTrue(res.reply.contains("ARUN"))
    }

    @Test
    fun `urgent query returns priority calls`() {
        val res = JarvisEngine.processCommand("Any urgent calls?", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals("URGENT", res.badge)
        assertTrue(res.reply.contains("Karthik"))
        assertTrue(res.reply.contains("DELIVERY"))
    }

    @Test
    fun `meeting mode and pause commands return structured actions`() {
        val meeting = JarvisEngine.processCommand("Switch to meeting mode", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertTrue(meeting.action is JarvisAction.SetReplyPreset)
        assertEquals("meeting", (meeting.action as JarvisAction.SetReplyPreset).presetId)

        val pause = JarvisEngine.processCommand("Pause assistant", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetAssistantEnabled(false), pause.action)
    }

    @Test
    fun `block command extracts phone number`() {
        val res = JarvisEngine.processCommand("Block 1409876543", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.BlockNumber("1409876543"), res.action)
    }
}
