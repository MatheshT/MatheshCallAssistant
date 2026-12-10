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
import com.mathesh.callassistant.detector.CallerIntentClassifier
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.detector.SpamSmsDetector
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

        val senderNumber = messages[0].displayOriginatingAddress ?: return
        val fullMessage = messages.joinToString("") { it.displayMessageBody ?: "" }

        if (fullMessage.isBlank()) return

        Log.d(TAG, "Incoming SMS from $senderNumber: $fullMessage")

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
        val db = CallAssistantApp.instance.database
        val now = System.currentTimeMillis()
        val contactName = ContactHelper.getContactName(context, senderNumber)
        val displayName = contactName ?: senderNumber

        // 1. Check Money Received Alert first
        if (prefs.moneyAlertsEnabled) {
            val moneyResult = MoneyReceivedParser.parse(senderNumber, fullMessage)
            if (moneyResult.isMoneyReceived && moneyResult.amount >= prefs.moneyMinAlertAmount) {
                db.moneyTransactionDao().insert(
                    MoneyTransactionEntity(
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
                )
                NotificationHelper.showMoneyReceivedNotification(
                    context = context,
                    formattedAmount = moneyResult.formattedAmount,
                    senderSource = moneyResult.senderSource,
                    paymentMethod = moneyResult.paymentMethod,
                    referenceId = moneyResult.referenceId,
                    privacyMode = prefs.moneyPrivacyMode
                )
                if (prefs.moneyVoiceReadoutEnabled) {
                    MoneyVoiceAnnouncer.speak(
                        context = context,
                        ownerName = prefs.ownerName,
                        formattedAmount = moneyResult.formattedAmount,
                        senderSource = moneyResult.senderSource
                    )
                }
                return
            }
        }

        // 2. Check Spam SMS Detection
        if (prefs.spamDetectionEnabled) {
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

        // 3. Normal Caller Reply SMS + Smart Intent Classification
        val intentResult = CallerIntentClassifier.classify(fullMessage)
        val dao = db.callLogDao()
        val existing = dao.getLatestLogForNumber(senderNumber)

        if (existing != null) {
            dao.update(
                existing.copy(
                    callerReplyMessage = fullMessage,
                    replyTimestamp = now,
                    status = "REPLIED",
                    intentTag = intentResult.tag,
                    isUrgent = existing.isUrgent || intentResult.isUrgent
                )
            )
        } else {
            dao.insert(
                CallLogEntity(
                    phoneNumber = senderNumber,
                    contactName = contactName,
                    timestamp = now,
                    callType = "SMS",
                    callerReplyMessage = fullMessage,
                    replyTimestamp = now,
                    status = "REPLIED",
                    intentTag = intentResult.tag,
                    isUrgent = intentResult.isUrgent
                )
            )
        }

        NotificationHelper.showCallerReplyNotification(
            context = context,
            callerName = displayName,
            phoneNumber = senderNumber,
            message = fullMessage,
            ownerName = prefs.ownerName,
            intentTag = intentResult.tag,
            isUrgent = intentResult.isUrgent
        )
    }

    companion object {
        private const val TAG = "SmsReceiver"
    }
}
