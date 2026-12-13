package com.mathesh.callassistant.detector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoReplyEligibilityEvaluatorTest {

    @Test
    fun blocksSpamCompanyTollFreeAndShortNumbers() {
        val telemarketer = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "+911409876543",
            contactName = null,
            isTopPriority = false,
            isWhitelisted = false,
            isBlocked = false,
            isSpam = true
        )
        assertFalse(telemarketer.allowed)
        assertEquals("SPAM", telemarketer.statusLabel)

        val tollFree = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "18001234567",
            contactName = null,
            isTopPriority = false,
            isWhitelisted = false,
            isBlocked = false,
            isSpam = false
        )
        assertFalse(tollFree.allowed)
        assertEquals("COMPANY_SKIP", tollFree.statusLabel)

        val corporateLandline = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "08045678900",
            contactName = null,
            isTopPriority = false,
            isWhitelisted = false,
            isBlocked = false,
            isSpam = false
        )
        assertFalse(corporateLandline.allowed)
        assertEquals("COMPANY_SKIP", corporateLandline.statusLabel)

        val alphaSender = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "AD-HDFCBK",
            contactName = null,
            isTopPriority = false,
            isWhitelisted = false,
            isBlocked = false,
            isSpam = false
        )
        assertFalse(alphaSender.allowed)
    }

    @Test
    fun blocksUnauthorizedUnknownMobileWhenAuthorizedOnlyEnabled() {
        val unknownMobile = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "+919876543210",
            contactName = null,
            isTopPriority = false,
            isWhitelisted = false,
            isBlocked = false,
            isSpam = false,
            authorizedOnlyEnabled = true
        )
        assertFalse(unknownMobile.allowed)
        assertEquals("UNAUTH_SKIP", unknownMobile.statusLabel)
    }

    @Test
    fun allowsSavedContactVipAndWhitelistedPeople() {
        val contact = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "+919876543210",
            contactName = "Arun",
            isTopPriority = false,
            isWhitelisted = false,
            isBlocked = false,
            isSpam = false
        )
        assertTrue(contact.allowed)

        val vip = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "+919123456789",
            contactName = null,
            isTopPriority = true,
            isWhitelisted = false,
            isBlocked = false,
            isSpam = false
        )
        assertTrue(vip.allowed)

        val whitelisted = AutoReplyEligibilityEvaluator.evaluate(
            phoneNumber = "+919988776655",
            contactName = null,
            isTopPriority = false,
            isWhitelisted = true,
            isBlocked = false,
            isSpam = false
        )
        assertTrue(whitelisted.allowed)
    }
}
