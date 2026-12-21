package com.mathesh.callassistant.detector

/**
 * Pure policy engine deciding whether RingMind may speak aloud and which audio stream to use.
 *
 * Rules:
 * - General (non-VIP) Voice Assistant and proactive alerts speak ONLY when ringerMode == "NORMAL"
 *   (and DND is not silencing normal notifications) whenever [normalModeOnlyEnabled] is true.
 * - VIP (Top Priority) events can still speak even in "VIBRATE" or "SILENT" mode via the Alarm
 *   audio stream ([useAlarmStream] = true), without triggering the alarm ringtone siren when
 *   [vipVoiceOnlyNoAlarm] is true.
 */
data class VoiceDecision(
    val shouldSpeak: Boolean,
    val useAlarmStream: Boolean,
    val suppressAlarmRingtone: Boolean,
    val reason: String
)

object VoicePolicyEvaluator {

    const val MODE_NORMAL = "NORMAL"
    const val MODE_VIBRATE = "VIBRATE"
    const val MODE_SILENT = "SILENT"

    // Standard android.app.NotificationManager interruption filter integer constants
    const val FILTER_ALL = 1
    const val FILTER_PRIORITY = 2
    const val FILTER_NONE = 3
    const val FILTER_ALARMS = 4

    fun evaluate(
        isVipEvent: Boolean,
        vipMemberAlertEnabled: Boolean = true,
        normalModeOnlyEnabled: Boolean = true,
        vipVoiceInSilentVibrateEnabled: Boolean = true,
        vipVoiceOnlyNoAlarm: Boolean = true,
        ringerMode: String = MODE_NORMAL,
        interruptionFilter: Int = FILTER_ALL
    ): VoiceDecision {
        val normalizedMode = ringerMode.trim().uppercase()
        val isNormalRinger = normalizedMode == MODE_NORMAL
        val isNormalDndAllowed = interruptionFilter == FILTER_ALL

        if (isVipEvent) {
            if (!vipMemberAlertEnabled) {
                return VoiceDecision(
                    shouldSpeak = false,
                    useAlarmStream = false,
                    suppressAlarmRingtone = false,
                    reason = "VIP alert disabled for this contact"
                )
            }
            if (isNormalRinger && isNormalDndAllowed) {
                return VoiceDecision(
                    shouldSpeak = true,
                    useAlarmStream = false,
                    suppressAlarmRingtone = vipVoiceOnlyNoAlarm,
                    reason = "VIP voice active in NORMAL mode"
                )
            }
            if (vipVoiceInSilentVibrateEnabled && vipMemberAlertEnabled) {
                return VoiceDecision(
                    shouldSpeak = true,
                    useAlarmStream = true,
                    suppressAlarmRingtone = vipVoiceOnlyNoAlarm,
                    reason = "VIP voice bypass active in $normalizedMode mode"
                )
            }
            return VoiceDecision(
                shouldSpeak = false,
                useAlarmStream = false,
                suppressAlarmRingtone = false,
                reason = "VIP voice muted in $normalizedMode mode"
            )
        }

        if (!normalModeOnlyEnabled) {
            return VoiceDecision(
                shouldSpeak = true,
                useAlarmStream = false,
                suppressAlarmRingtone = false,
                reason = "Normal-mode-only lock disabled"
            )
        }

        return if (isNormalRinger && isNormalDndAllowed) {
            VoiceDecision(
                shouldSpeak = true,
                useAlarmStream = false,
                suppressAlarmRingtone = false,
                reason = "Phone is in NORMAL mode"
            )
        } else {
            val dndSuffix = if (isNormalRinger && !isNormalDndAllowed) " (DND)" else ""
            VoiceDecision(
                shouldSpeak = false,
                useAlarmStream = false,
                suppressAlarmRingtone = false,
                reason = "Voice Assistant muted in $normalizedMode$dndSuffix mode"
            )
        }
    }
}
