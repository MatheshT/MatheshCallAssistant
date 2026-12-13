package com.mathesh.callassistant.detector

import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenTextFormatterTest {

    @Test
    fun formatsPhoneNumbersAsTwoDigitSpokenPairs() {
        assertEquals(
            "22, 45, 67, 89, 10",
            SpokenTextFormatter.formatPhoneNumberForSpeech("2245678910")
        )
        assertEquals(
            "plus 9 1, 98, 76, 54, 32, zero 1",
            SpokenTextFormatter.formatPhoneNumberForSpeech("+91 98765-43201")
        )
        assertEquals(
            "22, 45",
            SpokenTextFormatter.formatPhoneNumberForSpeech("2245")
        )
        assertEquals(
            "22, 45, 7",
            SpokenTextFormatter.formatPhoneNumberForSpeech("22457")
        )
    }

    @Test
    fun formatsInrAndUsdMoneyAmountsAccuratelyForTts() {
        assertEquals(
            "1 thousand 5 hundred rupees",
            SpokenTextFormatter.formatMoneyForSpeech(1500.0, "INR")
        )
        assertEquals(
            "1 thousand 5 hundred rupees and 50 paise",
            SpokenTextFormatter.formatMoneyForSpeech(1500.50, "INR")
        )
        assertEquals(
            "1 lakh 25 thousand rupees",
            SpokenTextFormatter.formatMoneyForSpeech(125000.0, "INR")
        )
        assertEquals(
            "4 hundred 50 rupees",
            SpokenTextFormatter.formatMoneyForSpeech(450.0, "INR")
        )
        assertEquals(
            "45 dollars and 25 cents",
            SpokenTextFormatter.formatMoneyForSpeech(45.25, "USD")
        )
    }
}
