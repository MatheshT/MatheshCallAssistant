package com.mathesh.callassistant.jarvis

import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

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

    @Test
    fun `tell time and battery commands work`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 15, 45, 0)
        }
        val timeRes = JarvisEngine.processCommand("What time is it?", "Mathesh", sampleCalls, sampleSpam, sampleMoney, cal)
        assertEquals("CLOCK", timeRes.badge)
        assertTrue(timeRes.reply.contains("03:45"))

        val battRes = JarvisEngine.processCommand("Check battery status", "Mathesh", sampleCalls, sampleSpam, sampleMoney, cal)
        assertEquals(JarvisAction.CheckBattery, battRes.action)
    }

    @Test
    fun `call and sms commands parse contact targets`() {
        val callRes = JarvisEngine.processCommand("Call Karthik", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.MakeCall("Karthik"), callRes.action)

        val smsRes = JarvisEngine.processCommand("Send SMS to Priya saying I am in a meeting", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SendSms("Priya", "I am in a meeting"), smsRes.action)
    }

    @Test
    fun `flashlight brightness volume alarm timer and app launch parse cleanly`() {
        val flashOn = JarvisEngine.processCommand("Flashlight ON", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.ToggleFlashlight(true), flashOn.action)

        val flashOff = JarvisEngine.processCommand("Torch off", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.ToggleFlashlight(false), flashOff.action)

        val bright = JarvisEngine.processCommand("Set brightness 75%", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetBrightness(75), bright.action)

        val vol = JarvisEngine.processCommand("Volume up", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.AdjustVolume("up"), vol.action)

        val alarm = JarvisEngine.processCommand("Set alarm for 6:30 pm", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetAlarm(18, 30), alarm.action)

        val timer = JarvisEngine.processCommand("Set timer for 5 minutes", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetTimer(300), timer.action)

        val openApp = JarvisEngine.processCommand("Open WhatsApp", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.OpenApp("WhatsApp"), openApp.action)

        val loudTest = JarvisEngine.processCommand("Test loud alert", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertTrue(loudTest.action is JarvisAction.TestLoudAlert)

        val loudStop = JarvisEngine.processCommand("Stop loud alert", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.StopLoudAlert, loudStop.action)

        val normalMode = JarvisEngine.processCommand("Normal mode", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetRingerMode("NORMAL"), normalMode.action)

        val vibrateMode = JarvisEngine.processCommand("Vibrate mode", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetRingerMode("VIBRATE"), vibrateMode.action)

        val silentMode = JarvisEngine.processCommand("Silent mode", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetRingerMode("SILENT"), silentMode.action)
    }

    @Test
    fun `extractWakeCommand parses wake word and ignores unrelated speech`() {
        assertEquals("what time is it", JarvisEngine.extractWakeCommand("Hey Jarvis what time is it"))
        assertEquals("call Mom", JarvisEngine.extractWakeCommand("Jarvis, call Mom"))
        assertEquals("daily briefing", JarvisEngine.extractWakeCommand("Jarvis"))
        assertNull(JarvisEngine.extractWakeCommand("hello how are you"))
    }

    @Test
    fun `default template mode does not collide with normal ringer mode`() {
        val defaultRes = JarvisEngine.processCommand("Default mode", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertTrue(defaultRes.action is JarvisAction.SetReplyPreset)
        assertEquals("default", (defaultRes.action as JarvisAction.SetReplyPreset).presetId)

        val normalRes = JarvisEngine.processCommand("Normal mode", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.SetRingerMode("NORMAL"), normalRes.action)
    }

    @Test
    fun `open flashscore does not toggle flashlight and call status does not dial`() {
        val openFlash = JarvisEngine.processCommand("Open Flashscore", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertEquals(JarvisAction.OpenApp("Flashscore"), openFlash.action)

        val callStatus = JarvisEngine.processCommand("Call status", "Mathesh", sampleCalls, sampleSpam, sampleMoney)
        assertFalse(callStatus.action is JarvisAction.MakeCall)
    }

    @Test
    fun `money sender query ignores payment keywords and respects currency`() {
        val txns = listOf(
            MoneyTransactionEntity(
                amount = 50.0,
                formattedAmount = "$50.00",
                currency = "USD",
                senderSource = "ACME",
                paymentMethod = "Bank Transfer",
                smsSender = "BANK",
                rawMessage = "USD 50.00 credited from ACME"
            ),
            MoneyTransactionEntity(
                amount = 200.0,
                formattedAmount = "₹200",
                currency = "INR",
                senderSource = "UPI",
                paymentMethod = "UPI",
                smsSender = "AD-SBI",
                rawMessage = "Rs. 200 credited via UPI"
            )
        )
        val acmeRes = JarvisEngine.processCommand("How much money from ACME?", "Mathesh", sampleCalls, sampleSpam, txns)
        assertTrue(acmeRes.reply.contains("$50.00"))

        val upiRes = JarvisEngine.processCommand("How much money via UPI?", "Mathesh", sampleCalls, sampleSpam, txns)
        assertTrue(upiRes.reply.contains("Money via UPI"))
    }
}
