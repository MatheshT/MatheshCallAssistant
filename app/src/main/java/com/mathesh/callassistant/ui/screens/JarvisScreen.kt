package com.mathesh.callassistant.ui.screens

import android.app.Activity
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.jarvis.JarvisAction
import com.mathesh.callassistant.jarvis.JarvisEngine
import com.mathesh.callassistant.jarvis.JarvisResponse
import com.mathesh.callassistant.service.LoudAlertService
import com.mathesh.callassistant.ui.components.BrutalBadge
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.components.BrutalSectionHeader
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.JarvisVoiceHelper
import com.mathesh.callassistant.util.PhoneController
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

data class JarvisChatItem(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val badge: String,
    val speechText: String? = null
)

@Composable
fun JarvisScreen(
    context: Context,
    prefs: PreferenceHelper,
    ownerName: String,
    callLogs: List<CallLogEntity>,
    spamLogs: List<CallLogEntity>,
    transactions: List<MoneyTransactionEntity>,
    onAssistantEnabledChanged: (Boolean) -> Unit,
    onBrutalDarkModeChanged: (Boolean) -> Unit
) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val voiceHelper = remember { JarvisVoiceHelper(context) }

    DisposableEffect(Unit) {
        onDispose { voiceHelper.shutdown() }
    }

    var inputText by remember { mutableStateOf("") }
    var voiceEnabled by remember { mutableStateOf(true) }
    var currentRingerMode by remember { mutableStateOf(PhoneController.getCurrentRingerMode(context)) }
    var voiceAllowedDecision by remember { mutableStateOf(voiceHelper.evaluateVoiceAllowed()) }

    fun refreshVoiceModeState() {
        currentRingerMode = PhoneController.getCurrentRingerMode(context)
        voiceAllowedDecision = voiceHelper.evaluateVoiceAllowed()
        if (!voiceAllowedDecision.shouldSpeak) {
            voiceHelper.stop()
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshVoiceModeState()
            }
        }
        val filter = IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        }
        try {
            context.registerReceiver(receiver, filter)
        } catch (_: Exception) {}
        refreshVoiceModeState()
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
        }
    }
    val messages = remember {
        mutableStateListOf(
            JarvisChatItem(
                id = 1L,
                isUser = false,
                text = JarvisEngine.buildDailyBriefing(ownerName, callLogs, spamLogs, transactions).reply,
                badge = "ONLINE",
                speechText = JarvisEngine.buildDailyBriefing(ownerName, callLogs, spamLogs, transactions).speechText
            )
        )
    }

    fun executeAction(response: JarvisResponse): String? {
        return when (val act = response.action) {
            is JarvisAction.SetAssistantEnabled -> {
                prefs.isAssistantEnabled = act.enabled
                onAssistantEnabledChanged(act.enabled)
                null
            }
            is JarvisAction.SetReplyPreset -> {
                prefs.replyMessage = act.template
                null
            }
            is JarvisAction.SetDarkTheme -> {
                prefs.brutalDarkMode = act.dark
                onBrutalDarkModeChanged(act.dark)
                null
            }
            is JarvisAction.BlockNumber -> {
                coroutineScope.launch(Dispatchers.IO) {
                    CallAssistantApp.instance.database.spamRuleDao().insert(
                        SpamRuleEntity(
                            value = act.value,
                            ruleType = SpamRuleEntity.TYPE_BLOCK_NUMBER,
                            note = "Blocked via Jarvis"
                        )
                    )
                }
                null
            }
            is JarvisAction.WhitelistNumber -> {
                coroutineScope.launch(Dispatchers.IO) {
                    CallAssistantApp.instance.database.spamRuleDao().insert(
                        SpamRuleEntity(
                            value = act.value,
                            ruleType = SpamRuleEntity.TYPE_ALLOW_NUMBER,
                            note = "Whitelisted via Jarvis"
                        )
                    )
                }
                null
            }
            is JarvisAction.ClearSpamLogs -> {
                coroutineScope.launch(Dispatchers.IO) {
                    CallAssistantApp.instance.database.callLogDao().clearSpamLogs()
                }
                null
            }
            is JarvisAction.SpeakText -> {
                if (voiceEnabled) {
                    voiceHelper.speak(act.text)
                }
                null
            }
            // Full Phone Control Execution
            JarvisAction.CheckBattery -> PhoneController.getBatteryStatus(context)
            is JarvisAction.MakeCall -> PhoneController.makePhoneCall(context, act.target)
            is JarvisAction.SendSms -> PhoneController.sendSmsToContact(context, act.target, act.message)
            is JarvisAction.ToggleFlashlight -> PhoneController.setFlashlight(context, act.enable)
            is JarvisAction.SetBrightness -> PhoneController.setScreenBrightness(context, act.percent)
            is JarvisAction.AdjustVolume -> PhoneController.adjustVolume(context, act.mode)
            is JarvisAction.SetAlarm -> PhoneController.setAlarm(context, act.hour, act.minute)
            is JarvisAction.SetTimer -> PhoneController.setTimer(context, act.seconds)
            is JarvisAction.OpenApp -> PhoneController.openAppOrPanel(context, act.appQuery)
            is JarvisAction.TestLoudAlert -> {
                LoudAlertService.trigger(context, act.title, "Silent/Vibrate bypass test")
                "Playing loud priority ring now."
            }
            JarvisAction.StopLoudAlert -> {
                LoudAlertService.stop(context)
                "Stopped loud priority ring."
            }
            is JarvisAction.SetRingerMode -> PhoneController.setRingerMode(context, act.mode, prefs.loudAlertVolumePercent)
            JarvisAction.None -> null
        }
    }

    fun submitQuery(raw: String) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return
        messages.add(
            JarvisChatItem(
                id = System.nanoTime(),
                isUser = true,
                text = cleaned,
                badge = ownerName.uppercase()
            )
        )
        val res = JarvisEngine.processCommand(
            input = cleaned,
            ownerName = ownerName,
            callLogs = callLogs,
            spamLogs = spamLogs,
            transactions = transactions
        )
        val actionOutput = executeAction(res)
        refreshVoiceModeState()
        val finalReply = actionOutput ?: res.reply
        val finalSpeech = actionOutput ?: res.speechText

        messages.add(
            JarvisChatItem(
                id = System.nanoTime() + 1L,
                isUser = false,
                text = finalReply,
                badge = res.badge,
                speechText = finalSpeech
            )
        )
        if (voiceEnabled && voiceAllowedDecision.shouldSpeak && res.action !is JarvisAction.SpeakText) {
            voiceHelper.speak(finalSpeech)
        }
        inputText = ""
        coroutineScope.launch {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                submitQuery(spoken)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        BrutalCard(backgroundColor = BrutalYellow, shadowOffset = 3.dp) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalSectionHeader("Jarvis Full Control", BrutalLime, Icons.Default.AutoAwesome)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val isVoiceActive = voiceEnabled && voiceAllowedDecision.shouldSpeak
                        val voiceLabel = when {
                            !voiceAllowedDecision.shouldSpeak -> "MUTED ($currentRingerMode)"
                            voiceEnabled -> "Voice ON"
                            else -> "Muted"
                        }
                        BrutalCompactButton(
                            text = voiceLabel,
                            onClick = {
                                refreshVoiceModeState()
                                if (!voiceAllowedDecision.shouldSpeak) {
                                    Toast.makeText(
                                        context,
                                        voiceAllowedDecision.reason,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    voiceEnabled = !voiceEnabled
                                    if (!voiceEnabled) voiceHelper.stop()
                                }
                            },
                            containerColor = if (isVoiceActive) BrutalLime else BrutalRed,
                            icon = Icons.AutoMirrored.Filled.VolumeUp
                        )
                        BrutalCompactButton(
                            text = "Brief Me",
                            onClick = { submitQuery("Read daily briefing") },
                            containerColor = BrutalCyan,
                            icon = Icons.Default.RecordVoiceOver
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Normal mode",
                        "Vibrate mode",
                        "What time is it?",
                        "Battery status",
                        "Flashlight ON",
                        "Flashlight OFF",
                        "Open Camera",
                        "WiFi panel",
                        "Money today"
                    ).forEach { prompt ->
                        BrutalCompactButton(
                            text = prompt,
                            onClick = { submitQuery(prompt) },
                            containerColor = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val bg = if (msg.isUser) BrutalCyan else palette.surface
                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = bg,
                    shadowOffset = 3.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrutalBadge(
                                text = msg.badge,
                                backgroundColor = if (msg.isUser) BrutalYellow else BrutalLime
                            )
                            if (!msg.isUser && !msg.speechText.isNullOrBlank()) {
                                BrutalCompactButton(
                                    text = "Speak",
                                    onClick = {
                                        refreshVoiceModeState()
                                        val decision = voiceHelper.speak(msg.speechText)
                                        if (!decision.shouldSpeak) {
                                            Toast.makeText(context, decision.reason, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    containerColor = if (voiceAllowedDecision.shouldSpeak) BrutalYellow else palette.surfaceAlt,
                                    icon = Icons.AutoMirrored.Filled.VolumeUp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = msg.text,
                            color = if (msg.isUser) Color(0xFF111111) else palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (msg.isUser) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Try: Call Karthik, Time, Flashlight ON...", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BrutalOrange)
                    .border(2.dp, palette.border, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.IconButton(onClick = {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a command for Jarvis...")
                        }
                        speechLauncher.launch(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Voice input unavailable on this device", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak to Jarvis", tint = Color(0xFF111111))
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BrutalLime)
                    .border(2.dp, palette.border, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.IconButton(onClick = { submitQuery(inputText) }) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color(0xFF111111))
                }
            }
        }
    }
}
