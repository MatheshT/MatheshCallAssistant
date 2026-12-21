package com.mathesh.callassistant.detector

import org.junit.Assert.*
import org.junit.Test

class SpamCallDetectorTest {

    @Test
    fun `telemarketer 140 prefix is flagged as spam`() {
        val result = SpamCallDetector.analyze("1409876543")
        assertTrue(result.isSpam)
        assertTrue(result.confidence >= 50)
        assertEquals("Telemarketer", result.category)
    }

    @Test
    fun `saved contact is trusted`() {
        val result = SpamCallDetector.analyze(
            phoneNumber = "1409876543",
            contactName = "Office Support"
        )
        assertFalse(result.isSpam)
        assertEquals(0, result.confidence)
    }

    @Test
    fun `custom blocklist overrides saved contact`() {
        val result = SpamCallDetector.analyze(
            phoneNumber = "+91 98765 43210",
            contactName = "Spammer",
            blockedNumbers = setOf("9876543210")
        )
        assertTrue(result.isSpam)
        assertEquals(100, result.confidence)
    }

    @Test
    fun `vip whitelist protects unsaved international number`() {
        val result = SpamCallDetector.analyze(
            phoneNumber = "+14155551234",
            allowedNumbers = setOf("+14155551234"),
            blockUnknownInternational = true
        )
        assertFalse(result.isSpam)
    }

    @Test
    fun `repeating digits are flagged as spoof`() {
        val result = SpamCallDetector.analyze("9999999999")
        assertTrue(result.isSpam)
        assertEquals("Suspected Spoof", result.category)
    }

    @Test
    fun `short digit blocklist entry with punctuation does not block broad prefix`() {
        val result = SpamCallDetector.analyze(
            phoneNumber = "9840123499",
            blockedNumbers = setOf(" - 9", "+ 1")
        )
        assertFalse(result.isSpam)

        val realPrefix = SpamCallDetector.analyze(
            phoneNumber = "9840123499",
            blockedNumbers = setOf("984")
        )
        assertTrue(realPrefix.isSpam)
        assertEquals("Blocked Number", realPrefix.category)
    }
}
