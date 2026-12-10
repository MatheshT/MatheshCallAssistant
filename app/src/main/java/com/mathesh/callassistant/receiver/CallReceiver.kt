package com.mathesh.callassistant.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import android.util.Log
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.detector.ReplyTemplateEngine
import com.mathesh.callassistant.detector.ScheduleHelper
import com.mathesh.callassistant.detector.SpamCallDetector
import com.mathesh.callassistant.util.ContactHelper
import com.mathesh.callassistant.util.NotificationHelper
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        @Suppress("DEPRECATION")
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

        if (!incomingNumber.isNullOrEmpty()) {
            lastIncomingNumber = incomingNumber
        }

        when (stateStr) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                isIncoming = true
                isAnswered = false
                Log.d(TAG, "Incoming call ringing from: $lastIncomingNumber")
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                if (isIncoming) {
                    isAnswered = true
                    Log.d(TAG, "Call was answered by user")
                }
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                val number = lastIncomingNumber
                if (isIncoming && !isAnswered && !number.isNullOrEmpty()) {
                    Log.d(TAG, "Missed or Declined call detected from: $number")
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            handleMissedCall(context.applicationContext, number)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
                isIncoming = false
                isAnswered = false
                lastIncomingNumber = null
            }
        }
    }

    private suspend fun handleMissedCall(context: Context, phoneNumber: String) {
        val prefs = PreferenceHelper(context)
        if (!prefs.isAssistantEnabled) {
            Log.d(TAG, "Assistant is disabled. Skipping.")
            return
        }

        val now = System.currentTimeMillis()
        val contactName = ContactHelper.getContactName(context, phoneNumber)
        val db = CallAssistantApp.instance.database
        val ruleDao = db.spamRuleDao()
        val callDao = db.callLogDao()

        val blockedNumbers = ruleDao.getValuesByType(SpamRuleEntity.TYPE_BLOCK_NUMBER).toSet()
        val allowedNumbers = ruleDao.getValuesByType(SpamRuleEntity.TYPE_ALLOW_NUMBER).toSet()

        // 1. Check Spam Call Detection
        val spamResult = if (prefs.spamDetectionEnabled) {
            SpamCallDetector.analyze(
                phoneNumber = phoneNumber,
                contactName = contactName,
                blockedNumbers = blockedNumbers,
                allowedNumbers = allowedNumbers,
                blockUnknownInternational = prefs.blockUnknownInternational
            )
        } else null

        if (spamResult != null && spamResult.isSpam) {
            callDao.insert(
                CallLogEntity(
                    phoneNumber = phoneNumber,
                    contactName = contactName,
                    timestamp = now,
                    callType = "SPAM_CALL",
                    autoReplySent = false,
                    status = "SPAM",
                    isSpam = true,
                    spamScore = spamResult.confidence,
                    spamCategory = spamResult.category,
                    spamReason = spamResult.summaryReason
                )
            )
            NotificationHelper.showSpamCallNotification(
                context = context,
                phoneNumber = phoneNumber,
                category = spamResult.category,
                reason = spamResult.summaryReason,
                confidence = spamResult.confidence
            )
            if (prefs.skipAutoReplyForSpam) {
                Log.d(TAG, "Spam call detected from $phoneNumber; skipping auto-SMS.")
                return
            }
        }

        // 2. Repeat Caller Urgent Breakthrough check (2+ calls in 5 mins)
        val recentCalls = callDao.countRecentCallsFromNumber(phoneNumber, now - 5L * 60L * 1000L)
        val repeatCount = recentCalls + 1
        val isUrgentRepeat = prefs.urgentRepeatDetection && repeatCount >= 2
        val displayName = contactName ?: phoneNumber

        if (isUrgentRepeat) {
            NotificationHelper.showUrgentRepeatCallNotification(
                context = context,
                callerName = displayName,
                phoneNumber = phoneNumber,
                attemptCount = repeatCount
            )
        }

        // 3. Check Auto-Reply schedule & rules
        val withinSchedule = ScheduleHelper.isWithinSchedule(
            enabled = prefs.scheduleEnabled,
            startHour = prefs.scheduleStartHour,
            endHour = prefs.scheduleEndHour
        )
        if (!prefs.autoReplyEnabled || !withinSchedule) {
            callDao.insert(
                CallLogEntity(
                    phoneNumber = phoneNumber,
                    contactName = contactName,
                    timestamp = now,
                    callType = "MISSED",
                    autoReplySent = false,
                    status = "PENDING",
                    intentTag = if (isUrgentRepeat) "URGENT" else null,
                    isUrgent = isUrgentRepeat,
                    repeatCount = repeatCount
                )
            )
            return
        }

        if (prefs.autoReplyContactsOnly && contactName.isNullOrBlank()) {
            Log.d(TAG, "Contacts-only mode enabled and $phoneNumber is unsaved. Skipping SMS.")
            callDao.insert(
                CallLogEntity(
                    phoneNumber = phoneNumber,
                    contactName = null,
                    timestamp = now,
                    callType = "MISSED",
                    autoReplySent = false,
                    status = "PENDING",
                    intentTag = if (isUrgentRepeat) "URGENT" else null,
                    isUrgent = isUrgentRepeat,
                    repeatCount = repeatCount
                )
            )
            return
        }

        // 4. Anti-spam cooldown check
        val lastSent = prefs.getLastSmsSentTime(phoneNumber)
        val cooldownMillis = prefs.cooldownMinutes * 60 * 1000L
        if (now - lastSent < cooldownMillis) {
            callDao.insert(
                CallLogEntity(
                    phoneNumber = phoneNumber,
                    contactName = contactName,
                    timestamp = now,
                    callType = "MISSED",
                    autoReplySent = false,
                    status = "PENDING",
                    intentTag = if (isUrgentRepeat) "URGENT" else null,
                    isUrgent = isUrgentRepeat,
                    repeatCount = repeatCount
                )
            )
            Log.d(TAG, "Cooldown active for $phoneNumber. Skipping SMS.")
            return
        }

        val renderedMessage = ReplyTemplateEngine.render(
            template = prefs.replyMessage,
            callerName = contactName,
            ownerName = prefs.ownerName
        )

        // 5. Send SMS via SmsManager
        try {
            @Suppress("DEPRECATION")
            val smsManager = context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
            val parts = smsManager.divideMessage(renderedMessage)
            smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)

            prefs.setLastSmsSentTime(phoneNumber, now)

            callDao.insert(
                CallLogEntity(
                    phoneNumber = phoneNumber,
                    contactName = contactName,
                    timestamp = now,
                    callType = "MISSED",
                    autoReplySent = true,
                    autoReplyContent = renderedMessage,
                    status = "SMS_SENT",
                    intentTag = if (isUrgentRepeat) "URGENT" else null,
                    isUrgent = isUrgentRepeat,
                    repeatCount = repeatCount
                )
            )

            NotificationHelper.showAutoSmsSentNotification(context, displayName, phoneNumber, prefs.ownerName)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send auto-reply SMS", e)
        }
    }

    companion object {
        private const val TAG = "CallReceiver"
        private var isIncoming = false
        private var isAnswered = false
        private var lastIncomingNumber: String? = null
    }
}
