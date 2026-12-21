package com.mathesh.callassistant.detector

import org.junit.Assert.*
import org.junit.Test

class PhoneNumberUtilsTest {

    @Test
    fun `normalize strips spaces and hyphens`() {
        assertEquals("+919876543210", PhoneNumberUtils.normalize("+91 98765-43210"))
        assertEquals("+919876543210", PhoneNumberUtils.normalize("tel:+91 98765 43210"))
        assertEquals("+919876543210", PhoneNumberUtils.normalize("Tel:+91 98765 43210"))
        assertEquals("+919876543210", PhoneNumberUtils.normalize("SIP:+919876543210"))
    }

    @Test
    fun `matches compares last 10 digits across country code formats`() {
        assertTrue(PhoneNumberUtils.matches("+919876543210", "9876543210"))
        assertTrue(PhoneNumberUtils.matches("09876543210", "+91 98765 43210"))
        assertFalse(PhoneNumberUtils.matches("9876543210", "9123456789"))
    }

    @Test
    fun `alphanumeric and international helpers work`() {
        assertTrue(PhoneNumberUtils.isAlphanumericSender("AD-HDFCBK"))
        assertFalse(PhoneNumberUtils.isAlphanumericSender("+919876543210"))
        assertTrue(PhoneNumberUtils.isInternational("+14155551234"))
        assertFalse(PhoneNumberUtils.isInternational("+919876543210"))
    }

    @Test
    fun `sanitizeDialable blocks ussd mmi and invalid uri characters`() {
        assertNull(PhoneNumberUtils.sanitizeDialable("*21*9876543210#"))
        assertNull(PhoneNumberUtils.sanitizeDialable("#31#9876543210"))
        assertNull(PhoneNumberUtils.sanitizeDialable("9876543210;postd=123"))
        assertNull(PhoneNumberUtils.sanitizeDialable("AD-HDFCBK"))
        assertEquals("+919876543210", PhoneNumberUtils.sanitizeDialable("tel:+91 98765-43210"))
        assertTrue(PhoneNumberUtils.isSafeSmsRecipient("+919876543210"))
        assertFalse(PhoneNumberUtils.isSafeSmsRecipient("*99#"))
        assertFalse(PhoneNumberUtils.isSafeSmsRecipient("1800"))
    }
}
