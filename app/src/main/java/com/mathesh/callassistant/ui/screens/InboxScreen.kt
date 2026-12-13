package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.detector.InboxFilter
import com.mathesh.callassistant.detector.InboxFilterHelper
import com.mathesh.callassistant.detector.PhoneNumberUtils
import com.mathesh.callassistant.ui.components.BrutalBadge
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun InboxScreen(callLogs: List<CallLogEntity>, context: Context) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(InboxFilter.ALL) }

    val filtered = remember(callLogs, searchQuery, selectedFilter) {
        InboxFilterHelper.filter(callLogs, selectedFilter, searchQuery)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search + Separate Call & Message Filter Strip
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, number or message...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InboxFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    val count = remember(callLogs, filter) { InboxFilterHelper.countFor(callLogs, filter) }
                    val chipColor = when {
                        !selected -> palette.surface
                        filter == InboxFilter.CALLS_RECEIVED -> BrutalCyan
                        filter == InboxFilter.CALLS_SENT -> BrutalViolet
                        filter == InboxFilter.MESSAGES_RECEIVED -> BrutalLime
                        filter == InboxFilter.MESSAGES_SENT -> BrutalOrange
                        filter == InboxFilter.URGENT -> BrutalRed
                        else -> BrutalYellow
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(chipColor)
                            .border(2.dp, palette.border, RoundedCornerShape(4.dp))
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${filter.label} ($count)",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            color = if (selected) Color(0xFF111111) else palette.textPrimary
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                BrutalCard(backgroundColor = palette.surface) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            when (selectedFilter) {
                                InboxFilter.MESSAGES_RECEIVED -> Icons.Default.Sms
                                InboxFilter.MESSAGES_SENT -> Icons.AutoMirrored.Filled.Send
                                InboxFilter.CALLS_SENT -> Icons.AutoMirrored.Filled.CallMade
                                else -> Icons.Default.Call
                            },
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            if (callLogs.isEmpty()) "INBOX EMPTY" else "NO ${selectedFilter.label} ITEMS",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            when (selectedFilter) {
                                InboxFilter.CALLS_RECEIVED -> "Incoming, answered, and missed calls will appear here."
                                InboxFilter.CALLS_SENT -> "Outgoing dialed calls will appear here."
                                InboxFilter.MESSAGES_RECEIVED -> "SMS messages & replies received from callers will appear here."
                                InboxFilter.MESSAGES_SENT -> "Auto-reply SMS and outgoing Jarvis messages will appear here."
                                else -> "Missed calls, auto-SMS dispatches, and caller replies will show up here."
                            },
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { log ->
                    CallLogCard(
                        log = log,
                        context = context,
                        onMarkSpam = {
                            coroutineScope.launch(Dispatchers.IO) {
                                val db = CallAssistantApp.instance.database
                                db.callLogDao().update(
                                    log.copy(
                                        isSpam = true,
                                        spamScore = 100,
                                        spamCategory = "User Reported",
                                        spamReason = "Flagged from Inbox",
                                        status = "SPAM"
                                    )
                                )
                                db.spamRuleDao().insert(
                                    SpamRuleEntity(
                                        value = log.phoneNumber,
                                        ruleType = SpamRuleEntity.TYPE_BLOCK_NUMBER,
                                        note = "Reported from Inbox"
                                    )
                                )
                            }
                            Toast.makeText(context, "${log.phoneNumber} blocked & moved to Spam", Toast.LENGTH_SHORT).show()
                        },
                        onDelete = {
                            coroutineScope.launch(Dispatchers.IO) {
                                CallAssistantApp.instance.database.callLogDao().delete(log)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CallLogCard(
    log: CallLogEntity,
    context: Context,
    onMarkSpam: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalBrutalPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val formattedTime = remember(log.timestamp) { dateFormat.format(Date(log.timestamp)) }

    BrutalCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = palette.surface
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (log.isUrgent) BrutalYellow else BrutalCyan)
                            .border(2.dp, palette.border, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            when (log.callType) {
                                "SMS" -> Icons.Default.Sms
                                "SMS_OUTGOING" -> Icons.AutoMirrored.Filled.Send
                                "OUTGOING" -> Icons.AutoMirrored.Filled.CallMade
                                "INCOMING" -> Icons.AutoMirrored.Filled.CallReceived
                                else -> Icons.AutoMirrored.Filled.PhoneMissed
                            },
                            contentDescription = null,
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = log.contactName ?: log.phoneNumber,
                            fontWeight = FontWeight.Black,
                            color = palette.textPrimary,
                            fontSize = 15.sp
                        )
                        if (log.contactName != null) {
                            Text(text = log.phoneNumber, color = palette.textSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val dirBadge = when {
                            log.callType == "SMS_OUTGOING" -> "MSG SENT" to BrutalOrange
                            log.callType == "SMS" -> "MSG RECEIVED" to BrutalLime
                            log.callType == "OUTGOING" -> "CALL SENT" to BrutalViolet
                            log.callType == "INCOMING" -> "CALL RECEIVED" to BrutalCyan
                            log.callType == "REJECTED" -> "CALL DECLINED" to BrutalRed
                            else -> "MISSED CALL" to BrutalYellow
                        }
                        BrutalBadge(text = dirBadge.first, backgroundColor = dirBadge.second)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formattedTime,
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }

            // Intent & Repeat Tags
            if (log.isUrgent || !log.intentTag.isNullOrBlank() || log.repeatCount >= 2) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (log.isUrgent) {
                        BrutalBadge(text = "PRIORITY", backgroundColor = BrutalRed)
                    }
                    if (!log.intentTag.isNullOrBlank()) {
                        BrutalBadge(
                            text = log.intentTag,
                            backgroundColor = when (log.intentTag) {
                                "URGENT" -> BrutalYellow
                                "DELIVERY" -> BrutalOrange
                                "WORK" -> BrutalViolet
                                else -> BrutalCyan
                            }
                        )
                    }
                    if (log.repeatCount >= 2) {
                        BrutalBadge(text = "${log.repeatCount}x CALLS", backgroundColor = BrutalYellow)
                    }
                }
            }

            if (log.autoReplySent) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.surfaceAlt)
                        .border(1.5.dp, palette.border, RoundedCornerShape(4.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "AUTO-SMS: ${log.autoReplyContent?.take(85)}",
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            if (!log.callerReplyMessage.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(BrutalLime)
                        .border(2.dp, palette.border, RoundedCornerShape(4.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            "CALLER MESSAGE:",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF111111),
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "\"${log.callerReplyMessage}\"",
                            color = Color(0xFF111111),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                BrutalCompactButton(
                    text = "Spam",
                    onClick = onMarkSpam,
                    containerColor = BrutalRed,
                    icon = Icons.Default.Report
                )
                BrutalCompactButton(
                    text = "SMS",
                    onClick = {
                        val safeNum = PhoneNumberUtils.sanitizeDialable(log.phoneNumber)
                        if (safeNum != null) {
                            val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.fromParts("smsto", safeNum, null)
                            }
                            context.startActivity(smsIntent)
                        } else {
                            Toast.makeText(context, "Cannot SMS this sender ID", Toast.LENGTH_SHORT).show()
                        }
                    },
                    containerColor = BrutalCyan,
                    icon = Icons.Default.Sms
                )
                BrutalCompactButton(
                    text = "Call Back",
                    onClick = {
                        val safeNum = PhoneNumberUtils.sanitizeDialable(log.phoneNumber)
                        if (safeNum != null) {
                            val callIntent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.fromParts("tel", safeNum, null)
                            }
                            context.startActivity(callIntent)
                        } else {
                            Toast.makeText(context, "Cannot dial invalid or USSD number", Toast.LENGTH_SHORT).show()
                        }
                    },
                    containerColor = BrutalLime,
                    icon = Icons.Default.Call
                )
            }
        }
    }
}
