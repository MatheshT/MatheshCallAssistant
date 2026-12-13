package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.detector.*
import com.mathesh.callassistant.service.LoudAlertService
import com.mathesh.callassistant.ui.components.BrutalButton
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.components.BrutalSectionHeader
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.MoneyVoiceAnnouncer
import com.mathesh.callassistant.util.NotificationHelper
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SimulatorScreen(context: Context) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { PreferenceHelper(context) }

    var simPhone by remember { mutableStateOf("+91 98765 43210") }
    var simName by remember { mutableStateOf("Karthik (Friend)") }
    var simReply by remember { mutableStateOf("Urgent: I'm waiting outside your gate with the delivery parcel!") }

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
        // 1. Call Receptionist + Intent Test
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("1. Call Receptionist Test", BrutalCyan, Icons.AutoMirrored.Filled.PhoneCallback)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Simulate missed calls, repeat urgent calls, and smart reply intent classification.",
                        color = palette.textSecondary,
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

                    BrutalButton(
                        text = "Simulate Missed Call",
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
                        containerColor = BrutalBlue,
                        icon = Icons.AutoMirrored.Filled.PhoneMissed
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    BrutalButton(
                        text = "Simulate 2x Urgent Repeat Call",
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                CallAssistantApp.instance.database.callLogDao().insert(
                                    CallLogEntity(
                                        phoneNumber = simPhone,
                                        contactName = simName,
                                        timestamp = System.currentTimeMillis(),
                                        callType = "MISSED",
                                        autoReplySent = false,
                                        status = "PENDING",
                                        intentTag = "URGENT",
                                        isUrgent = true,
                                        repeatCount = 2
                                    )
                                )
                            }
                            NotificationHelper.showUrgentRepeatCallNotification(context, simName, simPhone, 2)
                            Toast.makeText(context, "Simulated Urgent Repeat Call!", Toast.LENGTH_SHORT).show()
                        },
                        containerColor = BrutalYellow,
                        icon = Icons.Default.PriorityHigh
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    BrutalButton(
                        text = "Simulate VIP Loud Alert (${prefs.loudAlertDurationSeconds}s)",
                        onClick = {
                            LoudAlertService.trigger(
                                context = context,
                                title = "VIP CALL: $simName",
                                subtitle = "Silent/Vibrate bypass test from $simPhone"
                            )
                            Toast.makeText(context, "Playing Loud VIP Alert (${prefs.loudAlertDurationSeconds}s)", Toast.LENGTH_SHORT).show()
                        },
                        containerColor = BrutalRed,
                        icon = Icons.Default.NotificationsActive
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = simReply,
                        onValueChange = { simReply = it },
                        label = { Text("Caller Reply SMS") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    BrutalButton(
                        text = "Simulate Caller Reply SMS",
                        onClick = {
                            val intentResult = CallerIntentClassifier.classify(simReply)
                            coroutineScope.launch(Dispatchers.IO) {
                                val dao = CallAssistantApp.instance.database.callLogDao()
                                val latest = dao.getLatestLogForNumber(simPhone)
                                val now = System.currentTimeMillis()
                                if (latest != null) {
                                    dao.update(
                                        latest.copy(
                                            callerReplyMessage = simReply,
                                            replyTimestamp = now,
                                            status = "REPLIED",
                                            intentTag = intentResult.tag,
                                            isUrgent = latest.isUrgent || intentResult.isUrgent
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
                                            status = "REPLIED",
                                            intentTag = intentResult.tag,
                                            isUrgent = intentResult.isUrgent
                                        )
                                    )
                                }
                            }
                            NotificationHelper.showCallerReplyNotification(
                                context = context,
                                callerName = simName,
                                phoneNumber = simPhone,
                                message = simReply,
                                ownerName = prefs.ownerName,
                                intentTag = intentResult.tag,
                                isUrgent = intentResult.isUrgent
                            )
                            Toast.makeText(context, "Reply classified as ${intentResult.tag}!", Toast.LENGTH_SHORT).show()
                        },
                        containerColor = BrutalLime,
                        icon = Icons.AutoMirrored.Filled.Chat
                    )
                }
            }
        }

        // 2. Money Received Alert Test
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("2. Money Alert Test", BrutalLime, Icons.Default.AccountBalanceWallet)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BrutalCompactButton(
                            text = "GPay ₹1.5K",
                            onClick = {
                                simMoneySender = "AD-HDFCBK"
                                simMoneyBody = "Rs.1,500.00 credited to your A/c XX1234 via UPI/GPay from ARUN KUMAR. UTR: 634512987654."
                            },
                            containerColor = BrutalYellow
                        )
                        BrutalCompactButton(
                            text = "PhonePe ₹450",
                            onClick = {
                                simMoneySender = "VM-PHONEPE"
                                simMoneyBody = "You have received Rs 450 from Priya S via PhonePe. Txn ID: T2612101430"
                            },
                            containerColor = BrutalCyan
                        )
                        BrutalCompactButton(
                            text = "NEFT ₹12K",
                            onClick = {
                                simMoneySender = "JD-SBIINB"
                                simMoneyBody = "₹ 12,000.00 deposited in your SBI A/c via NEFT from ACME CORP."
                            },
                            containerColor = BrutalLime
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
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

                    BrutalButton(
                        text = "Simulate Money Received",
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
                                    val decision = MoneyVoiceAnnouncer.speak(
                                        context = context,
                                        ownerName = prefs.ownerName,
                                        formattedAmount = result.formattedAmount,
                                        senderSource = result.senderSource,
                                        isVip = false,
                                        amount = result.amount,
                                        currency = result.currency
                                    )
                                    if (!decision.shouldSpeak) {
                                        Toast.makeText(context, decision.reason, Toast.LENGTH_SHORT).show()
                                    }
                                }
                                Toast.makeText(context, "Detected ${result.formattedAmount} credit!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Not detected as a money credit SMS", Toast.LENGTH_SHORT).show()
                            }
                        },
                        containerColor = BrutalOrange,
                        icon = Icons.Default.NotificationsActive
                    )
                }
            }
        }

        // 3. Spam Shield Test
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("3. Spam Shield Test", BrutalRed, Icons.Default.Shield)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = simSpamNumber,
                        onValueChange = { simSpamNumber = it },
                        label = { Text("Spam Caller Number (e.g. 140xxx)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    BrutalButton(
                        text = "Simulate Spam Call",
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
                        containerColor = BrutalRed,
                        icon = Icons.Default.PhoneDisabled
                    )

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

                    BrutalButton(
                        text = "Simulate Spam SMS",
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
                        containerColor = BrutalYellow,
                        contentColor = Color(0xFF111111),
                        icon = Icons.Default.SmsFailed
                    )
                }
            }
        }
    }
}
