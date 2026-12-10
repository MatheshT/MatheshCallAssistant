package com.mathesh.callassistant.detector

data class CallerIntentResult(
    val tag: String,
    val isUrgent: Boolean,
    val summary: String
)

object CallerIntentClassifier {

    private val URGENT_REGEX = Regex(
        "\\b(urgent|emergency|asap|immediately|hospital|accident|help|critical|right now|pick up)\\b",
        RegexOption.IGNORE_CASE
    )

    private val DELIVERY_REGEX = Regex(
        "\\b(delivery|package|parcel|courier|amazon|flipkart|swiggy|zomato|blinkit|zepto|gate|door|security|otp for delivery|arrived)\\b",
        RegexOption.IGNORE_CASE
    )

    private val MEETING_REGEX = Regex(
        "\\b(meeting|call|zoom|teams|meet|interview|office|client|project|deadline|schedule|reschedule)\\b",
        RegexOption.IGNORE_CASE
    )

    private val CALLBACK_REGEX = Regex(
        "\\b(call back|callback|call me|ring me|free|let me know|ping me)\\b",
        RegexOption.IGNORE_CASE
    )

    fun classify(message: String): CallerIntentResult {
        if (message.isBlank()) {
            return CallerIntentResult(tag = "GENERAL", isUrgent = false, summary = "No text")
        }

        return when {
            URGENT_REGEX.containsMatchIn(message) -> CallerIntentResult(
                tag = "URGENT",
                isUrgent = true,
                summary = "High-priority / Urgent message"
            )
            DELIVERY_REGEX.containsMatchIn(message) -> CallerIntentResult(
                tag = "DELIVERY",
                isUrgent = true,
                summary = "Delivery or visitor waiting"
            )
            MEETING_REGEX.containsMatchIn(message) -> CallerIntentResult(
                tag = "WORK",
                isUrgent = false,
                summary = "Work or meeting update"
            )
            CALLBACK_REGEX.containsMatchIn(message) -> CallerIntentResult(
                tag = "CALLBACK",
                isUrgent = false,
                summary = "Requested a callback"
            )
            else -> CallerIntentResult(
                tag = "MESSAGE",
                isUrgent = false,
                summary = "General reply"
            )
        }
    }
}
