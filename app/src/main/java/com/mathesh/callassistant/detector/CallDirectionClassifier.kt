package com.mathesh.callassistant.detector

object CallDirectionClassifier {

    const val TYPE_MISSED = "MISSED"
    const val TYPE_REJECTED = "REJECTED"
    const val TYPE_INCOMING = "INCOMING"
    const val TYPE_OUTGOING = "OUTGOING"

    // Mirrors android.provider.CallLog.Calls constants without Android framework coupling
    private const val SYSTEM_INCOMING_TYPE = 1
    private const val SYSTEM_OUTGOING_TYPE = 2
    private const val SYSTEM_MISSED_TYPE = 3
    private const val SYSTEM_REJECTED_TYPE = 5

    fun classify(
        wasIncoming: Boolean,
        wasOutgoing: Boolean,
        wasAnswered: Boolean,
        systemCallType: Int?
    ): String {
        return when (systemCallType) {
            SYSTEM_OUTGOING_TYPE -> TYPE_OUTGOING
            SYSTEM_INCOMING_TYPE -> TYPE_INCOMING
            SYSTEM_REJECTED_TYPE -> TYPE_REJECTED
            SYSTEM_MISSED_TYPE -> TYPE_MISSED
            else -> when {
                wasOutgoing && !wasIncoming -> TYPE_OUTGOING
                wasIncoming && wasAnswered -> TYPE_INCOMING
                else -> TYPE_MISSED
            }
        }
    }

    fun isMissedOrRejected(callType: String): Boolean {
        return callType == TYPE_MISSED || callType == TYPE_REJECTED
    }
}
