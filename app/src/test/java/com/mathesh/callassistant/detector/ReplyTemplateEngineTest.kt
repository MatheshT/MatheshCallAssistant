package com.mathesh.callassistant.detector

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplyTemplateEngineTest {

    @Test
    fun `renders template with caller and owner names`() {
        val rendered = ReplyTemplateEngine.render(
            template = "Hi {caller}, {owner} is busy.",
            callerName = "Karthik",
            ownerName = "Mathesh"
        )
        assertEquals("Hi Karthik, Mathesh is busy.", rendered)
    }

    @Test
    fun `renders cleanly when caller name is null`() {
        val rendered = ReplyTemplateEngine.render(
            template = "Hi {caller}, {owner} cannot answer.",
            callerName = null,
            ownerName = "Mathesh"
        )
        assertEquals("Hi, Mathesh cannot answer.", rendered)
    }

    @Test
    fun `collapses whitespace before commas and repeated spaces for any greeting`() {
        val rendered = ReplyTemplateEngine.render(
            template = "Hello {caller} ,   {owner}   is away.",
            callerName = null,
            ownerName = "Mathesh"
        )
        assertEquals("Hello, Mathesh is away.", rendered)
    }
}
