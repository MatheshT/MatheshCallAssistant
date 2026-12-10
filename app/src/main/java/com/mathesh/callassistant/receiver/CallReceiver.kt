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
import com.mathesh.callassistant.detector.PriorityMatcher
import com.mathesh.callassistant.detector.ReplyTemplateEngine
import com.mathesh.callassistant.detector.ScheduleHelper
import com.mathesh.callassistant.detector.SpamCallDetector
import com.mathesh.callassistant.service.LoudAlertService
import com.mathesh.callassistant.util.ContactHelper
import com.mathesh.callassistant.util.NotificationHelper
import com.mathesh.callassistant.util.PhoneController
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
                val num = lastIncomingNumber
                if (!num.isNullOrEmpty() && !triggeredLoudForCurrentRing) {
                    triggeredLoudForCurrentRing = true
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            checkPriorityRingingAlert(context.applicationContext, num)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
                Log.d(TAG, "Incoming call ringing from: $lastIncomingNumber")
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                if (isIncoming) {
                    isAnswered = true
                    LoudAlertService.stop(context.applicationContext)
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
                triggeredLoudForCurrentRing = false
                lastIncomingNumber = null
            }
        }
    }

    private suspend fun checkPriorityRingingAlert(context: Context, phoneNumber: String) {
        val prefs = PreferenceHelper(context)
        if (!prefs.isAssistantEnabled || !prefs.loudAlertEnabled || !prefs.loudOnPriorityCall) return
        if (!ScheduleHelper.isWithinSchedule(prefs.loudScheduleEnabled, prefs.loudScheduleStartHour, prefs.loudScheduleEndHour)) {
            return
        }

        val contactName = ContactHelper.getContactName(context, phoneNumber)
        val priorities = CallAssistantApp.instance.database.topPriorityDao().getAllPrioritiesSync()
        val match = PriorityMatcher.findMatch(phoneNumber, contactName, priorities)
        if (match != null && match.loudAlertEnabled) {
            if (prefs.autoSwitchToNormalOnPriority && PhoneController.getCurrentRingerMode(context) != "NORMAL") {
                PhoneController.setRingerMode(context, "NORMAL", prefs.loudAlertVolumePercent)
            }
            val who = contactName ?: match.displayName
            LoudAlertService.trigger(
                context = context,
                title = "TOP PRIORITY CALL: $who",
                subtitle = "Calling from $phoneNumber [${match.relationTag}]"
            )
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

        val priorities = db.topPriorityDao().getAllPrioritiesSync()
        val priorityMatch = PriorityMatcher.findMatch(phoneNumber, contactName, priorities)
        val isTopPriority = priorityMatch != null

        val blockedNumbers = ruleDao.getValuesByType(SpamRuleEntity.TYPE_BLOCK_NUMBER).toSet()
        val allowedNumbers = ruleDao.getValuesByType(SpamRuleEntity.TYPE_ALLOW_NUMBER).toSet()

        // 1. Check Spam Call Detection (Top Priority bypasses spam block)
        val spamResult = if (!isTopPriority && prefs.spamDetectionEnabled) {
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
        val isUrgentRepeat = (prefs.urgentRepeatDetection && repeatCount >= 2) || isTopPriority
        val displayName = contactName ?: priorityMatch?.displayName ?: phoneNumber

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
                    contactName = contactName ?: priorityMatch?.displayName,
                    timestamp = now,
                    callType = "MISSED",
                    autoReplySent = false,
                    status = "PENDING",
                    intentTag = if (isTopPriority) "VIP" else if (isUrgentRepeat) "URGENT" else null,
                    isUrgent = isUrgentRepeat,
                    repeatCount = repeatCount
                )
            )
            return
        }

        if (prefs.autoReplyContactsOnly && contactName.isNullOrBlank() && !isTopPriority) {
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
                    contactName = contactName ?: priorityMatch?.displayName,
                    timestamp = now,
                    callType = "MISSED",
                    autoReplySent = false,
                    status = "PENDING",
                    intentTag = if (isTopPriority) "VIP" else if (isUrgentRepeat) "URGENT" else null,
                    isUrgent = isUrgentRepeat,
                    repeatCount = repeatCount
                )
            )
            Log.d(TAG, "Cooldown active for $phoneNumber. Skipping SMS.")
            return
        }

        val renderedMessage = ReplyTemplateEngine.render(
            template = prefs.replyMessage,
            callerName = contactName ?: priorityMatch?.displayName,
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
                    contactName = contactName ?: priorityMatch?.displayName,
                    timestamp = now,
                    callType = "MISSED",
                    autoReplySent = true,
                    autoReplyContent = renderedMessage,
                    status = "SMS_SENT",
                    intentTag = if (isTopPriority) "VIP" else if (isUrgentRepeat) "URGENT" else null,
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
        private var triggeredLoudForCurrentRing = false
        private var lastIncomingNumber: String? = null
    }
}
