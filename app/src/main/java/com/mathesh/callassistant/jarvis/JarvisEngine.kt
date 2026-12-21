package com.mathesh.callassistant.jarvis

import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.detector.MoneyAnalytics
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.detector.PhoneNumberUtils
import com.mathesh.callassistant.detector.ReplyTemplateEngine
import com.mathesh.callassistant.detector.SpokenTextFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface JarvisAction {
    data object None : JarvisAction
    data class SetAssistantEnabled(val enabled: Boolean) : JarvisAction
    data class SetReplyPreset(val presetId: String, val label: String, val template: String) : JarvisAction
    data class BlockNumber(val value: String) : JarvisAction
    data class WhitelistNumber(val value: String) : JarvisAction
    data object ClearSpamLogs : JarvisAction
    data class SetDarkTheme(val dark: Boolean) : JarvisAction
    data class SpeakText(val text: String) : JarvisAction

    // Full Phone Control Actions
    data object CheckBattery : JarvisAction
    data class MakeCall(val target: String) : JarvisAction
    data class SendSms(val target: String, val message: String) : JarvisAction
    data class ToggleFlashlight(val enable: Boolean) : JarvisAction
    data class SetBrightness(val percent: Int) : JarvisAction
    data class AdjustVolume(val mode: String) : JarvisAction
    data class SetAlarm(val hour: Int, val minute: Int) : JarvisAction
    data class SetTimer(val seconds: Int) : JarvisAction
    data class OpenApp(val appQuery: String) : JarvisAction
    data class TestLoudAlert(val title: String) : JarvisAction
    data object StopLoudAlert : JarvisAction
    data class SetRingerMode(val mode: String) : JarvisAction
}

data class JarvisResponse(
    val reply: String,
    val speechText: String,
    val badge: String = "JARVIS",
    val action: JarvisAction = JarvisAction.None
)

object JarvisEngine {

    private val PHONE_EXTRACT_REGEX = Regex("(\\+?\\d[\\d\\s-]{5,15}\\d)")
    private val CALL_CMD_REGEX = Regex("^(?:please\\s+)?(?:make\\s+a\\s+call\\s+to|call|dial|ring)\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val SMS_TO_REGEX = Regex("^(?:please\\s+)?(?:send\\s+(?:an?\\s+)?(?:sms|text|message)\\s+to|text|sms)\\s+([A-Za-z0-9+\\s-]{2,30}?)\\s+(?:saying|that|:|message)\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val BRIGHTNESS_REGEX = Regex("(\\d{1,3})\\s*%?")
    private val ALARM_REGEX = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?", RegexOption.IGNORE_CASE)
    private val TIMER_REGEX = Regex("(\\d+)\\s*(hour|hours|hr|hrs|minute|minutes|min|mins|second|seconds|sec|secs)", RegexOption.IGNORE_CASE)
    private val OPEN_APP_REGEX = Regex("^(?:please\\s+)?(?:open|launch|start)\\s+(.+)$", RegexOption.IGNORE_CASE)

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

        val spokenTodayMoney = SpokenTextFormatter.formatMoneyForSpeech(stats.todayTotal)
        val spoken = buildString {
            append("Hello $ownerName. ")
            append("You have ${callLogs.size} missed calls, with $urgentCount marked urgent and $replyCount caller replies. ")
            append("Your spam shield has blocked ${spamLogs.size} threats. ")
            append("Today you received $spokenTodayMoney.")
            if (latestUrgent != null) {
                val who = latestUrgent.contactName ?: SpokenTextFormatter.formatPhoneNumberForSpeech(latestUrgent.phoneNumber)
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
        transactions: List<MoneyTransactionEntity>,
        calendar: Calendar = Calendar.getInstance()
    ): JarvisResponse {
        val q = input.trim()
        val lower = q.lowercase()

        if (q.isBlank()) {
            return JarvisResponse(
                reply = "Ready, $ownerName. Ask me anything or control your phone.",
                speechText = "Ready, $ownerName.",
                badge = "READY"
            )
        }

        // 1. Time & Date
        if (containsAny(lower, "what time", "tell time", "current time", "time is it", "time & date", "time and date", "today's date", "what date", "what day")) {
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(calendar.time)
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(calendar.time)
            val msg = "It is $timeStr on $dateStr."
            return JarvisResponse(msg, msg, "CLOCK")
        }

        // 2. Battery Check
        if (containsAny(lower, "battery", "charge level", "power level")) {
            return JarvisResponse(
                reply = "Checking battery status...",
                speechText = "Checking battery.",
                badge = "POWER",
                action = JarvisAction.CheckBattery
            )
        }

        // 2b. Loud Alert Control
        if (containsAny(lower, "stop loud", "stop alert", "stop ring", "silence alarm")) {
            return JarvisResponse(
                reply = "Stopping loud priority ring...",
                speechText = "Loud alert stopped.",
                badge = "PRIORITY",
                action = JarvisAction.StopLoudAlert
            )
        }
        if (containsAny(lower, "test loud", "ring loud", "loud alert")) {
            return JarvisResponse(
                reply = "Triggering silent-bypass loud ring test...",
                speechText = "Testing loud priority alert.",
                badge = "PRIORITY",
                action = JarvisAction.TestLoudAlert("JARVIS LOUD ALERT TEST")
            )
        }

        // 2c. Phone Sound / Ringer Mode Control (Silent / Vibrate -> Normal)
        if (containsAny(lower, "normal mode", "ring mode", "ringer normal", "unmute phone", "sound on", "loud mode")) {
            return JarvisResponse(
                reply = "Switching phone to NORMAL Ring mode...",
                speechText = "Switching phone to normal ring mode.",
                badge = "RINGER",
                action = JarvisAction.SetRingerMode("NORMAL")
            )
        }
        if (containsAny(lower, "vibrate mode", "switch to vibrate", "phone vibrate")) {
            return JarvisResponse(
                reply = "Switching phone to VIBRATE mode...",
                speechText = "Switching phone to vibrate mode.",
                badge = "RINGER",
                action = JarvisAction.SetRingerMode("VIBRATE")
            )
        }
        if (containsAny(lower, "silent mode", "switch to silent", "phone silent")) {
            return JarvisResponse(
                reply = "Switching phone to SILENT mode...",
                speechText = "Switching phone to silent mode.",
                badge = "RINGER",
                action = JarvisAction.SetRingerMode("SILENT")
            )
        }

        // 3. Flashlight / Torch
        if (containsAny(lower, "flashlight", "torch")) {
            val turnOn = !containsAny(lower, "off", "disable", "stop", "close")
            return JarvisResponse(
                reply = if (turnOn) "Turning Flashlight ON..." else "Turning Flashlight OFF...",
                speechText = if (turnOn) "Flashlight on." else "Flashlight off.",
                badge = "TORCH",
                action = JarvisAction.ToggleFlashlight(turnOn)
            )
        }

        // 4. Display Brightness
        if (containsAny(lower, "brightness", "dim screen", "brighten screen", "full bright")) {
            val pct = when {
                lower.contains("dim") -> 20
                lower.contains("full") || lower.contains("max") -> 100
                lower.contains("half") || lower.contains("medium") -> 50
                else -> BRIGHTNESS_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(5, 100) ?: 70
            }
            return JarvisResponse(
                reply = "Adjusting display brightness to $pct%...",
                speechText = "Setting brightness to $pct percent.",
                badge = "DISPLAY",
                action = JarvisAction.SetBrightness(pct)
            )
        }

        // 5. Volume Control
        if (containsAny(lower, "volume panel")) {
            return JarvisResponse(
                reply = "Opening Volume Panel...",
                speechText = "Opening volume panel.",
                badge = "AUDIO",
                action = JarvisAction.OpenApp("volume panel")
            )
        }
        if (containsAny(lower, "volume up", "increase volume", "louder", "volume down", "decrease volume", "quieter", "mute", "unmute", "max volume")) {
            val mode = when {
                lower.contains("unmute") -> "unmute"
                lower.contains("mute") -> "mute"
                lower.contains("max") -> "max"
                lower.contains("down") || lower.contains("decrease") || lower.contains("quieter") -> "down"
                else -> "up"
            }
            return JarvisResponse(
                reply = "Adjusting volume ($mode)...",
                speechText = "Volume $mode.",
                badge = "AUDIO",
                action = JarvisAction.AdjustVolume(mode)
            )
        }

        // 6. Set Alarm & Timer
        if (lower.contains("alarm")) {
            val match = ALARM_REGEX.find(lower)
            if (match != null) {
                var hour = match.groupValues[1].toIntOrNull() ?: 7
                val minute = match.groupValues[2].toIntOrNull() ?: 0
                val amPm = match.groupValues[3].lowercase()
                if (amPm == "pm" && hour < 12) hour += 12
                if (amPm == "am" && hour == 12) hour = 0
                val formatted = String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                return JarvisResponse(
                    reply = "Setting alarm for $formatted...",
                    speechText = "Setting alarm for $formatted.",
                    badge = "ALARM",
                    action = JarvisAction.SetAlarm(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                )
            }
        }
        if (lower.contains("timer")) {
            val match = TIMER_REGEX.find(lower)
            if (match != null) {
                val num = match.groupValues[1].toIntOrNull() ?: 1
                val unit = match.groupValues[2].lowercase()
                val seconds = when {
                    unit.startsWith("h") -> num * 3600
                    unit.startsWith("m") -> num * 60
                    else -> num
                }
                return JarvisResponse(
                    reply = "Setting timer for $num $unit...",
                    speechText = "Starting timer for $num $unit.",
                    badge = "TIMER",
                    action = JarvisAction.SetTimer(seconds)
                )
            }
        }

        // 7. Send SMS by Contact Name / Number
        val smsMatch = SMS_TO_REGEX.find(q)
        if (smsMatch != null) {
            val target = smsMatch.groupValues[1].trim()
            val body = smsMatch.groupValues[2].trim()
            if (target.isNotEmpty() && body.isNotEmpty()) {
                return JarvisResponse(
                    reply = "Sending SMS to $target: \"$body\"",
                    speechText = "Sending message to $target.",
                    badge = "SMS",
                    action = JarvisAction.SendSms(target, body)
                )
            }
        }

        // 8. Make Phone Call by Contact Name / Number
        val callMatch = CALL_CMD_REGEX.find(q)
        if (callMatch != null) {
            val target = callMatch.groupValues[1].trim()
            if (target.isNotEmpty() && !containsAny(target.lowercase(), "logs", "history", "summary", "status", "count")) {
                return JarvisResponse(
                    reply = "Calling $target...",
                    speechText = "Calling $target.",
                    badge = "CALL",
                    action = JarvisAction.MakeCall(target)
                )
            }
        }

        // 9. Open Installed Apps & Quick System Panels
        val openMatch = OPEN_APP_REGEX.find(q)
        if (openMatch != null) {
            val appName = openMatch.groupValues[1].trim()
            if (appName.isNotEmpty()) {
                return JarvisResponse(
                    reply = "Opening $appName...",
                    speechText = "Opening $appName.",
                    badge = "LAUNCH",
                    action = JarvisAction.OpenApp(appName)
                )
            }
        }
        if (containsAny(lower, "wifi panel", "wi-fi panel", "wifi settings", "bluetooth settings")) {
            val panel = if (lower.contains("bluetooth")) "bluetooth" else "wifi"
            return JarvisResponse(
                reply = "Opening $panel panel...",
                speechText = "Opening $panel.",
                badge = "SYSTEM",
                action = JarvisAction.OpenApp(panel)
            )
        }

        // 10. Voice Briefing / Daily Summary
        if (containsAny(lower, "brief", "summary", "status", "report", "update", "what did i miss", "recap")) {
            val shouldSpeak = containsAny(lower, "read", "speak", "voice", "brief")
            return buildDailyBriefing(ownerName, callLogs, spamLogs, transactions, speak = shouldSpeak)
        }

        // 11. Assistant ON / OFF Commands
        if (containsAny(lower, "pause assistant", "turn off assistant", "disable assistant", "stop assistant")) {
            val msg = "Assistant paused. Auto-replies are now OFF."
            return JarvisResponse(msg, msg, "ACTION", JarvisAction.SetAssistantEnabled(false))
        }
        if (containsAny(lower, "resume assistant", "turn on assistant", "enable assistant", "start assistant", "activate")) {
            val msg = "Assistant activated. Receptionist, Spam Shield, and Money Alerts are ONLINE."
            return JarvisResponse(msg, msg, "ACTION", JarvisAction.SetAssistantEnabled(true))
        }

        // 12. Preset Modes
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
        if (containsAny(lower, "default mode", "reset mode", "default template")) {
            val preset = ReplyTemplateEngine.PRESETS.first { it.id == "default" }
            val msg = "Restored Default Receptionist template."
            return JarvisResponse(
                reply = msg,
                speechText = "Default receptionist mode restored.",
                badge = "MODE",
                action = JarvisAction.SetReplyPreset(preset.id, preset.label, preset.template)
            )
        }

        // 13. Theme Commands
        if (containsAny(lower, "dark mode", "midnight mode", "midnight brutal")) {
            val msg = "Switched UI to Midnight Brutal Mode."
            return JarvisResponse(msg, msg, "THEME", JarvisAction.SetDarkTheme(true))
        }
        if (containsAny(lower, "light mode", "cream mode", "cream brutal")) {
            val msg = "Switched UI to Cream Brutal Mode."
            return JarvisResponse(msg, msg, "THEME", JarvisAction.SetDarkTheme(false))
        }

        // 14. Block / Whitelist / Clear Spam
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

        // 15. Money Queries
        if (containsAny(lower, "money", "received", "gpay", "phonepe", "paytm", "upi", "payment", "neft", "imps", "how much", "income", "credit")) {
            return handleMoneyQuery(lower, transactions)
        }

        // 16. Urgent / Delivery / Missed Calls Queries
        if (containsAny(lower, "urgent", "priority", "delivery", "parcel", "gate", "call", "missed", "reply", "message", "who")) {
            return handleCallQuery(lower, callLogs)
        }

        // 17. Spam Queries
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

        // 18. Fallback Help
        val help = buildString {
            appendLine("I am Jarvis, your phone control & call assistant. Try:")
            appendLine("• \"What time is it?\" / \"Battery status\"")
            appendLine("• \"Call Karthik\" / \"Send SMS to Priya saying On my way\"")
            appendLine("• \"Flashlight ON\" / \"Brightness 75%\" / \"Volume up\"")
            appendLine("• \"Set alarm for 6:30 am\" / \"Open WhatsApp\" / \"WiFi panel\"")
            appendLine("• \"Daily briefing\" / \"Money today\" / \"Meeting mode\"")
        }.trim()
        return JarvisResponse(help, "Try asking for the time, battery, calling a contact, toggling flashlight, or your daily briefing.", "HELP")
    }

    private fun handleMoneyQuery(lower: String, transactions: List<MoneyTransactionEntity>): JarvisResponse {
        if (transactions.isEmpty()) {
            val msg = "No money credits logged yet."
            return JarvisResponse(msg, msg, "MONEY")
        }

        val methodFilter = listOf("google pay", "gpay", "phonepe", "paytm", "upi", "neft", "imps")
            .firstOrNull { lower.contains(it) }
        val filteredByMethod = if (methodFilter != null) {
            val normalizedMethod = if (methodFilter == "gpay") "google pay" else methodFilter
            transactions.filter { it.paymentMethod.lowercase().contains(normalizedMethod) }
        } else {
            transactions
        }

        val paymentKeywords = setOf("upi", "gpay", "google pay", "phonepe", "paytm", "neft", "imps", "rtgs")
        val senderMatch = transactions.firstOrNull {
            val candidate = it.senderSource.trim().lowercase()
            candidate.length >= 3 &&
                candidate !in paymentKeywords &&
                Regex("\\b${Regex.escape(candidate)}\\b").containsMatchIn(lower)
        }

        if (senderMatch != null) {
            val targetCurrency = senderMatch.currency
            val fromSender = transactions.filter {
                it.senderSource.equals(senderMatch.senderSource, ignoreCase = true) &&
                    it.currency.equals(targetCurrency, ignoreCase = true)
            }
            val sum = fromSender.sumOf { it.amount }
            val formatted = MoneyReceivedParser.formatAmount(sum, targetCurrency)
            val msg = "Received $formatted across ${fromSender.size} transaction(s) from ${senderMatch.senderSource}."
            val spokenSum = SpokenTextFormatter.formatMoneyForSpeech(sum, targetCurrency)
            return JarvisResponse(
                msg,
                "Received $spokenSum across ${fromSender.size} transactions from ${senderMatch.senderSource}.",
                "MONEY"
            )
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
            speechText = "Today you received ${SpokenTextFormatter.formatMoneyForSpeech(stats.todayTotal)}. All-time total is ${SpokenTextFormatter.formatMoneyForSpeech(stats.allTimeTotal)}.",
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
        val firstWho = first.contactName ?: SpokenTextFormatter.formatPhoneNumberForSpeech(first.phoneNumber)
        return JarvisResponse(
            reply = msg,
            speechText = "You have ${targetList.size} ${if (wantUrgent) "urgent " else ""}items. Latest is from $firstWho.",
            badge = if (wantUrgent) "URGENT" else "INBOX"
        )
    }

    private fun containsAny(text: String, vararg needles: String): Boolean {
        return needles.any { text.contains(it) }
    }

    private val WAKE_WORD_REGEX = Regex("\\b(?:hey|ok|hi)?\\s*jarvis\\b[,:\\s]*(.*)", RegexOption.IGNORE_CASE)

    fun extractWakeCommand(spokenText: String): String? {
        val match = WAKE_WORD_REGEX.find(spokenText.trim()) ?: return null
        val command = match.groupValues.getOrNull(1)?.trim().orEmpty()
        return command.ifEmpty { "daily briefing" }
    }
}
