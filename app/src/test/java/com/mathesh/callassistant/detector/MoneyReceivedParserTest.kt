package com.mathesh.callassistant.detector

import org.junit.Assert.*
import org.junit.Test

class MoneyReceivedParserTest {

    @Test
    fun `parses hdfc upi credit sms accurately`() {
        val res = MoneyReceivedParser.parse(
            sender = "AD-HDFCBK",
            body = "Rs.1,500.00 credited to your A/c XX1234 via UPI/GPay from ARUN KUMAR. UTR: 634512987654."
        )
        assertTrue(res.isMoneyReceived)
        assertEquals(1500.0, res.amount, 0.01)
        assertEquals("Google Pay", res.paymentMethod)
        assertEquals("ARUN KUMAR", res.senderSource)
        assertEquals("634512987654", res.referenceId)
    }

    @Test
    fun `parses phonepe received sms`() {
        val res = MoneyReceivedParser.parse(
            sender = "VM-PHONEPE",
            body = "You have received Rs 450 from Priya S via PhonePe. Txn ID: T2612101430"
        )
        assertTrue(res.isMoneyReceived)
        assertEquals(450.0, res.amount, 0.01)
        assertEquals("PhonePe", res.paymentMethod)
        assertEquals("Priya S", res.senderSource)
    }

    @Test
    fun `ignores debit sms`() {
        val res = MoneyReceivedParser.parse(
            sender = "AD-HDFCBK",
            body = "Rs. 500.00 debited from your A/c XX1234 at Amazon."
        )
        assertFalse(res.isMoneyReceived)
    }

    @Test
    fun `ignores otp and payment request sms`() {
        val otpRes = MoneyReceivedParser.parse(
            sender = "AD-SBI",
            body = "Your OTP for Rs. 2,000 credited request is 482910"
        )
        assertFalse(otpRes.isMoneyReceived)

        val reqRes = MoneyReceivedParser.parse(
            sender = "GPAY",
            body = "Priya has requested Rs. 500 on GPay. Approve to pay."
        )
        assertFalse(reqRes.isMoneyReceived)
    }

    @Test
    fun `ignores pre approved loan spam`() {
        val loanRes = MoneyReceivedParser.parse(
            sender = "AX-LOAN-P",
            body = "Pre-approved loan of Rs. 50,000 credited to your account in 2 mins!"
        )
        assertFalse(loanRes.isMoneyReceived)
    }

    @Test
    fun `extracts bank, masked account, balance, upi and category details`() {
        val msg = "Rs.12,500.00 credited to your A/c XX4321 via UPI from rahul@okhdfcbank. UTR: 9988776655. Avl Bal: Rs.48,900.50"
        val details = MoneyReceivedParser.extractDetails("AD-HDFCBK", msg, "UPI")
        assertEquals("HDFC Bank", details.bankName)
        assertEquals("XX4321", details.accountNumber)
        assertEquals("₹48,900.50", details.availableBalance)
        assertEquals("rahul@okhdfcbank", details.upiId)
        assertEquals("UPI INCOME", details.category)
    }

    @Test
    fun `parses large amounts with and without commas accurately`() {
        val noComma10k = MoneyReceivedParser.parse(
            sender = "JD-SBIINB",
            body = "Your A/c XX1234 is credited by Rs.10000 from ARUN via IMPS."
        )
        assertTrue(noComma10k.isMoneyReceived)
        assertEquals(10000.0, noComma10k.amount, 0.01)
        assertEquals("₹10,000", noComma10k.formattedAmount)

        val comma10k = MoneyReceivedParser.parse(
            sender = "AD-HDFCBK",
            body = "INR 10,000.00 credited to your A/c XX9988 via NEFT from ACME."
        )
        assertTrue(comma10k.isMoneyReceived)
        assertEquals(10000.0, comma10k.amount, 0.01)

        val lakhNoComma = MoneyReceivedParser.parse(
            sender = "VM-ICICIB",
            body = "Received Rs 150000.50 from CLIENT via RTGS."
        )
        assertTrue(lakhNoComma.isMoneyReceived)
        assertEquals(150000.50, lakhNoComma.amount, 0.01)

        val trailingInr = MoneyReceivedParser.parse(
            sender = "AD-AXISBK",
            body = "Credited 25000 INR to your A/c XX1122 from SURESH."
        )
        assertTrue(trailingInr.isMoneyReceived)
        assertEquals(25000.0, trailingInr.amount, 0.01)
    }
}
