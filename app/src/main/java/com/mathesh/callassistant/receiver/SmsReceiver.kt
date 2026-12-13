package com.mathesh.callassistant.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.detector.*
import com.mathesh.callassistant.service.LoudAlertService
import com.mathesh.callassistant.util.ContactHelper
import com.mathesh.callassistant.util.MoneyVoiceAnnouncer
import com.mathesh.callassistant.util.NotificationHelper
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val rawSender = messages[0].displayOriginatingAddress ?: return
        val senderNumber = rawSender.trim().take(32)
        val fullMessage = messages.joinToString("") { it.displayMessageBody ?: "" }.take(1500)

        if (senderNumber.isBlank() || fullMessage.isBlank()) return

        Log.d(TAG, "Incoming SMS received for inspection")

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleIncomingSms(context.applicationContext, senderNumber, fullMessage)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleIncomingSms(context: Context, senderNumber: String, fullMessage: String) {
        val prefs = PreferenceHelper(context)
        if (!prefs.isAssistantEnabled) return
        val db = CallAssistantApp.instance.database
        val now = System.currentTimeMillis()
        val contactName = ContactHelper.getContactName(context, senderNumber)
        val priorities = db.topPriorityDao().getAllPrioritiesSync()
        val priorityMatch = PriorityMatcher.findMatch(senderNumber, contactName, priorities)
        val displayName = contactName ?: priorityMatch?.displayName ?: senderNumber

        val loudScheduleOk = prefs.loudAlertEnabled && ScheduleHelper.isWithinSchedule(
            prefs.loudScheduleEnabled,
            prefs.loudScheduleStartHour,
            prefs.loudScheduleEndHour
        )

        // 1. Check Money Received Alert first
        if (prefs.moneyAlertsEnabled) {
            val moneyResult = MoneyReceivedParser.parse(senderNumber, fullMessage)
            if (moneyResult.isMoneyReceived && moneyResult.amount >= prefs.moneyMinAlertAmount) {
                val txn = MoneyTransactionEntity(
                    amount = moneyResult.amount,
                    formattedAmount = moneyResult.formattedAmount,
                    currency = moneyResult.currency,
                    senderSource = moneyResult.senderSource,
                    paymentMethod = moneyResult.paymentMethod,
                    referenceId = moneyResult.referenceId,
                    smsSender = senderNumber,
                    rawMessage = fullMessage,
                    timestamp = now
                )
                db.moneyTransactionDao().insert(txn)
                NotificationHelper.showMoneyReceivedNotification(
                    context = context,
                    formattedAmount = moneyResult.formattedAmount,
                    senderSource = moneyResult.senderSource,
                    paymentMethod = moneyResult.paymentMethod,
                    referenceId = moneyResult.referenceId,
                    privacyMode = prefs.moneyPrivacyMode
                )

                val moneyPriorityMatch = PriorityMatcher.findMoneyMatch(txn, priorities)
                val isVipMoney = moneyPriorityMatch != null && moneyPriorityMatch.loudAlertEnabled
                val shouldSpeakMoney = prefs.moneyVoiceReadoutEnabled ||
                    (isVipMoney && loudScheduleOk && prefs.loudOnPriorityMoney)
                var vipVoiceSuppressedAlarm = false
                if (shouldSpeakMoney) {
                    val decision = MoneyVoiceAnnouncer.speak(
                        context = context,
                        ownerName = prefs.ownerName,
                        formattedAmount = moneyResult.formattedAmount,
                        senderSource = moneyResult.senderSource,
                        isVip = isVipMoney,
                        vipMemberEnabled = moneyPriorityMatch?.loudAlertEnabled ?: false,
                        amount = moneyResult.amount,
                        currency = moneyResult.currency
                    )
                    vipVoiceSuppressedAlarm = isVipMoney && decision.shouldSpeak && decision.suppressAlarmRingtone
                }

                val shouldRingForMoney = loudScheduleOk && !vipVoiceSuppressedAlarm && (
                    prefs.loudOnAllMoney ||
                        (prefs.loudOnPriorityMoney && isVipMoney)
                    )
                if (shouldRingForMoney) {
                    LoudAlertService.trigger(
                        context = context,
                        title = "MONEY RECEIVED: ${moneyResult.formattedAmount}",
                        subtitle = "From ${moneyResult.senderSource} (${moneyResult.paymentMethod})"
                    )
                }
                return
            }
        }

        // 2. Check Spam SMS Detection (Top Priority bypasses spam block)
        if (priorityMatch == null && prefs.spamDetectionEnabled) {
            val ruleDao = db.spamRuleDao()
            val blockedSenders = ruleDao.getValuesByType(SpamRuleEntity.TYPE_BLOCK_NUMBER).toSet()
            val blockedKeywords = ruleDao.getValuesByType(SpamRuleEntity.TYPE_BLOCK_KEYWORD).toSet()

            val spamResult = SpamSmsDetector.analyze(
                sender = senderNumber,
                body = fullMessage,
                contactName = contactName,
                blockedSenders = blockedSenders,
                blockedKeywords = blockedKeywords
            )

            if (spamResult.isSpam) {
                db.callLogDao().insert(
                    CallLogEntity(
                        phoneNumber = senderNumber,
                        contactName = contactName,
                        timestamp = now,
                        callType = "SMS_SPAM",
                        callerReplyMessage = fullMessage,
                        replyTimestamp = now,
                        status = "SPAM",
                        isSpam = true,
                        spamScore = spamResult.confidence,
                        spamCategory = spamResult.category,
                        spamReason = spamResult.summaryReason
                    )
                )
                NotificationHelper.showSpamSmsNotification(
                    context = context,
                    sender = displayName,
                    category = spamResult.category,
                    reason = spamResult.summaryReason,
                    preview = fullMessage
                )
                return
            }
        }

        // 3. Normal / Top Priority Caller Reply SMS + Intent Classification
        val intentResult = CallerIntentClassifier.classify(fullMessage)
        val isTopPriority = priorityMatch != null
        val isUrgent = intentResult.isUrgent || isTopPriority
        val tag = if (isTopPriority) "VIP" else intentResult.tag

        val dao = db.callLogDao()
        val existing = dao.getLatestLogForNumber(senderNumber)

        if (existing != null) {
            dao.update(
                existing.copy(
                    callerReplyMessage = fullMessage,
                    replyTimestamp = now,
                    status = "REPLIED",
                    intentTag = tag,
                    isUrgent = existing.isUrgent || isUrgent
                )
            )
        } else {
            dao.insert(
                CallLogEntity(
                    phoneNumber = senderNumber,
                    contactName = contactName ?: priorityMatch?.displayName,
                    timestamp = now,
                    callType = "SMS",
                    callerReplyMessage = fullMessage,
                    replyTimestamp = now,
                    status = "REPLIED",
                    intentTag = tag,
                    isUrgent = isUrgent
                )
            )
        }

        if (isTopPriority && priorityMatch!!.loudAlertEnabled && loudScheduleOk && prefs.loudOnPrioritySms) {
            val spokenSender = if (contactName.isNullOrBlank() && priorityMatch.displayName.all { it.isDigit() || it == '+' }) {
                SpokenTextFormatter.formatPhoneNumberForSpeech(senderNumber)
            } else {
                displayName
            }
            val smsVoiceDecision = MoneyVoiceAnnouncer.announceWithPolicy(
                context = context,
                message = "Priority message from $spokenSender.",
                isVip = true,
                vipMemberEnabled = priorityMatch.loudAlertEnabled
            )
            if (!smsVoiceDecision.suppressAlarmRingtone) {
                LoudAlertService.trigger(
                    context = context,
                    title = "VIP MESSAGE: $displayName",
                    subtitle = fullMessage.take(80)
                )
            }
        }

        NotificationHelper.showCallerReplyNotification(
            context = context,
            callerName = displayName,
            phoneNumber = senderNumber,
            message = fullMessage,
            ownerName = prefs.ownerName,
            intentTag = tag,
            isUrgent = isUrgent
        )
    }

    companion object {
        private const val TAG = "SmsReceiver"
    }
}
