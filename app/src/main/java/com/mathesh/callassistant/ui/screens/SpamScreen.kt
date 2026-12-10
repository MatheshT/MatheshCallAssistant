package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.mathesh.callassistant.ui.components.BrutalBadge
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SpamScreen(spamLogs: List<CallLogEntity>, context: Context) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()

    val spamCallsCount = remember(spamLogs) { spamLogs.count { it.callType != "SMS_SPAM" } }
    val spamSmsCount = remember(spamLogs) { spamLogs.count { it.callType == "SMS_SPAM" } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Spam Threat Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrutalBadge(
                text = "CALLS BLOCKED: $spamCallsCount",
                backgroundColor = BrutalRed
            )
            BrutalBadge(
                text = "SMS BLOCKED: $spamSmsCount",
                backgroundColor = BrutalOrange
            )
            Spacer(modifier = Modifier.weight(1f))
            if (spamLogs.isNotEmpty()) {
                BrutalCompactButton(
                    text = "Clear",
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            CallAssistantApp.instance.database.callLogDao().clearSpamLogs()
                        }
                        Toast.makeText(context, "Spam log cleared", Toast.LENGTH_SHORT).show()
                    },
                    containerColor = BrutalYellow
                )
            }
        }

        if (spamLogs.isEmpty()) {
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
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = BrutalGreen,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "SHIELD CLEAR — 0 THREATS",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Telemarketers, phishing links, KYC scams, and blocked callers are trapped here.",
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
                            Toast.makeText(context, "${log.phoneNumber} permanently blocked", Toast.LENGTH_SHORT).show()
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
    val palette = LocalBrutalPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val formattedTime = remember(log.timestamp) { dateFormat.format(Date(log.timestamp)) }
    val isSms = log.callType == "SMS_SPAM"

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
                            .background(BrutalRed)
                            .border(2.dp, palette.border, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isSms) Icons.Default.SmsFailed else Icons.Default.PhoneDisabled,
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
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BrutalBadge(
                                text = "${log.spamCategory ?: "SPAM"} ${log.spamScore}%",
                                backgroundColor = BrutalRed
                            )
                            BrutalBadge(
                                text = if (isSms) "SMS" else "CALL",
                                backgroundColor = BrutalYellow
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = formattedTime, color = palette.textSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }

            if (!log.spamReason.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "TRIGGER: ${log.spamReason}",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }

            if (!log.callerReplyMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.surfaceAlt)
                        .border(1.5.dp, palette.border, RoundedCornerShape(4.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "\"${log.callerReplyMessage}\"",
                        color = palette.textPrimary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                BrutalCompactButton(
                    text = "Not Spam",
                    onClick = onMarkSafe,
                    containerColor = BrutalLime,
                    icon = Icons.Default.CheckCircle
                )
                BrutalCompactButton(
                    text = "Block Always",
                    onClick = onBlock,
                    containerColor = BrutalRed,
                    icon = Icons.Default.Block
                )
            }
        }
    }
}
