package com.mathesh.callassistant.jarvis

import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.detector.MoneyAnalytics
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.detector.PhoneNumberUtils
import com.mathesh.callassistant.detector.ReplyTemplateEngine

sealed interface JarvisAction {
    data object None : JarvisAction
    data class SetAssistantEnabled(val enabled: Boolean) : JarvisAction
    data class SetReplyPreset(val presetId: String, val label: String, val template: String) : JarvisAction
    data class BlockNumber(val value: String) : JarvisAction
    data class WhitelistNumber(val value: String) : JarvisAction
    data object ClearSpamLogs : JarvisAction
    data class SetDarkTheme(val dark: Boolean) : JarvisAction
    data class SpeakText(val text: String) : JarvisAction
}

data class JarvisResponse(
    val reply: String,
    val speechText: String,
    val badge: String = "JARVIS",
    val action: JarvisAction = JarvisAction.None
)

object JarvisEngine {

    private val PHONE_EXTRACT_REGEX = Regex("(\\+?\\d[\\d\\s-]{5,15}\\d)")

    fun buildDailyBriefing(
        ownerName: String,
        callLogs: List<CallLogEntity>,
        spamLogs: List<CallLogEntity>,
        transactions: List<MoneyTransactionEntity>,
        speak: Boolean = false
    ): JarvisResponse {
        val urgentCount = callLogs.count { it.isUrgent }
        val replyCount = callLogs.count { !it.callerReplyMessage.isNullOrBlank() }
        val stats = MoneyAnalytics.computeStats(transactions)
        val todayMoney = MoneyReceivedParser.formatAmount(stats.todayTotal)

        val latestUrgent = callLogs.firstOrNull { it.isUrgent }
        val latestReply = callLogs.firstOrNull { !it.callerReplyMessage.isNullOrBlank() }

        val text = buildString {
            appendLine("Hello $ownerName. Here is your live status briefing:")
            appendLine("• Missed Calls Logged: ${callLogs.size} ($replyCount replies, $urgentCount urgent)")
            appendLine("• Spam Shield Blocked: ${spamLogs.size} threats")
            appendLine("• Money Received Today: $todayMoney (All-time: ${MoneyReceivedParser.formatAmount(stats.allTimeTotal)})")
            if (latestUrgent != null) {
                val who = latestUrgent.contactName ?: latestUrgent.phoneNumber
                appendLine("• Priority Alert: $who [${latestUrgent.intentTag ?: "URGENT"}]")
            }
            if (latestReply != null) {
                val who = latestReply.contactName ?: latestReply.phoneNumber
                append("• Latest Reply from $who: \"${latestReply.callerReplyMessage}\"")
            }
        }.trim()

        val spoken = buildString {
            append("Hello $ownerName. ")
            append("You have ${callLogs.size} missed calls, with $urgentCount marked urgent and $replyCount caller replies. ")
            append("Your spam shield has blocked ${spamLogs.size} threats. ")
            append("Today you received ${todayMoney.replace("₹", "rupees ")}.")
            if (latestUrgent != null) {
                val who = latestUrgent.contactName ?: latestUrgent.phoneNumber
                append(" Priority alert from $who.")
            }
        }

        return JarvisResponse(
            reply = text,
            speechText = spoken,
            badge = "BRIEFING",
            action = if (speak) JarvisAction.SpeakText(spoken) else JarvisAction.None
        )
    }

    fun processCommand(
        input: String,
        ownerName: String,
        callLogs: List<CallLogEntity>,
        spamLogs: List<CallLogEntity>,
        transactions: List<MoneyTransactionEntity>
    ): JarvisResponse {
        val q = input.trim()
        val lower = q.lowercase()

        if (q.isBlank()) {
            return JarvisResponse(
                reply = "Ready, $ownerName. Ask about calls, urgent messages, money credits, spam, or give a command.",
                speechText = "Ready, $ownerName.",
                badge = "READY"
            )
        }

        // 1. Voice Briefing / Daily Summary
        if (containsAny(lower, "brief", "summary", "status", "report", "update", "what did i miss", "recap")) {
            val shouldSpeak = containsAny(lower, "read", "speak", "voice", "brief")
            return buildDailyBriefing(ownerName, callLogs, spamLogs, transactions, speak = shouldSpeak)
        }

        // 2. Assistant ON / OFF Commands
        if (containsAny(lower, "pause assistant", "turn off assistant", "disable assistant", "stop assistant")) {
            val msg = "Assistant paused. Auto-replies are now OFF."
            return JarvisResponse(msg, msg, "ACTION", JarvisAction.SetAssistantEnabled(false))
        }
        if (containsAny(lower, "resume assistant", "turn on assistant", "enable assistant", "start assistant", "activate")) {
            val msg = "Assistant activated. Receptionist, Spam Shield, and Money Alerts are ONLINE."
            return JarvisResponse(msg, msg, "ACTION", JarvisAction.SetAssistantEnabled(true))
        }

        // 3. Preset Modes (Meeting, Driving, Busy, Default)
        if (containsAny(lower, "meeting mode", "in a meeting", "meeting")) {
            val preset = ReplyTemplateEngine.PRESETS.first { it.id == "meeting" }
            val msg = "Switched auto-reply to Meeting Mode: \"${preset.template}\""
            return JarvisResponse(
                reply = msg,
                speechText = "Meeting mode activated, $ownerName.",
                badge = "MODE",
                action = JarvisAction.SetReplyPreset(preset.id, preset.label, preset.template)
            )
        }
        if (containsAny(lower, "driving mode", "driving")) {
            val preset = ReplyTemplateEngine.PRESETS.first { it.id == "driving" }
            val msg = "Switched auto-reply to Driving Mode: \"${preset.template}\""
            return JarvisResponse(
                reply = msg,
                speechText = "Driving mode activated, $ownerName.",
                badge = "MODE",
                action = JarvisAction.SetReplyPreset(preset.id, preset.label, preset.template)
            )
        }
        if (containsAny(lower, "busy mode", "study mode", "busy")) {
            val preset = ReplyTemplateEngine.PRESETS.first { it.id == "busy" }
            val msg = "Switched auto-reply to Busy Mode: \"${preset.template}\""
            return JarvisResponse(
                reply = msg,
                speechText = "Busy mode activated, $ownerName.",
                badge = "MODE",
                action = JarvisAction.SetReplyPreset(preset.id, preset.label, preset.template)
            )
        }
        if (containsAny(lower, "default mode", "normal mode", "reset mode")) {
            val preset = ReplyTemplateEngine.PRESETS.first { it.id == "default" }
            val msg = "Restored Default Receptionist template."
            return JarvisResponse(
                reply = msg,
                speechText = "Default receptionist mode restored.",
                badge = "MODE",
                action = JarvisAction.SetReplyPreset(preset.id, preset.label, preset.template)
            )
        }

        // 4. Theme Commands
        if (containsAny(lower, "dark mode", "midnight mode", "midnight brutal")) {
            val msg = "Switched UI to Midnight Brutal Mode."
            return JarvisResponse(msg, msg, "THEME", JarvisAction.SetDarkTheme(true))
        }
        if (containsAny(lower, "light mode", "cream mode", "cream brutal")) {
            val msg = "Switched UI to Cream Brutal Mode."
            return JarvisResponse(msg, msg, "THEME", JarvisAction.SetDarkTheme(false))
        }

        // 5. Block / Whitelist / Clear Spam Commands
        if (lower.startsWith("block ") || lower.contains("block number")) {
            val extracted = PHONE_EXTRACT_REGEX.find(q)?.value?.let { PhoneNumberUtils.normalize(it) }
            if (!extracted.isNullOrBlank()) {
                val msg = "Added $extracted to permanent Spam Blocklist."
                return JarvisResponse(msg, msg, "SHIELD", JarvisAction.BlockNumber(extracted))
            }
            return JarvisResponse(
                reply = "Tell me the number to block, e.g. \"block 9876543210\".",
                speechText = "Please specify a phone number to block.",
                badge = "SHIELD"
            )
        }
        if (lower.startsWith("allow ") || lower.startsWith("vip ") || lower.contains("whitelist")) {
            val extracted = PHONE_EXTRACT_REGEX.find(q)?.value?.let { PhoneNumberUtils.normalize(it) }
            if (!extracted.isNullOrBlank()) {
                val msg = "Added $extracted to VIP Trusted Whitelist."
                return JarvisResponse(msg, msg, "VIP", JarvisAction.WhitelistNumber(extracted))
            }
        }
        if (containsAny(lower, "clear spam", "delete spam")) {
            val msg = "Cleared all ${spamLogs.size} quarantined spam records."
            return JarvisResponse(msg, msg, "SHIELD", JarvisAction.ClearSpamLogs)
        }

        // 6. Money Queries
        if (containsAny(lower, "money", "received", "gpay", "phonepe", "paytm", "upi", "payment", "neft", "imps", "how much", "income", "credit")) {
            return handleMoneyQuery(lower, transactions)
        }

        // 7. Urgent / Delivery / Missed Calls Queries
        if (containsAny(lower, "urgent", "priority", "delivery", "parcel", "gate", "call", "missed", "reply", "message", "who")) {
            return handleCallQuery(lower, callLogs)
        }

        // 8. Spam Queries
        if (containsAny(lower, "spam", "scam", "phishing", "telemarketer")) {
            if (spamLogs.isEmpty()) {
                val msg = "Your Spam Shield is clean — 0 spam calls or phishing SMS caught."
                return JarvisResponse(msg, msg, "SHIELD")
            }
            val calls = spamLogs.count { it.callType != "SMS_SPAM" }
            val sms = spamLogs.count { it.callType == "SMS_SPAM" }
            val latest = spamLogs.first()
            val msg = buildString {
                appendLine("Spam Shield blocked ${spamLogs.size} threats ($calls calls, $sms SMS).")
                append("Latest: ${latest.phoneNumber} [${latest.spamCategory ?: "SPAM"} ${latest.spamScore}%]")
            }
            return JarvisResponse(msg, "Spam shield blocked ${spamLogs.size} threats.", "SHIELD")
        }

        // 9. Fallback Help
        val help = buildString {
            appendLine("I am Jarvis, your offline command assistant. Try asking:")
            appendLine("• \"Daily briefing\" or \"Read briefing\"")
            appendLine("• \"How much money did I receive today?\"")
            appendLine("• \"Any urgent calls or delivery messages?\"")
            appendLine("• \"Switch to meeting mode\" / \"Driving mode\"")
            appendLine("• \"Block 1409876543\" / \"Midnight mode\"")
        }.trim()
        return JarvisResponse(help, "Try asking for your daily briefing, money today, urgent calls, or meeting mode.", "HELP")
    }

    private fun handleMoneyQuery(lower: String, transactions: List<MoneyTransactionEntity>): JarvisResponse {
        if (transactions.isEmpty()) {
            val msg = "No money credits logged yet."
            return JarvisResponse(msg, msg, "MONEY")
        }

        // Check if user asked about a specific payment rail or sender
        val methodFilter = listOf("google pay", "gpay", "phonepe", "paytm", "upi", "neft", "imps")
            .firstOrNull { lower.contains(it) }
        val filteredByMethod = if (methodFilter != null) {
            val normalizedMethod = if (methodFilter == "gpay") "google pay" else methodFilter
            transactions.filter { it.paymentMethod.lowercase().contains(normalizedMethod) }
        } else {
            transactions
        }

        // Check if user mentioned a sender name present in transactions
        val senderMatch = transactions.firstOrNull {
            it.senderSource.length >= 3 && lower.contains(it.senderSource.lowercase())
        }

        if (senderMatch != null) {
            val fromSender = transactions.filter { it.senderSource.equals(senderMatch.senderSource, ignoreCase = true) }
            val sum = fromSender.sumOf { it.amount }
            val formatted = MoneyReceivedParser.formatAmount(sum)
            val msg = "Received $formatted across ${fromSender.size} transaction(s) from ${senderMatch.senderSource}."
            return JarvisResponse(msg, msg.replace("₹", "rupees "), "MONEY")
        }

        val stats = MoneyAnalytics.computeStats(filteredByMethod)
        val today = MoneyReceivedParser.formatAmount(stats.todayTotal)
        val week = MoneyReceivedParser.formatAmount(stats.weekTotal)
        val all = MoneyReceivedParser.formatAmount(stats.allTimeTotal)
        val latest = filteredByMethod.firstOrNull()

        val msg = buildString {
            if (methodFilter != null) {
                appendLine("Money via ${methodFilter.uppercase()}: $all (${filteredByMethod.size} txns)")
            } else {
                appendLine("Today: $today | 7-Day: $week | All-Time: $all")
            }
            if (!stats.topSender.isNullOrBlank()) {
                appendLine("Top Sender: ${stats.topSender}")
            }
            if (latest != null) {
                append("Latest: +${latest.formattedAmount} from ${latest.senderSource} (${latest.paymentMethod})")
            }
        }.trim()

        return JarvisResponse(
            reply = msg,
            speechText = "Today you received ${today.replace("₹", "rupees ")}. All-time total is ${all.replace("₹", "rupees ")}.",
            badge = "MONEY"
        )
    }

    private fun handleCallQuery(lower: String, callLogs: List<CallLogEntity>): JarvisResponse {
        if (callLogs.isEmpty()) {
            val msg = "No missed calls or replies in your Inbox."
            return JarvisResponse(msg, msg, "INBOX")
        }

        val wantUrgent = containsAny(lower, "urgent", "priority", "delivery", "parcel", "gate")
        val targetList = if (wantUrgent) callLogs.filter { it.isUrgent } else callLogs

        if (targetList.isEmpty()) {
            val msg = "No urgent or delivery messages found. Total missed calls: ${callLogs.size}."
            return JarvisResponse(msg, msg, "INBOX")
        }

        val topItems = targetList.take(3)
        val msg = buildString {
            appendLine(if (wantUrgent) "Found ${targetList.size} priority item(s):" else "Latest ${topItems.size} Inbox item(s) of ${callLogs.size}:")
            topItems.forEach { log ->
                val who = log.contactName ?: log.phoneNumber
                val tag = log.intentTag?.let { " [$it]" } ?: ""
                val replyPart = log.callerReplyMessage?.let { " — \"$it\"" } ?: if (log.autoReplySent) " — Auto-SMS sent" else ""
                appendLine("• $who$tag$replyPart")
            }
        }.trim()

        val first = topItems.first()
        val firstWho = first.contactName ?: first.phoneNumber
        return JarvisResponse(
            reply = msg,
            speechText = "You have ${targetList.size} ${if (wantUrgent) "urgent " else ""}items. Latest is from $firstWho.",
            badge = if (wantUrgent) "URGENT" else "INBOX"
        )
    }

    private fun containsAny(text: String, vararg needles: String): Boolean {
        return needles.any { text.contains(it) }
    }
}
