package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SpamScreen(spamLogs: List<CallLogEntity>, context: Context) {
    val coroutineScope = rememberCoroutineScope()

    if (spamLogs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("Spam Shield Clear", fontWeight = FontWeight.Bold, color = TextWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Detected telemarketer calls, phishing links, and scam SMS messages will be quarantined here automatically.",
                    color = TextMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${spamLogs.size} Spam Items Quarantined",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CoralRed
                )
                TextButton(
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            CallAssistantApp.instance.database.callLogDao().clearSpamLogs()
                        }
                        Toast.makeText(context, "Spam log cleared", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear All", fontSize = 12.sp, color = TextMuted)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(spamLogs, key = { it.id }) { log ->
                    SpamItemCard(
                        log = log,
                        onMarkSafe = {
                            coroutineScope.launch(Dispatchers.IO) {
                                val db = CallAssistantApp.instance.database
                                db.callLogDao().update(
                                    log.copy(
                                        isSpam = false,
                                        spamScore = 0,
                                        status = if (log.callerReplyMessage != null) "REPLIED" else "PENDING"
                                    )
                                )
                                db.spamRuleDao().deleteByValueAndType(
                                    log.phoneNumber,
                                    SpamRuleEntity.TYPE_BLOCK_NUMBER
                                )
                                db.spamRuleDao().insert(
                                    SpamRuleEntity(
                                        value = log.phoneNumber,
                                        ruleType = SpamRuleEntity.TYPE_ALLOW_NUMBER,
                                        note = "Marked safe by user"
                                    )
                                )
                            }
                            Toast.makeText(context, "Moved ${log.phoneNumber} to Inbox & Whitelisted", Toast.LENGTH_SHORT).show()
                        },
                        onBlock = {
                            coroutineScope.launch(Dispatchers.IO) {
                                CallAssistantApp.instance.database.spamRuleDao().insert(
                                    SpamRuleEntity(
                                        value = log.phoneNumber,
                                        ruleType = SpamRuleEntity.TYPE_BLOCK_NUMBER,
                                        note = log.spamCategory ?: "Blocked spam"
                                    )
                                )
                            }
                            Toast.makeText(context, "${log.phoneNumber} added to permanent blocklist", Toast.LENGTH_SHORT).show()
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
private fun SpamItemCard(
    log: CallLogEntity,
    onMarkSafe: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val formattedTime = remember(log.timestamp) { dateFormat.format(Date(log.timestamp)) }
    val isSms = log.callType == "SMS_SPAM"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CoralRed.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isSms) Icons.Default.SmsFailed else Icons.Default.PhoneDisabled,
                            contentDescription = null,
                            tint = CoralRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = log.contactName ?: log.phoneNumber,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                            fontSize = 15.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = CoralRed.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${log.spamCategory ?: "SPAM"} • ${log.spamScore}%",
                                    color = CoralRed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSms) "SMS" else "Call",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = formattedTime, color = TextMuted, fontSize = 11.sp)
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (!log.spamReason.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Reason: ${log.spamReason}",
                    color = AccentAmber,
                    fontSize = 12.sp
                )
            }

            if (!log.callerReplyMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CardBackgroundElevated)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "\"${log.callerReplyMessage}\"",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                OutlinedButton(
                    onClick = onMarkSafe,
                    modifier = Modifier.height(34.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Not Spam", fontSize = 11.sp, color = EmeraldGreen)
                }
                Button(
                    onClick = onBlock,
                    modifier = Modifier.height(34.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRed),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Block Always", fontSize = 11.sp)
                }
            }
        }
    }
}
