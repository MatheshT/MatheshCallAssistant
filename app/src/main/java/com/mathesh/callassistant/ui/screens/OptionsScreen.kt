package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.R
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.detector.ReplyTemplateEngine
import com.mathesh.callassistant.detector.ScheduleHelper
import com.mathesh.callassistant.service.AssistantGuardianService
import com.mathesh.callassistant.ui.components.BrutalButton
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.components.BrutalSectionHeader
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.JarvisVoiceHelper
import com.mathesh.callassistant.util.MoneyVoiceAnnouncer
import com.mathesh.callassistant.util.PhoneController
import com.mathesh.callassistant.util.PreferenceHelper
import com.mathesh.callassistant.util.VoiceModulationHelper
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun OptionsScreen(
    context: Context,
    prefs: PreferenceHelper,
    isCallScreeningRoleHeld: Boolean,
    brutalDarkMode: Boolean,
    isAssistantRunning: Boolean = prefs.isAssistantEnabled,
    onBrutalDarkModeChanged: (Boolean) -> Unit,
    onRequestCallScreeningRole: () -> Unit,
    onOwnerNameChanged: (String) -> Unit,
    onOpenScheduler: () -> Unit = {},
    onStartApp: () -> Unit = {},
    onStopApp: () -> Unit = {},
    onRequestReset: () -> Unit = {}
) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()
    val rules by CallAssistantApp.instance.database.spamRuleDao().getAllRules()
        .collectAsState(initial = emptyList())

    var ownerName by remember { mutableStateOf(prefs.ownerName) }
    var autoReplyEnabled by remember { mutableStateOf(prefs.autoReplyEnabled) }
    var contactsOnly by remember { mutableStateOf(prefs.autoReplyAuthorizedOnly) }
    var skipCompany by remember { mutableStateOf(prefs.skipCompanyCalls) }
    var urgentRepeat by remember { mutableStateOf(prefs.urgentRepeatDetection) }
    var scheduleEnabled by remember { mutableStateOf(prefs.scheduleEnabled) }
    var scheduleStart by remember { mutableIntStateOf(prefs.scheduleStartHour) }
    var scheduleEnd by remember { mutableIntStateOf(prefs.scheduleEndHour) }
    var messageText by remember { mutableStateOf(prefs.replyMessage) }
    var cooldown by remember { mutableFloatStateOf(prefs.cooldownMinutes.toFloat()) }

    var spamDetectionEnabled by remember { mutableStateOf(prefs.spamDetectionEnabled) }
    var skipAutoReplyForSpam by remember { mutableStateOf(prefs.skipAutoReplyForSpam) }
    var autoRejectSpamCalls by remember { mutableStateOf(prefs.autoRejectSpamCalls) }
    var blockUnknownIntl by remember { mutableStateOf(prefs.blockUnknownInternational) }

    var moneyAlertsEnabled by remember { mutableStateOf(prefs.moneyAlertsEnabled) }
    var moneyMinAmount by remember { mutableIntStateOf(prefs.moneyMinAlertAmount) }
    var moneyVoiceReadout by remember { mutableStateOf(prefs.moneyVoiceReadoutEnabled) }
    var moneyPrivacyMode by remember { mutableStateOf(prefs.moneyPrivacyMode) }

    var newRuleInput by remember { mutableStateOf("") }
    var selectedRuleType by remember { mutableStateOf(SpamRuleEntity.TYPE_BLOCK_NUMBER) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Theme Mode
        item {
            BrutalCard(backgroundColor = BrutalYellow) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Neo-Brutalism Theme", BrutalCyan, Icons.Default.Palette)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (brutalDarkMode) "MIDNIGHT BRUTAL MODE" else "CREAM BRUTAL MODE",
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "Switch between Cream & Midnight Neo-Brutalism",
                                fontSize = 11.sp,
                                color = Color(0xFF111111)
                            )
                        }
                        BrutalCompactButton(
                            text = if (brutalDarkMode) "Use Cream" else "Use Dark",
                            onClick = {
                                val next = !brutalDarkMode
                                prefs.brutalDarkMode = next
                                onBrutalDarkModeChanged(next)
                            },
                            containerColor = Color.White
                        )
                    }
                }
            }
        }

        // 0b. Quick Phone Sound Mode Switcher (Silent / Vibrate -> Normal)
        item {
            var ringerMode by remember { mutableStateOf(PhoneController.getCurrentRingerMode(context)) }
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Phone Ringer Mode ($ringerMode)", BrutalLime, Icons.AutoMirrored.Filled.VolumeUp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Switch your mobile from Silent or Vibrate straight back to Normal Ring mode.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "NORMAL" to BrutalLime,
                            "VIBRATE" to BrutalCyan,
                            "SILENT" to BrutalRed
                        ).forEach { (mode, color) ->
                            val selected = ringerMode == mode
                            BrutalCompactButton(
                                text = mode,
                                onClick = {
                                    val msg = PhoneController.setRingerMode(context, mode, prefs.loudAlertVolumePercent)
                                    ringerMode = PhoneController.getCurrentRingerMode(context)
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                containerColor = if (selected) color else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BrutalButton(
                        text = "Open Sound Alarm Scheduler",
                        onClick = onOpenScheduler,
                        containerColor = BrutalYellow,
                        icon = Icons.Default.Alarm
                    )
                }
            }
        }

        // 1. Receptionist & Smart Schedule
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("AI Call Receptionist", BrutalCyan, Icons.Default.RecordVoiceOver)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = {
                            ownerName = it
                            prefs.ownerName = it.ifBlank { "Mathesh" }
                            onOwnerNameChanged(prefs.ownerName)
                        },
                        label = { Text("Your Name ({owner})") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    BrutalOptionRow(
                        title = "Auto-Reply SMS on Missed Calls",
                        subtitle = "Text callers automatically when you can't answer",
                        checked = autoReplyEnabled,
                        onCheckedChange = {
                            autoReplyEnabled = it
                            prefs.autoReplyEnabled = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Authorized People Only (SMS)",
                        subtitle = "Send auto-SMS only to Saved Contacts, VIP & Whitelisted numbers",
                        checked = contactsOnly,
                        onCheckedChange = {
                            contactsOnly = it
                            prefs.autoReplyAuthorizedOnly = it
                            prefs.autoReplyContactsOnly = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Block Company & Automated Auto-SMS",
                        subtitle = "Never reply to 140/160 spam, 1800/1860 toll-free, or company landlines",
                        checked = skipCompany,
                        onCheckedChange = {
                            skipCompany = it
                            prefs.skipCompanyCalls = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Urgent Repeat Caller Breakthrough",
                        subtitle = "Alert urgently if someone calls 2+ times in 5 mins",
                        checked = urgentRepeat,
                        onCheckedChange = {
                            urgentRepeat = it
                            prefs.urgentRepeatDetection = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Schedule Active Hours",
                        subtitle = if (scheduleEnabled) {
                            "Active ${ScheduleHelper.formatHourRange(scheduleStart, scheduleEnd)}"
                        } else {
                            "Currently active 24/7"
                        },
                        checked = scheduleEnabled,
                        onCheckedChange = {
                            scheduleEnabled = it
                            prefs.scheduleEnabled = it
                        }
                    )

                    if (scheduleEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BrutalCompactButton(
                                text = "Start: ${ScheduleHelper.formatHour(scheduleStart)}",
                                onClick = {
                                    scheduleStart = (scheduleStart + 1) % 24
                                    prefs.scheduleStartHour = scheduleStart
                                },
                                containerColor = BrutalYellow
                            )
                            BrutalCompactButton(
                                text = "End: ${ScheduleHelper.formatHour(scheduleEnd)}",
                                onClick = {
                                    scheduleEnd = (scheduleEnd + 1) % 24
                                    prefs.scheduleEndHour = scheduleEnd
                                },
                                containerColor = BrutalCyan
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "QUICK REPLY PRESETS",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReplyTemplateEngine.PRESETS.forEach { preset ->
                            val selected = messageText == preset.template
                            BrutalCompactButton(
                                text = preset.label,
                                onClick = {
                                    messageText = preset.template
                                    prefs.replyMessage = preset.template
                                },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        label = { Text("Reply Template ({caller}, {owner})") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalCompactButton(
                            text = "Reset",
                            onClick = {
                                messageText = PreferenceHelper.DEFAULT_MESSAGE
                                prefs.replyMessage = messageText
                                Toast.makeText(context, "Reset to default message", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = palette.surfaceAlt,
                            contentColor = palette.textPrimary
                        )
                        BrutalCompactButton(
                            text = "Save Template",
                            onClick = {
                                prefs.replyMessage = messageText
                                Toast.makeText(context, "Saved reply template", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = BrutalLime
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "ANTI-SPAM COOLDOWN: ${cooldown.toInt()} MIN",
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                    Slider(
                        value = cooldown,
                        onValueChange = {
                            cooldown = it
                            prefs.cooldownMinutes = it.toInt()
                        },
                        valueRange = 1f..30f,
                        steps = 28
                    )
                }
            }
        }

        // 2. Spam Shield
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Spam Call & SMS Shield", BrutalRed, Icons.Default.Shield)
                    Spacer(modifier = Modifier.height(8.dp))

                    BrutalOptionRow(
                        title = "Detect Spam Calls & Messages",
                        subtitle = "Identify telemarketers, scams, and phishing links",
                        checked = spamDetectionEnabled,
                        onCheckedChange = {
                            spamDetectionEnabled = it
                            prefs.spamDetectionEnabled = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Skip Auto-Reply for Spam",
                        subtitle = "Never send SMS to detected spam callers",
                        checked = skipAutoReplyForSpam,
                        onCheckedChange = {
                            skipAutoReplyForSpam = it
                            prefs.skipAutoReplyForSpam = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Auto-Reject Spam Calls",
                        subtitle = if (isCallScreeningRoleHeld) "Active via Android Call Screening" else "Requires Caller ID & Spam role",
                        checked = autoRejectSpamCalls,
                        onCheckedChange = {
                            autoRejectSpamCalls = it
                            prefs.autoRejectSpamCalls = it
                            if (it && !isCallScreeningRoleHeld) {
                                onRequestCallScreeningRole()
                            }
                        }
                    )
                    BrutalOptionRow(
                        title = "Flag Unknown International Calls",
                        subtitle = "Treat unsaved foreign numbers as suspected spam",
                        checked = blockUnknownIntl,
                        onCheckedChange = {
                            blockUnknownIntl = it
                            prefs.blockUnknownInternational = it
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "CUSTOM BLOCKLIST / VIP / KEYWORDS",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textPrimary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            SpamRuleEntity.TYPE_BLOCK_NUMBER to "Block #",
                            SpamRuleEntity.TYPE_ALLOW_NUMBER to "VIP #",
                            SpamRuleEntity.TYPE_BLOCK_KEYWORD to "Keyword"
                        ).forEach { (type, label) ->
                            val selected = selectedRuleType == type
                            BrutalCompactButton(
                                text = label,
                                onClick = { selectedRuleType = type },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newRuleInput,
                            onValueChange = { newRuleInput = it },
                            label = {
                                Text(
                                    when (selectedRuleType) {
                                        SpamRuleEntity.TYPE_ALLOW_NUMBER -> "Trusted VIP Phone"
                                        SpamRuleEntity.TYPE_BLOCK_KEYWORD -> "Spam SMS Keyword"
                                        else -> "Phone / Prefix to Block"
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BrutalCompactButton(
                            text = "Add",
                            onClick = {
                                val cleaned = newRuleInput.trim()
                                if (cleaned.isNotEmpty()) {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        CallAssistantApp.instance.database.spamRuleDao().insert(
                                            SpamRuleEntity(value = cleaned, ruleType = selectedRuleType)
                                        )
                                    }
                                    newRuleInput = ""
                                    Toast.makeText(context, "Rule added", Toast.LENGTH_SHORT).show()
                                }
                            },
                            containerColor = BrutalLime
                        )
                    }
                }
            }
        }

        if (rules.isNotEmpty()) {
            items(rules, key = { it.id }) { rule ->
                BrutalCard(backgroundColor = palette.surface, shadowOffset = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(rule.value, color = palette.textPrimary, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text(
                                text = when (rule.ruleType) {
                                    SpamRuleEntity.TYPE_ALLOW_NUMBER -> "VIP WHITELIST"
                                    SpamRuleEntity.TYPE_BLOCK_KEYWORD -> "BLOCKED KEYWORD"
                                    else -> "BLOCKED NUMBER"
                                },
                                color = palette.textSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                        IconButton(onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                CallAssistantApp.instance.database.spamRuleDao().delete(rule)
                            }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove rule", tint = palette.textPrimary)
                        }
                    }
                }
            }
        }

        // 3. Money Received Options
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Money Received Alerts", BrutalLime, Icons.Default.AccountBalanceWallet)
                    Spacer(modifier = Modifier.height(8.dp))

                    BrutalOptionRow(
                        title = "Instant Money Credit Alerts",
                        subtitle = "Notify immediately when UPI/Bank credit SMS arrives",
                        checked = moneyAlertsEnabled,
                        onCheckedChange = {
                            moneyAlertsEnabled = it
                            prefs.moneyAlertsEnabled = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Voice Announcement (TTS)",
                        subtitle = "Speak out received amount aloud automatically",
                        checked = moneyVoiceReadout,
                        onCheckedChange = {
                            moneyVoiceReadout = it
                            prefs.moneyVoiceReadoutEnabled = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Privacy Mode (Hide Amount)",
                        subtitle = "Hide exact ₹ amount in notification title on lock screen",
                        checked = moneyPrivacyMode,
                        onCheckedChange = {
                            moneyPrivacyMode = it
                            prefs.moneyPrivacyMode = it
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "MINIMUM ALERT THRESHOLD",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "ALL", 100 to "₹100+", 500 to "₹500+", 1000 to "₹1K+").forEach { (amt, label) ->
                            val selected = moneyMinAmount == amt
                            BrutalCompactButton(
                                text = label,
                                onClick = {
                                    moneyMinAmount = amt
                                    prefs.moneyMinAlertAmount = amt
                                },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // 3b. Background Guardian & Screen-Off Jarvis
        item {
            var alwaysListen by remember { mutableStateOf(prefs.jarvisAlwaysListening) }
            var proactiveVoice by remember { mutableStateOf(prefs.jarvisProactiveVoiceAlerts) }
            var voiceNormalOnly by remember { mutableStateOf(prefs.voiceNormalModeOnly) }
            var logAnswered by remember { mutableStateOf(prefs.logAnsweredCalls) }
            val pm = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
            var batteryUnrestricted by remember {
                mutableStateOf(pm.isIgnoringBatteryOptimizations(context.packageName))
            }

            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Background & Screen-Off Jarvis", BrutalCyan, Icons.Default.AutoAwesome)
                    Spacer(modifier = Modifier.height(8.dp))

                    BrutalOptionRow(
                        title = "Voice Assistant in Normal Mode Only",
                        subtitle = "Auto-mute Jarvis & regular voice alerts in Vibrate/Silent (VIP option can bypass)",
                        checked = voiceNormalOnly,
                        onCheckedChange = {
                            voiceNormalOnly = it
                            prefs.voiceNormalModeOnly = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Count Answered Incoming Calls",
                        subtitle = "Log answered & outgoing calls in addition to missed calls",
                        checked = logAnswered,
                        onCheckedChange = {
                            logAnswered = it
                            prefs.logAnsweredCalls = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Proactive Spoken Alerts (Screen Off)",
                        subtitle = "Speak non-VIP missed call alerts in Normal mode only",
                        checked = proactiveVoice,
                        onCheckedChange = {
                            proactiveVoice = it
                            prefs.jarvisProactiveVoiceAlerts = it
                        }
                    )
                    BrutalOptionRow(
                        title = "Always-On 'Hey Jarvis' Voice Listener",
                        subtitle = "Listen in background (may pause on some Android 15 lockscreens)",
                        checked = alwaysListen,
                        onCheckedChange = {
                            alwaysListen = it
                            prefs.jarvisAlwaysListening = it
                            AssistantGuardianService.start(context)
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalCompactButton(
                            text = if (batteryUnrestricted) "Battery: Unrestricted" else "Allow Background Run",
                            onClick = {
                                batteryUnrestricted = pm.isIgnoringBatteryOptimizations(context.packageName)
                                if (!batteryUnrestricted) {
                                    try {
                                        val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(i)
                                    } catch (_: Exception) {
                                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                    }
                                } else {
                                    Toast.makeText(context, "Unrestricted battery already active", Toast.LENGTH_SHORT).show()
                                }
                            },
                            containerColor = if (batteryUnrestricted) BrutalLime else BrutalYellow
                        )
                        BrutalCompactButton(
                            text = "Restart Monitor",
                            onClick = {
                                AssistantGuardianService.start(context)
                                Toast.makeText(context, "24/7 Call Monitor refreshed", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = BrutalCyan
                        )
                    }
                }
            }
        }

        // 3c. Voice Sound Controller & Modulation Studio
        item {
            var voiceVol by remember { mutableIntStateOf(prefs.voiceVolumePercent) }
            var voicePitch by remember { mutableFloatStateOf(prefs.voicePitch) }
            var voiceRate by remember { mutableFloatStateOf(prefs.voiceSpeechRate) }
            var voiceProfile by remember { mutableStateOf(prefs.voiceProfile) }
            var voiceEngineName by remember { mutableStateOf(prefs.voiceEngineName) }
            val probeHelper = remember { JarvisVoiceHelper(context) }
            DisposableEffect(Unit) {
                onDispose { probeHelper.shutdown() }
            }
            var installedVoices by remember { mutableStateOf(emptyList<Pair<String, String>>()) }

            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Voice Sound & Modulation", BrutalYellow, Icons.AutoMirrored.Filled.VolumeUp)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Voice Volume %
                    Text(
                        text = "VOICE SOUND VOLUME: $voiceVol%",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Slider(
                        value = voiceVol.toFloat(),
                        onValueChange = {
                            voiceVol = it.roundToInt()
                            prefs.voiceVolumePercent = voiceVol
                        },
                        valueRange = 10f..100f
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(25, 50, 75, 90, 100).forEach { pct ->
                            BrutalCompactButton(
                                text = "$pct%",
                                onClick = {
                                    voiceVol = pct
                                    prefs.voiceVolumePercent = pct
                                },
                                containerColor = if (voiceVol == pct) BrutalLime else palette.surfaceAlt,
                                contentColor = if (voiceVol == pct) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "VOICE MODULATION PRESETS",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceModulationHelper.PRESETS.forEach { preset ->
                            val selected = kotlin.math.abs(voicePitch - preset.pitch) < 0.05f &&
                                kotlin.math.abs(voiceRate - preset.rate) < 0.05f
                            BrutalCompactButton(
                                text = preset.label,
                                onClick = {
                                    voicePitch = preset.pitch
                                    voiceRate = preset.rate
                                    prefs.voicePitch = preset.pitch
                                    prefs.voiceSpeechRate = preset.rate
                                },
                                containerColor = if (selected) BrutalCyan else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "PITCH MODULATION: ${String.format("%.2fx", voicePitch)}",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Slider(
                        value = voicePitch,
                        onValueChange = {
                            voicePitch = (it * 20f).roundToInt() / 20f
                            prefs.voicePitch = voicePitch
                        },
                        valueRange = 0.55f..1.60f
                    )

                    Text(
                        text = "SPEECH SPEED: ${String.format("%.2fx", voiceRate)}",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Slider(
                        value = voiceRate,
                        onValueChange = {
                            voiceRate = (it * 20f).roundToInt() / 20f
                            prefs.voiceSpeechRate = voiceRate
                        },
                        valueRange = 0.60f..1.55f
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "VOICE ACCENT & CHARACTER",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceModulationHelper.ACCENT_PROFILES.forEach { (id, label) ->
                            val selected = voiceProfile == id && voiceEngineName.isBlank()
                            BrutalCompactButton(
                                text = label,
                                onClick = {
                                    voiceProfile = id
                                    voiceEngineName = ""
                                    prefs.voiceProfile = id
                                    prefs.voiceEngineName = ""
                                },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                        BrutalCompactButton(
                            text = if (installedVoices.isEmpty()) "Load Phone Voices" else "Refresh (${installedVoices.size})",
                            onClick = {
                                installedVoices = probeHelper.getAvailableVoices()
                                if (installedVoices.isEmpty()) {
                                    Toast.makeText(context, "TTS warming up, tap again", Toast.LENGTH_SHORT).show()
                                }
                            },
                            containerColor = BrutalOrange
                        )
                    }

                    if (installedVoices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            installedVoices.forEach { (rawName, label) ->
                                val selected = voiceEngineName == rawName
                                BrutalCompactButton(
                                    text = label,
                                    onClick = {
                                        voiceEngineName = rawName
                                        prefs.voiceEngineName = rawName
                                    },
                                    containerColor = if (selected) BrutalLime else palette.surfaceAlt,
                                    contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    BrutalButton(
                        text = "Test Voice, Phone Number & Money",
                        onClick = {
                            val numSample = com.mathesh.callassistant.detector.SpokenTextFormatter
                                .formatPhoneNumberForSpeech("2245678910")
                            val moneySample = com.mathesh.callassistant.detector.SpokenTextFormatter
                                .formatMoneyForSpeech(1500.50, "INR")
                            val sample = "Voice check active. Call from $numSample. Received $moneySample."
                            val decision = MoneyVoiceAnnouncer.announceWithPolicy(
                                context = context,
                                message = sample,
                                isVip = true,
                                vipMemberEnabled = true
                            )
                            Toast.makeText(context, decision.reason, Toast.LENGTH_SHORT).show()
                        },
                        containerColor = BrutalLime,
                        icon = Icons.Default.RecordVoiceOver
                    )
                }
            }
        }

        // 4. App Info & Maintenance
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = "App Logo",
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "RINGMIND",
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = palette.textPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                "v4.3 PRIORITY & SOUND SCHEDULER",
                                color = palette.textSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "APP LIFECYCLE CONTROLS (${if (isAssistantRunning) "RUNNING" else "STOPPED"})",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BrutalButton(
                                text = "Start",
                                onClick = onStartApp,
                                containerColor = BrutalLime,
                                icon = Icons.Default.PlayArrow,
                                height = 38.dp
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            BrutalButton(
                                text = "Stop",
                                onClick = onStopApp,
                                containerColor = BrutalRed,
                                icon = Icons.Default.Stop,
                                height = 38.dp
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            BrutalButton(
                                text = "Reset",
                                onClick = onRequestReset,
                                containerColor = BrutalYellow,
                                icon = Icons.Default.Refresh,
                                height = 38.dp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BrutalButton(
                        text = "Clear All Logs & Money History",
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                val db = CallAssistantApp.instance.database
                                db.callLogDao().clearAll()
                                db.moneyTransactionDao().clearAll()
                            }
                            Toast.makeText(context, "Cleared all logs & transactions", Toast.LENGTH_SHORT).show()
                        },
                        containerColor = BrutalRed,
                        icon = Icons.Default.DeleteSweep
                    )
                }
            }
        }
    }
}

@Composable
private fun BrutalOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalBrutalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = palette.textSecondary, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) BrutalLime else palette.surfaceAlt)
                .border(2.dp, palette.border, RoundedCornerShape(4.dp))
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                color = if (checked) Color(0xFF111111) else palette.textPrimary,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
    }
}
