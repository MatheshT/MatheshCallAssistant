package com.mathesh.callassistant.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.SpamRuleEntity
import com.mathesh.callassistant.detector.SpamCallDetector
import com.mathesh.callassistant.util.ContactHelper
import com.mathesh.callassistant.util.NotificationHelper
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.Q)
class AssistantCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart ?: ""
        val prefs = PreferenceHelper(applicationContext)

        if (!prefs.isAssistantEnabled || !prefs.spamDetectionEnabled || number.isBlank()) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val db = CallAssistantApp.instance.database
            val ruleDao = db.spamRuleDao()
            val blocked = ruleDao.getValuesByType(SpamRuleEntity.TYPE_BLOCK_NUMBER).toSet()
            val allowed = ruleDao.getValuesByType(SpamRuleEntity.TYPE_ALLOW_NUMBER).toSet()
            val contactName = ContactHelper.getContactName(applicationContext, number)

            val spamResult = SpamCallDetector.analyze(
                phoneNumber = number,
                contactName = contactName,
                blockedNumbers = blocked,
                allowedNumbers = allowed,
                blockUnknownInternational = prefs.blockUnknownInternational
            )

            if (spamResult.isSpam && prefs.autoRejectSpamCalls) {
                db.callLogDao().insert(
                    CallLogEntity(
                        phoneNumber = number,
                        contactName = contactName,
                        timestamp = System.currentTimeMillis(),
                        callType = "SPAM_CALL",
                        status = "SPAM",
                        isSpam = true,
                        spamScore = spamResult.confidence,
                        spamCategory = spamResult.category,
                        spamReason = "${spamResult.summaryReason} (Auto-Rejected)"
                    )
                )
                NotificationHelper.showSpamCallNotification(
                    context = applicationContext,
                    phoneNumber = number,
                    category = spamResult.category,
                    reason = "${spamResult.summaryReason} (Blocked automatically)",
                    confidence = spamResult.confidence
                )
                val response = CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSilenceCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(false)
                    .build()
                respondToCall(callDetails, response)
            } else {
                respondToCall(callDetails, CallResponse.Builder().build())
            }
        }
    }
}
