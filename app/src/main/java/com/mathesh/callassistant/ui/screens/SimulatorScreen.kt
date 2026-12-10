package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.detector.ReplyTemplateEngine
import com.mathesh.callassistant.detector.SpamCallDetector
import com.mathesh.callassistant.detector.SpamSmsDetector
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.MoneyVoiceAnnouncer
import com.mathesh.callassistant.util.NotificationHelper
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SimulatorScreen(context: Context) {
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { PreferenceHelper(context) }

    var simPhone by remember { mutableStateOf("+91 98765 43210") }
    var simName by remember { mutableStateOf("Karthik (Friend)") }
    var simReply by remember { mutableStateOf("Hey Mathesh, I called about the project files. Please check your email.") }

    var simSpamNumber by remember { mutableStateOf("1409876543") }
    var simSpamSmsSender by remember { mutableStateOf("AX-PROMO-P") }
    var simSpamSmsBody by remember {
        mutableStateOf("URGENT: Your bank KYC expired! Click http://bit.ly/verify-kyc now or win Rs. 50000 prize!")
    }

    var simMoneySender by remember { mutableStateOf("AD-HDFCBK") }
    var simMoneyBody by remember {
        mutableStateOf("Rs.1,500.00 credited to your A/c XX1234 via UPI/GPay from ARUN KUMAR. UTR: 634512987654.")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section 1: Missed Call & Caller Reply
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.PhoneCallback, contentDescription = null, tint = BrandCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("1. Call Receptionist Test", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
                    }
                    Text(
                        "Simulate a missed call and caller reply SMS without needing a second phone.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = simPhone,
                        onValueChange = { simPhone = it },
                        label = { Text("Caller Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = simName,
                        onValueChange = { simName = it },
                        label = { Text("Caller Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val rendered = ReplyTemplateEngine.render(
                                template = prefs.replyMessage,
                                callerName = simName,
                                ownerName = prefs.ownerName
                            )
                            coroutineScope.launch(Dispatchers.IO) {
                                CallAssistantApp.instance.database.callLogDao().insert(
                                    CallLogEntity(
                                        phoneNumber = simPhone,
                                        contactName = simName,
                                        timestamp = System.currentTimeMillis(),
                                        callType = "MISSED",
                                        autoReplySent = true,
                                        autoReplyContent = rendered,
                                        status = "SMS_SENT"
                                    )
                                )
                            }
                            NotificationHelper.showAutoSmsSentNotification(context, simName, simPhone, prefs.ownerName)
                            Toast.makeText(context, "Simulated Missed Call! Auto-SMS logged.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.PhoneMissed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate Missed Call")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = simReply,
                        onValueChange = { simReply = it },
                        label = { Text("Caller Reply SMS") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                val dao = CallAssistantApp.instance.database.callLogDao()
                                val latest = dao.getLatestLogForNumber(simPhone)
                                val now = System.currentTimeMillis()
                                if (latest != null) {
                                    dao.update(
                                        latest.copy(
                                            callerReplyMessage = simReply,
                                            replyTimestamp = now,
                                            status = "REPLIED"
                                        )
                                    )
                                } else {
                                    dao.insert(
                                        CallLogEntity(
                                            phoneNumber = simPhone,
                                            contactName = simName,
                                            timestamp = now,
                                            callType = "SMS",
                                            callerReplyMessage = simReply,
                                            replyTimestamp = now,
                                            status = "REPLIED"
                                        )
                                    )
                                }
                            }
                            NotificationHelper.showCallerReplyNotification(
                                context,
                                simName,
                                simPhone,
                                simReply,
                                prefs.ownerName
                            )
                            Toast.makeText(context, "Caller reply simulated!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate Caller Reply SMS")
                    }
                }
            }
        }

        // Section 2: Money Received Alert Test
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = AccentAmber)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("2. Money Received Alert Test", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
                    }
                    Text(
                        "Test instant UPI/Bank credit parsing & notification alerts.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = {
                                simMoneySender = "AD-HDFCBK"
                                simMoneyBody = "Rs.1,500.00 credited to your A/c XX1234 via UPI/GPay from ARUN KUMAR. UTR: 634512987654."
                            },
                            label = { Text("GPay ₹1,500", fontSize = 11.sp) }
                        )
                        AssistChip(
                            onClick = {
                                simMoneySender = "VM-PHONEPE"
                                simMoneyBody = "You have received Rs 450 from Priya S via PhonePe. Txn ID: T2612101430"
                            },
                            label = { Text("PhonePe ₹450", fontSize = 11.sp) }
                        )
                        AssistChip(
                            onClick = {
                                simMoneySender = "JD-SBIINB"
                                simMoneyBody = "₹ 12,000.00 deposited in your SBI A/c via NEFT from ACME CORP."
                            },
                            label = { Text("NEFT ₹12K", fontSize = 11.sp) }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = simMoneySender,
                        onValueChange = { simMoneySender = it },
                        label = { Text("Bank / UPI Sender ID") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = simMoneyBody,
                        onValueChange = { simMoneyBody = it },
                        label = { Text("Credit SMS Content") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val result = MoneyReceivedParser.parse(simMoneySender, simMoneyBody)
                            if (result.isMoneyReceived) {
                                coroutineScope.launch(Dispatchers.IO) {
                                    CallAssistantApp.instance.database.moneyTransactionDao().insert(
                                        MoneyTransactionEntity(
                                            amount = result.amount,
                                            formattedAmount = result.formattedAmount,
                                            currency = result.currency,
                                            senderSource = result.senderSource,
                                            paymentMethod = result.paymentMethod,
                                            referenceId = result.referenceId,
                                            smsSender = simMoneySender,
                                            rawMessage = simMoneyBody
                                        )
                                    )
                                }
                                NotificationHelper.showMoneyReceivedNotification(
                                    context = context,
                                    formattedAmount = result.formattedAmount,
                                    senderSource = result.senderSource,
                                    paymentMethod = result.paymentMethod,
                                    referenceId = result.referenceId,
                                    privacyMode = prefs.moneyPrivacyMode
                                )
                                if (prefs.moneyVoiceReadoutEnabled) {
                                    MoneyVoiceAnnouncer.speak(
                                        context,
                                        prefs.ownerName,
                                        result.formattedAmount,
                                        result.senderSource
                                    )
                                }
                                Toast.makeText(context, "Detected ${result.formattedAmount} credit!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Not detected as a money credit SMS", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentAmber),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate Money Received SMS", color = DarkNavy, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section 3: Spam Call & Spam SMS Test
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = CoralRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("3. Spam Shield Test", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
                    }
                    Text(
                        "Test telemarketer call detection and phishing/scam SMS filtering.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = simSpamNumber,
                        onValueChange = { simSpamNumber = it },
                        label = { Text("Spam Caller Number (e.g. 140xxx)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            val result = SpamCallDetector.analyze(phoneNumber = simSpamNumber)
                            if (result.isSpam) {
                                coroutineScope.launch(Dispatchers.IO) {
                                    CallAssistantApp.instance.database.callLogDao().insert(
                                        CallLogEntity(
                                            phoneNumber = simSpamNumber,
                                            contactName = null,
                                            callType = "SPAM_CALL",
                                            status = "SPAM",
                                            isSpam = true,
                                            spamScore = result.confidence,
                                            spamCategory = result.category,
                                            spamReason = result.summaryReason
                                        )
                                    )
                                }
                                NotificationHelper.showSpamCallNotification(
                                    context,
                                    simSpamNumber,
                                    result.category,
                                    result.summaryReason,
                                    result.confidence
                                )
                                Toast.makeText(context, "Spam Call Caught (${result.confidence}%)", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Number looks clean (score ${result.confidence}%)", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PhoneDisabled, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate Spam Call")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = simSpamSmsSender,
                        onValueChange = { simSpamSmsSender = it },
                        label = { Text("Spam SMS Sender") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = simSpamSmsBody,
                        onValueChange = { simSpamSmsBody = it },
                        label = { Text("Spam SMS Body") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            val result = SpamSmsDetector.analyze(simSpamSmsSender, simSpamSmsBody)
                            if (result.isSpam) {
                                coroutineScope.launch(Dispatchers.IO) {
                                    CallAssistantApp.instance.database.callLogDao().insert(
                                        CallLogEntity(
                                            phoneNumber = simSpamSmsSender,
                                            contactName = null,
                                            callType = "SMS_SPAM",
                                            callerReplyMessage = simSpamSmsBody,
                                            replyTimestamp = System.currentTimeMillis(),
                                            status = "SPAM",
                                            isSpam = true,
                                            spamScore = result.confidence,
                                            spamCategory = result.category,
                                            spamReason = result.summaryReason
                                        )
                                    )
                                }
                                NotificationHelper.showSpamSmsNotification(
                                    context,
                                    simSpamSmsSender,
                                    result.category,
                                    result.summaryReason,
                                    simSpamSmsBody
                                )
                                Toast.makeText(context, "Spam SMS Blocked (${result.confidence}%)", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "SMS passed as safe (${result.confidence}%)", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.SmsFailed, contentDescription = null, tint = CoralRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate Spam SMS", color = CoralRed)
                    }
                }
            }
        }
    }
}
