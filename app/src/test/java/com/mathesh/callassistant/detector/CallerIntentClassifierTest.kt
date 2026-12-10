package com.mathesh.callassistant.detector

import org.junit.Assert.*
import org.junit.Test

class CallerIntentClassifierTest {

    @Test
    fun `detects urgent emergency message`() {
        val res = CallerIntentClassifier.classify("Urgent please call me back immediately!")
        assertEquals("URGENT", res.tag)
        assertTrue(res.isUrgent)
    }

    @Test
    fun `detects delivery or visitor at gate`() {
        val res = CallerIntentClassifier.classify("Amazon delivery parcel waiting at your gate")
        assertEquals("DELIVERY", res.tag)
        assertTrue(res.isUrgent)
    }

    @Test
    fun `detects work or meeting context`() {
        val res = CallerIntentClassifier.classify("Client meeting rescheduled to 4 PM")
        assertEquals("WORK", res.tag)
        assertFalse(res.isUrgent)
    }

    @Test
    fun `classifies normal message cleanly`() {
        val res = CallerIntentClassifier.classify("Just wanted to say hello")
        assertEquals("MESSAGE", res.tag)
        assertFalse(res.isUrgent)
    }
}
