package com.mathesh.callassistant.receiver

import android.content.Context
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import android.util.Log
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.detector.CallDirectionClassifier
import com.mathesh.callassistant.detector.PhoneNumberUtils
import com.mathesh.callassistant.detector.PriorityMatcher
import com.mathesh.callassistant.detector.ReplyTemplateEngine
import com.mathesh.callassistant.detector.ScheduleHelper
import com.mathesh.callassistant.detector.SpamCallDetector
import com.mathesh.callassistant.service.LoudAlertService
import com.mathesh.callassistant.util.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object CallEventProcessor {

    private const val TAG = "CallEventProcessor"

    fun onCallStateChanged(
        context: Context,
        state: Int,
        incomingNumber: String?,
        onFinished: (() -> Unit)? = null
    ) {
        val ctx = context.applicationContext
        val prefs = PreferenceHelper(ctx)

        if (!incomingNumber.isNullOrBlank()) {
            prefs.pendingCallNumber = incomingNumber
        }

        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                if (!prefs.pendingCallIncoming) {
                    prefs.pendingCallIncoming = true
                    prefs.pendingCallOutgoing = false
                    prefs.pendingCallAnswered = false
                    prefs.pendingCallStartTime = System.currentTimeMillis()
                    prefs.pendingLoudTriggered = false
                }
                val num = prefs.pendingCallNumber
                if (!num.isNullOrBlank() && !prefs.pendingLoudTriggered) {
                    CoroutineScope(Dispatchers.IO).launch {
                        checkPriorityRingingAlert(ctx, num)
                    }
                }
                onFinished?.invoke()
            }

            TelephonyManager.CALL_STATE_OFFHOOK -> {
                if (prefs.pendingCallIncoming) {
                    prefs.pendingCallAnswered = true
                    LoudAlertService.stop(ctx)
                } else if (!prefs.pendingCallOutgoing) {
                    // Outgoing call started directly without RINGING
                    prefs.pendingCallOutgoing = true
                    prefs.pendingCallAnswered = false
                    prefs.pendingCallStartTime = System.currentTimeMillis()
                }
                onFinished?.invoke()
            }

            TelephonyManager.CALL_STATE_IDLE -> {
                if (!prefs.pendingCallIncoming && !prefs.pendingCallOutgoing) {
                    onFinished?.invoke()
                    return
                }

                val wasIncoming = prefs.pendingCallIncoming
                val wasOutgoing = prefs.pendingCallOutgoing
                val wasAnswered = prefs.pendingCallAnswered
                val startTime = prefs.pendingCallStartTime
                val knownNumber = prefs.pendingCallNumber
                val loudAlreadyTriggered = prefs.pendingLoudTriggered

                // Clear immediately to prevent duplicate handling from multiple listeners
                prefs.pendingCallIncoming = false
                prefs.pendingCallOutgoing = false
                prefs.pendingCallAnswered = false
                prefs.pendingCallNumber = null
                prefs.pendingLoudTriggered = false

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        delay(900L)
                        finalizeCall(
                            context = ctx,
                            wasIncoming = wasIncoming,
                            wasOutgoing = wasOutgoing,
                            wasAnswered = wasAnswered,
                            startTime = startTime,
                            knownNumber = knownNumber,
                            loudAlreadyTriggered = loudAlreadyTriggered
                        )
                    } finally {
                        onFinished?.invoke()
                    }
                }
            }

            else -> onFinished?.invoke()
        }
    }

    fun onCallScreened(context: Context, phoneNumber: String) {
        val ctx = context.applicationContext
        val prefs = PreferenceHelper(ctx)
        if (phoneNumber.isBlank()) return

        prefs.pendingCallIncoming = true
        prefs.pendingCallAnswered = false
        prefs.pendingCallStartTime = System.currentTimeMillis()
        prefs.pendingCallNumber = phoneNumber
        prefs.pendingLoudTriggered = false

        CoroutineScope(Dispatchers.IO).launch {
            checkPriorityRingingAlert(ctx, phoneNumber)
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
            prefs.pendingLoudTriggered = true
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

    private suspend fun finalizeCall(
        context: Context,
        wasIncoming: Boolean,
        wasOutgoing: Boolean,
        wasAnswered: Boolean,
        startTime: Long,
        knownNumber: String?,
        loudAlreadyTriggered: Boolean
    ) {
        val prefs = PreferenceHelper(context)
        if (!prefs.isAssistantEnabled) return

        val now = System.currentTimeMillis()
        var systemCall = CallLogLookupHelper.getLatestCallSince(context, startTime - 10_000L)
        if (systemCall == null) {
            // Samsung devices sometimes take slightly longer than 900ms to flush CallLog
            delay(800L)
            systemCall = CallLogLookupHelper.getLatestCallSince(context, startTime - 10_000L)
        }

        val phoneNumber = knownNumber?.takeIf { it.isNotBlank() }
            ?: systemCall?.number?.takeIf { it.isNotBlank() }
            ?: return

        // Deduplicate if both BroadcastReceiver & TelephonyCallback observe same event
        val lastNum = prefs.lastLoggedCallNumber
        val lastTime = prefs.lastLoggedCallTime
        if (lastNum != null && PhoneNumberUtils.matches(lastNum, phoneNumber) && (now - lastTime) < 4000L) {
            return
        }
        prefs.lastLoggedCallNumber = phoneNumber
        prefs.lastLoggedCallTime = now

        val db = CallAssistantApp.instance.database
        val ruleDao = db.spamRuleDao()
        val callDao = db.callLogDao()
        val contactName = ContactHelper.getContactName(context, phoneNumber)
        val priorities = db.topPriorityDao().getAllPrioritiesSync()
        val priorityMatch = PriorityMatcher.findMatch(phoneNumber, contactName, priorities)
        val isTopPriority = priorityMatch != null

        val callType = CallDirectionClassifier.classify(
            wasIncoming = wasIncoming,
            wasOutgoing = wasOutgoing,
            wasAnswered = wasAnswered,
            systemCallType = systemCall?.type
        )

        // Answered Incoming or Outgoing Call -> count cleanly without sending auto-SMS
        if (!CallDirectionClassifier.isMissedOrRejected(callType)) {
            if (prefs.logAnsweredCalls || callType == CallDirectionClassifier.TYPE_OUTGOING) {
                callDao.insert(
                    CallLogEntity(
                        phoneNumber = phoneNumber,
                        contactName = contactName ?: priorityMatch?.displayName,
                        timestamp = now,
                        callType = callType,
                        autoReplySent = false,
                        status = if (callType == CallDirectionClassifier.TYPE_OUTGOING) "OUTGOING" else "ANSWERED",
                        intentTag = if (isTopPriority) "VIP" else null,
                        isUrgent = isTopPriority
                    )
                )
            }
            return
        }

        // If RINGING broadcast hid the number on Android 15 and we only got it from CallLog now:
        if (isTopPriority && !loudAlreadyTriggered && priorityMatch!!.loudAlertEnabled &&
            prefs.loudAlertEnabled && prefs.loudOnPriorityCall &&
            ScheduleHelper.isWithinSchedule(prefs.loudScheduleEnabled, prefs.loudScheduleStartHour, prefs.loudScheduleEndHour)
        ) {
            if (prefs.autoSwitchToNormalOnPriority && PhoneController.getCurrentRingerMode(context) != "NORMAL") {
                PhoneController.setRingerMode(context, "NORMAL", prefs.loudAlertVolumePercent)
            }
            val who = contactName ?: priorityMatch.displayName
            LoudAlertService.trigger(
                context = context,
                title = "MISSED VIP CALL: $who",
                subtitle = "Missed call from $phoneNumber [${priorityMatch.relationTag}]"
            )
        }

        val blockedNumbers = ruleDao.getValuesByType(SpamRuleEntity.TYPE_BLOCK_NUMBER).toSet()
        val allowedNumbers = ruleDao.getValuesByType(SpamRuleEntity.TYPE_ALLOW_NUMBER).toSet()

        // 1. Spam Call Check (Top Priority bypasses spam block)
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

        // 2. Urgent Repeat Caller Breakthrough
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

        // 3. Proactive Screen-Off Jarvis Voice Announcement
        if (prefs.jarvisProactiveVoiceAlerts && !isTopPriority) {
            MoneyVoiceAnnouncer.speakPlain(
                context,
                "${prefs.ownerName}, you missed a call from $displayName."
            )
        }

        // 4. Auto-Reply Schedule & Rules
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

        // 5. Anti-spam cooldown check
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
            return
        }

        val renderedMessage = ReplyTemplateEngine.render(
            template = prefs.replyMessage,
            callerName = contactName ?: priorityMatch?.displayName,
            ownerName = prefs.ownerName
        )

        // 6. Send Auto-SMS via SmsManager
        var smsSentOk = false
        try {
            @Suppress("DEPRECATION")
            val smsManager = context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
            val parts = smsManager.divideMessage(renderedMessage)
            smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
            prefs.setLastSmsSentTime(phoneNumber, now)
            smsSentOk = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send auto-reply SMS", e)
        }

        callDao.insert(
            CallLogEntity(
                phoneNumber = phoneNumber,
                contactName = contactName ?: priorityMatch?.displayName,
                timestamp = now,
                callType = "MISSED",
                autoReplySent = smsSentOk,
                autoReplyContent = if (smsSentOk) renderedMessage else null,
                status = if (smsSentOk) "SMS_SENT" else "PENDING",
                intentTag = if (isTopPriority) "VIP" else if (isUrgentRepeat) "URGENT" else null,
                isUrgent = isUrgentRepeat,
                repeatCount = repeatCount
            )
        )

        if (smsSentOk) {
            NotificationHelper.showAutoSmsSentNotification(context, displayName, phoneNumber, prefs.ownerName)
        }
    }
}
