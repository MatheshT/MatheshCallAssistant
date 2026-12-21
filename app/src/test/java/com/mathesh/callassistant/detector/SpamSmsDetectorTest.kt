package com.mathesh.callassistant.detector

import org.junit.Assert.*
import org.junit.Test

class SpamSmsDetectorTest {

    @Test
    fun `phishing kyc sms with shortened url is flagged as spam`() {
        val result = SpamSmsDetector.analyze(
            sender = "AX-ALERT-P",
            body = "URGENT: Your bank KYC expired. Click http://bit.ly/fix-kyc immediately!"
        )
        assertTrue(result.isSpam)
        assertTrue(result.confidence >= 50)
    }

    @Test
    fun `normal friend reply sms is not spam`() {
        val result = SpamSmsDetector.analyze(
            sender = "+919876543210",
            body = "Hey Mathesh, I will call you back in 10 minutes."
        )
        assertFalse(result.isSpam)
    }

    @Test
    fun `custom blocked keyword flags sms as spam`() {
        val result = SpamSmsDetector.analyze(
            sender = "UNKNOWN",
            body = "Exclusive crypto airdrop waiting for you",
            blockedKeywords = setOf("crypto airdrop")
        )
        assertTrue(result.isSpam)
        assertEquals("Blocked Keyword", result.category)
    }

    @Test
    fun `shortened url rule respects word boundary`() {
        val benign = SpamSmsDetector.analyze(
            sender = "UNKNOWN",
            body = "View your debit.ly/receipt for order 42"
        )
        assertEquals(0, benign.confidence)
        assertEquals("Normal", benign.category)

        val bareShortLink = SpamSmsDetector.analyze(
            sender = "UNKNOWN",
            body = "Open bit.ly/check-now"
        )
        assertEquals(35, bareShortLink.confidence)
        assertEquals("Suspicious Link", bareShortLink.category)
    }
}
