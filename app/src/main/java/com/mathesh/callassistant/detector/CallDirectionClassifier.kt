package com.mathesh.callassistant.detector

object CallDirectionClassifier {

    const val TYPE_MISSED = "MISSED"
    const val TYPE_REJECTED = "REJECTED"
    const val TYPE_INCOMING = "INCOMING"
    const val TYPE_OUTGOING = "OUTGOING"
    const val TYPE_BLOCKED = "BLOCKED"

    // Mirrors android.provider.CallLog.Calls constants without Android framework coupling
    private const val SYSTEM_INCOMING_TYPE = 1
    private const val SYSTEM_OUTGOING_TYPE = 2
    private const val SYSTEM_MISSED_TYPE = 3
    private const val SYSTEM_REJECTED_TYPE = 5
    private const val SYSTEM_BLOCKED_TYPE = 6
    private const val SYSTEM_ANSWERED_EXTERNALLY_TYPE = 7

    fun classify(
        wasIncoming: Boolean,
        wasOutgoing: Boolean,
        wasAnswered: Boolean,
        systemCallType: Int?,
        durationSeconds: Long = 0L
    ): String {
        if (systemCallType == SYSTEM_OUTGOING_TYPE || (wasOutgoing && !wasIncoming && systemCallType == null)) {
            return TYPE_OUTGOING
        }

        // Answered locally, via Bluetooth/wearable, or had non-zero conversation duration -> NEVER treat as missed
        if ((wasIncoming && wasAnswered) ||
            durationSeconds > 0L ||
            systemCallType == SYSTEM_INCOMING_TYPE ||
            systemCallType == SYSTEM_ANSWERED_EXTERNALLY_TYPE
        ) {
            return TYPE_INCOMING
        }

        return when (systemCallType) {
            SYSTEM_BLOCKED_TYPE -> TYPE_BLOCKED
            SYSTEM_REJECTED_TYPE -> TYPE_REJECTED
            SYSTEM_MISSED_TYPE -> TYPE_MISSED
            else -> TYPE_MISSED
        }
    }

    fun isMissedOrRejected(callType: String): Boolean {
        return callType == TYPE_MISSED || callType == TYPE_REJECTED
    }
}
