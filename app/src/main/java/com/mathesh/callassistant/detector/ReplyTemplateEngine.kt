package com.mathesh.callassistant.detector

object ReplyTemplateEngine {

    data class PresetTemplate(
        val id: String,
        val label: String,
        val template: String
    )

    val PRESETS = listOf(
        PresetTemplate(
            id = "default",
            label = "Default Receptionist",
            template = "Hi {caller}, {owner} is not able to answer right now. What message would you like to leave? Please reply to this SMS and I will inform {owner}."
        ),
        PresetTemplate(
            id = "meeting",
            label = "In a Meeting",
            template = "Hi {caller}, {owner} is currently in a meeting and couldn't take your call. Please reply with your message and I will inform {owner} right away."
        ),
        PresetTemplate(
            id = "driving",
            label = "Driving",
            template = "Hi {caller}, {owner} is driving right now and cannot answer calls. Please text what you wanted to say and I will notify {owner}."
        ),
        PresetTemplate(
            id = "busy",
            label = "Busy / Study",
            template = "Hi {caller}, {owner} is busy at the moment. Please reply to this SMS with your message so {owner} can get back to you soon."
        )
    )

    fun render(
        template: String,
        callerName: String?,
        ownerName: String = "Mathesh"
    ): String {
        val cleanOwner = ownerName.ifBlank { "Mathesh" }
        val hasNamedCaller = !callerName.isNullOrBlank()
        val rendered = template
            .replace("{owner}", cleanOwner)
            .replace("{caller}", if (hasNamedCaller) callerName!! else "")
            .replace(Regex("\\s+,"), ",")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
        return rendered
    }
}
