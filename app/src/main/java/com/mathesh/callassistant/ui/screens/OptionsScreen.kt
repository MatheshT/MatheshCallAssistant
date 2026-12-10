package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.R
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.detector.ReplyTemplateEngine
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun OptionsScreen(
    context: Context,
    prefs: PreferenceHelper,
    isCallScreeningRoleHeld: Boolean,
    onRequestCallScreeningRole: () -> Unit,
    onOwnerNameChanged: (String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val rules by CallAssistantApp.instance.database.spamRuleDao().getAllRules()
        .collectAsState(initial = emptyList())

    var ownerName by remember { mutableStateOf(prefs.ownerName) }
    var autoReplyEnabled by remember { mutableStateOf(prefs.autoReplyEnabled) }
    var contactsOnly by remember { mutableStateOf(prefs.autoReplyContactsOnly) }
    var messageText by remember { mutableStateOf(prefs.replyMessage) }
    var cooldown by remember { mutableFloatStateOf(prefs.cooldownMinutes.toFloat()) }

    var spamDetectionEnabled by remember { mutableStateOf(prefs.spamDetectionEnabled) }
    var skipAutoReplyForSpam by remember { mutableStateOf(prefs.skipAutoReplyForSpam) }
    var autoRejectSpamCalls by remember { mutableStateOf(prefs.autoRejectSpamCalls) }
    var blockUnknownIntl by remember { mutableStateOf(prefs.blockUnknownInternational) }

    var moneyAlertsEnabled by remember { mutableStateOf(prefs.moneyAlertsEnabled) }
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
        // Section 1: Receptionist & Auto-Reply Options
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SectionHeader(Icons.Default.RecordVoiceOver, "AI Call Receptionist Options", BrandCyan)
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
                    OptionSwitchRow(
                        title = "Auto-Reply SMS on Missed Calls",
                        subtitle = "Text callers automatically when you can't answer",
                        checked = autoReplyEnabled,
                        onCheckedChange = {
                            autoReplyEnabled = it
                            prefs.autoReplyEnabled = it
                        }
                    )
                    OptionSwitchRow(
                        title = "Contacts-Only Auto-Reply",
                        subtitle = "Only reply to numbers saved in your Contacts",
                        checked = contactsOnly,
                        onCheckedChange = {
                            contactsOnly = it
                            prefs.autoReplyContactsOnly = it
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Quick Reply Presets", fontSize = 12.sp, color = TextMuted, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReplyTemplateEngine.PRESETS.forEach { preset ->
                            FilterChip(
                                selected = messageText == preset.template,
                                onClick = {
                                    messageText = preset.template
                                    prefs.replyMessage = preset.template
                                },
                                label = { Text(preset.label, fontSize = 11.sp) }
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
                            .height(115.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            messageText = PreferenceHelper.DEFAULT_MESSAGE
                            prefs.replyMessage = messageText
                            Toast.makeText(context, "Reset to default message", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Reset", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                prefs.replyMessage = messageText
                                Toast.makeText(context, "Saved reply template", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                        ) {
                            Text("Save Message", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Anti-Spam Cooldown: ${cooldown.toInt()} min",
                        color = BrandCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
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

        // Section 2: Spam Shield Options
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SectionHeader(Icons.Default.Shield, "Spam Call & SMS Shield", CoralRed)
                    Spacer(modifier = Modifier.height(8.dp))

                    OptionSwitchRow(
                        title = "Detect Spam Calls & Messages",
                        subtitle = "Identify telemarketers, scams, and phishing links",
                        checked = spamDetectionEnabled,
                        onCheckedChange = {
                            spamDetectionEnabled = it
                            prefs.spamDetectionEnabled = it
                        }
                    )
                    OptionSwitchRow(
                        title = "Skip Auto-Reply for Spam",
                        subtitle = "Never waste SMS on detected spam callers",
                        checked = skipAutoReplyForSpam,
                        onCheckedChange = {
                            skipAutoReplyForSpam = it
                            prefs.skipAutoReplyForSpam = it
                        }
                    )
                    OptionSwitchRow(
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
                    OptionSwitchRow(
                        title = "Flag Unknown International Calls",
                        subtitle = "Treat unsaved foreign numbers as suspected spam",
                        checked = blockUnknownIntl,
                        onCheckedChange = {
                            blockUnknownIntl = it
                            prefs.blockUnknownInternational = it
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = CardBackgroundElevated)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Custom Blocklist, Whitelist & Keywords", fontWeight = FontWeight.SemiBold, color = TextWhite, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedRuleType == SpamRuleEntity.TYPE_BLOCK_NUMBER,
                            onClick = { selectedRuleType = SpamRuleEntity.TYPE_BLOCK_NUMBER },
                            label = { Text("Block #", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedRuleType == SpamRuleEntity.TYPE_ALLOW_NUMBER,
                            onClick = { selectedRuleType = SpamRuleEntity.TYPE_ALLOW_NUMBER },
                            label = { Text("VIP #", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedRuleType == SpamRuleEntity.TYPE_BLOCK_KEYWORD,
                            onClick = { selectedRuleType = SpamRuleEntity.TYPE_BLOCK_KEYWORD },
                            label = { Text("Keyword", fontSize = 11.sp) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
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
                        Button(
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
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }

        if (rules.isNotEmpty()) {
            items(rules, key = { it.id }) { rule ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(rule.value, color = TextWhite, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(
                                text = when (rule.ruleType) {
                                    SpamRuleEntity.TYPE_ALLOW_NUMBER -> "VIP Whitelist"
                                    SpamRuleEntity.TYPE_BLOCK_KEYWORD -> "Blocked SMS Keyword"
                                    else -> "Blocked Number"
                                },
                                color = when (rule.ruleType) {
                                    SpamRuleEntity.TYPE_ALLOW_NUMBER -> EmeraldGreen
                                    else -> CoralRed
                                },
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                CallAssistantApp.instance.database.spamRuleDao().delete(rule)
                            }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove rule", tint = TextMuted)
                        }
                    }
                }
            }
        }

        // Section 3: Money Received Notification Options
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SectionHeader(Icons.Default.AccountBalanceWallet, "Money Received Alert Options", AccentAmber)
                    Spacer(modifier = Modifier.height(8.dp))

                    OptionSwitchRow(
                        title = "Instant Money Credit Alerts",
                        subtitle = "Send high-priority notification when UPI/Bank credit SMS arrives",
                        checked = moneyAlertsEnabled,
                        onCheckedChange = {
                            moneyAlertsEnabled = it
                            prefs.moneyAlertsEnabled = it
                        }
                    )
                    OptionSwitchRow(
                        title = "Voice Announcement (TTS)",
                        subtitle = "Speak out received amount aloud automatically",
                        checked = moneyVoiceReadout,
                        onCheckedChange = {
                            moneyVoiceReadout = it
                            prefs.moneyVoiceReadoutEnabled = it
                        }
                    )
                    OptionSwitchRow(
                        title = "Privacy Mode (Hide Amount)",
                        subtitle = "Hide exact ₹ amount in notification title on lock screen",
                        checked = moneyPrivacyMode,
                        onCheckedChange = {
                            moneyPrivacyMode = it
                            prefs.moneyPrivacyMode = it
                        }
                    )
                }
            }
        }

        // Section 4: App Info & Maintenance
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = "App Logo",
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Mathesh Call Assistant", fontWeight = FontWeight.Bold, color = TextWhite, fontSize = 15.sp)
                            Text("v2.0 • AI Receptionist, Spam Shield & Money Alerts", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                val db = CallAssistantApp.instance.database
                                db.callLogDao().clearAll()
                                db.moneyTransactionDao().clearAll()
                            }
                            Toast.makeText(context, "Cleared all logs & transactions", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = CoralRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear All Logs & Money History", color = CoralRed, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
    }
}

@Composable
private fun OptionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldGreen
            )
        )
    }
}
