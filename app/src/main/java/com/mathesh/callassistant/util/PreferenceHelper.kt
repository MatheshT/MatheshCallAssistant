package com.mathesh.callassistant.util

import android.content.Context
import android.content.SharedPreferences

class PreferenceHelper(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("mathesh_call_assistant_prefs", Context.MODE_PRIVATE)

    var isAssistantEnabled: Boolean
        get() = prefs.getBoolean(KEY_ASSISTANT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ASSISTANT_ENABLED, value).apply()

    var ownerName: String
        get() = prefs.getString(KEY_OWNER_NAME, "Mathesh") ?: "Mathesh"
        set(value) = prefs.edit().putString(KEY_OWNER_NAME, value).apply()

    var brutalDarkMode: Boolean
        get() = prefs.getBoolean(KEY_BRUTAL_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_BRUTAL_DARK_MODE, value).apply()

    var autoReplyEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REPLY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_REPLY_ENABLED, value).apply()

    var autoReplyContactsOnly: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REPLY_CONTACTS_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_REPLY_CONTACTS_ONLY, value).apply()

    var autoReplyAuthorizedOnly: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REPLY_AUTHORIZED_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_REPLY_AUTHORIZED_ONLY, value).apply()

    var skipCompanyCalls: Boolean
        get() = prefs.getBoolean(KEY_SKIP_COMPANY_CALLS, true)
        set(value) = prefs.edit().putBoolean(KEY_SKIP_COMPANY_CALLS, value).apply()

    var scheduleEnabled: Boolean
        get() = prefs.getBoolean(KEY_SCHEDULE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SCHEDULE_ENABLED, value).apply()

    var scheduleStartHour: Int
        get() = prefs.getInt(KEY_SCHEDULE_START_HOUR, 22)
        set(value) = prefs.edit().putInt(KEY_SCHEDULE_START_HOUR, value).apply()

    var scheduleEndHour: Int
        get() = prefs.getInt(KEY_SCHEDULE_END_HOUR, 7)
        set(value) = prefs.edit().putInt(KEY_SCHEDULE_END_HOUR, value).apply()

    var urgentRepeatDetection: Boolean
        get() = prefs.getBoolean(KEY_URGENT_REPEAT_DETECTION, true)
        set(value) = prefs.edit().putBoolean(KEY_URGENT_REPEAT_DETECTION, value).apply()

    var replyMessage: String
        get() = prefs.getString(KEY_REPLY_MESSAGE, DEFAULT_MESSAGE) ?: DEFAULT_MESSAGE
        set(value) = prefs.edit().putString(KEY_REPLY_MESSAGE, value).apply()

    var cooldownMinutes: Int
        get() = prefs.getInt(KEY_COOLDOWN_MINUTES, 5)
        set(value) = prefs.edit().putInt(KEY_COOLDOWN_MINUTES, value).apply()

    var spamDetectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_SPAM_DETECTION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SPAM_DETECTION_ENABLED, value).apply()

    var skipAutoReplyForSpam: Boolean
        get() = prefs.getBoolean(KEY_SKIP_AUTO_REPLY_SPAM, true)
        set(value) = prefs.edit().putBoolean(KEY_SKIP_AUTO_REPLY_SPAM, value).apply()

    var autoRejectSpamCalls: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REJECT_SPAM, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_REJECT_SPAM, value).apply()

    var blockUnknownInternational: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_UNKNOWN_INTL, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_UNKNOWN_INTL, value).apply()

    var moneyAlertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_MONEY_ALERTS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_MONEY_ALERTS_ENABLED, value).apply()

    var moneyMinAlertAmount: Int
        get() = prefs.getInt(KEY_MONEY_MIN_AMOUNT, 0)
        set(value) = prefs.edit().putInt(KEY_MONEY_MIN_AMOUNT, value).apply()

    var moneyVoiceReadoutEnabled: Boolean
        get() = prefs.getBoolean(KEY_MONEY_VOICE_READOUT, false)
        set(value) = prefs.edit().putBoolean(KEY_MONEY_VOICE_READOUT, value).apply()

    var moneyPrivacyMode: Boolean
        get() = prefs.getBoolean(KEY_MONEY_PRIVACY_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_MONEY_PRIVACY_MODE, value).apply()

    // Top Priority & Silent/Vibrate Bypass Loud Alert Settings
    var loudAlertEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOUD_ALERT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_LOUD_ALERT_ENABLED, value).apply()

    var loudAlertDurationSeconds: Int
        get() = prefs.getInt(KEY_LOUD_ALERT_DURATION_SEC, 15)
        set(value) = prefs.edit().putInt(KEY_LOUD_ALERT_DURATION_SEC, value).apply()

    var loudAlertVolumePercent: Int
        get() = prefs.getInt(KEY_LOUD_ALERT_VOLUME_PCT, 100)
        set(value) = prefs.edit().putInt(KEY_LOUD_ALERT_VOLUME_PCT, value).apply()

    var loudOnPriorityCall: Boolean
        get() = prefs.getBoolean(KEY_LOUD_ON_PRIORITY_CALL, true)
        set(value) = prefs.edit().putBoolean(KEY_LOUD_ON_PRIORITY_CALL, value).apply()

    var loudOnPrioritySms: Boolean
        get() = prefs.getBoolean(KEY_LOUD_ON_PRIORITY_SMS, true)
        set(value) = prefs.edit().putBoolean(KEY_LOUD_ON_PRIORITY_SMS, value).apply()

    var loudOnPriorityMoney: Boolean
        get() = prefs.getBoolean(KEY_LOUD_ON_PRIORITY_MONEY, true)
        set(value) = prefs.edit().putBoolean(KEY_LOUD_ON_PRIORITY_MONEY, value).apply()

    var loudOnAllMoney: Boolean
        get() = prefs.getBoolean(KEY_LOUD_ON_ALL_MONEY, false)
        set(value) = prefs.edit().putBoolean(KEY_LOUD_ON_ALL_MONEY, value).apply()

    var autoSwitchToNormalOnPriority: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SWITCH_NORMAL_PRIORITY, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SWITCH_NORMAL_PRIORITY, value).apply()

    // Reliable Call State Persistence & Always-On Jarvis Options
    var jarvisAlwaysListening: Boolean
        get() = prefs.getBoolean(KEY_JARVIS_ALWAYS_LISTENING, false)
        set(value) = prefs.edit().putBoolean(KEY_JARVIS_ALWAYS_LISTENING, value).apply()

    var jarvisProactiveVoiceAlerts: Boolean
        get() = prefs.getBoolean(KEY_JARVIS_PROACTIVE_VOICE, true)
        set(value) = prefs.edit().putBoolean(KEY_JARVIS_PROACTIVE_VOICE, value).apply()

    var voiceNormalModeOnly: Boolean
        get() = prefs.getBoolean(KEY_VOICE_NORMAL_MODE_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_VOICE_NORMAL_MODE_ONLY, value).apply()

    var vipVoiceInSilentVibrate: Boolean
        get() = prefs.getBoolean(KEY_VIP_VOICE_SILENT_VIBRATE, true)
        set(value) = prefs.edit().putBoolean(KEY_VIP_VOICE_SILENT_VIBRATE, value).apply()

    var vipVoiceOnlyNoAlarm: Boolean
        get() = prefs.getBoolean(KEY_VIP_VOICE_ONLY_NO_ALARM, true)
        set(value) = prefs.edit().putBoolean(KEY_VIP_VOICE_ONLY_NO_ALARM, value).apply()

    var voiceVolumePercent: Int
        get() = prefs.getInt(KEY_VOICE_VOLUME_PCT, 90)
        set(value) = prefs.edit().putInt(KEY_VOICE_VOLUME_PCT, value.coerceIn(10, 100)).apply()

    var voicePitch: Float
        get() = prefs.getFloat(KEY_VOICE_PITCH, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_PITCH, value.coerceIn(0.55f, 1.65f)).apply()

    var voiceSpeechRate: Float
        get() = prefs.getFloat(KEY_VOICE_SPEECH_RATE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_SPEECH_RATE, value.coerceIn(0.6f, 1.6f)).apply()

    var voiceProfile: String
        get() = prefs.getString(KEY_VOICE_PROFILE, "AUTO") ?: "AUTO"
        set(value) = prefs.edit().putString(KEY_VOICE_PROFILE, value).apply()

    var voiceEngineName: String
        get() = prefs.getString(KEY_VOICE_ENGINE_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_VOICE_ENGINE_NAME, value).apply()

    var logAnsweredCalls: Boolean
        get() = prefs.getBoolean(KEY_LOG_ANSWERED_CALLS, true)
        set(value) = prefs.edit().putBoolean(KEY_LOG_ANSWERED_CALLS, value).apply()

    var pendingCallIncoming: Boolean
        get() = prefs.getBoolean(KEY_PENDING_INCOMING, false)
        set(value) = prefs.edit().putBoolean(KEY_PENDING_INCOMING, value).apply()

    var pendingCallOutgoing: Boolean
        get() = prefs.getBoolean(KEY_PENDING_OUTGOING, false)
        set(value) = prefs.edit().putBoolean(KEY_PENDING_OUTGOING, value).apply()

    var pendingCallAnswered: Boolean
        get() = prefs.getBoolean(KEY_PENDING_ANSWERED, false)
        set(value) = prefs.edit().putBoolean(KEY_PENDING_ANSWERED, value).apply()

    var pendingCallNumber: String?
        get() = prefs.getString(KEY_PENDING_NUMBER, null)
        set(value) = prefs.edit().putString(KEY_PENDING_NUMBER, value).apply()

    var pendingCallStartTime: Long
        get() = prefs.getLong(KEY_PENDING_START_TIME, 0L)
        set(value) = prefs.edit().putLong(KEY_PENDING_START_TIME, value).apply()

    var pendingLoudTriggered: Boolean
        get() = prefs.getBoolean(KEY_PENDING_LOUD_TRIGGERED, false)
        set(value) = prefs.edit().putBoolean(KEY_PENDING_LOUD_TRIGGERED, value).apply()

    var lastLoggedCallNumber: String?
        get() = prefs.getString(KEY_LAST_LOGGED_NUM, null)
        set(value) = prefs.edit().putString(KEY_LAST_LOGGED_NUM, value).apply()

    var lastLoggedCallTime: Long
        get() = prefs.getLong(KEY_LAST_LOGGED_TIME, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_LOGGED_TIME, value).apply()

    var lastAppliedScheduleId: Long
        get() = prefs.getLong(KEY_LAST_APPLIED_SCHEDULE_ID, -1L)
        set(value) = prefs.edit().putLong(KEY_LAST_APPLIED_SCHEDULE_ID, value).apply()

    var loudScheduleEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOUD_SCHEDULE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_LOUD_SCHEDULE_ENABLED, value).apply()

    var loudScheduleStartHour: Int
        get() = prefs.getInt(KEY_LOUD_SCHEDULE_START, 22)
        set(value) = prefs.edit().putInt(KEY_LOUD_SCHEDULE_START, value).apply()

    var loudScheduleEndHour: Int
        get() = prefs.getInt(KEY_LOUD_SCHEDULE_END, 7)
        set(value) = prefs.edit().putInt(KEY_LOUD_SCHEDULE_END, value).apply()

    fun getLastSmsSentTime(phoneNumber: String): Long {
        return prefs.getLong("last_sms_$phoneNumber", 0L)
    }

    fun setLastSmsSentTime(phoneNumber: String, time: Long) {
        prefs.edit().putLong("last_sms_$phoneNumber", time).apply()
    }

    fun resetToDefaults() {
        prefs.edit().clear().commit()
        isAssistantEnabled = true
    }

    companion object {
        private const val KEY_ASSISTANT_ENABLED = "key_assistant_enabled"
        private const val KEY_OWNER_NAME = "key_owner_name"
        private const val KEY_BRUTAL_DARK_MODE = "key_brutal_dark_mode"
        private const val KEY_AUTO_REPLY_ENABLED = "key_auto_reply_enabled"
        private const val KEY_AUTO_REPLY_CONTACTS_ONLY = "key_auto_reply_contacts_only"
        private const val KEY_AUTO_REPLY_AUTHORIZED_ONLY = "key_auto_reply_authorized_only"
        private const val KEY_SKIP_COMPANY_CALLS = "key_skip_company_calls"
        private const val KEY_SCHEDULE_ENABLED = "key_schedule_enabled"
        private const val KEY_SCHEDULE_START_HOUR = "key_schedule_start_hour"
        private const val KEY_SCHEDULE_END_HOUR = "key_schedule_end_hour"
        private const val KEY_URGENT_REPEAT_DETECTION = "key_urgent_repeat_detection"
        private const val KEY_REPLY_MESSAGE = "key_reply_message"
        private const val KEY_COOLDOWN_MINUTES = "key_cooldown_minutes"
        private const val KEY_SPAM_DETECTION_ENABLED = "key_spam_detection_enabled"
        private const val KEY_SKIP_AUTO_REPLY_SPAM = "key_skip_auto_reply_spam"
        private const val KEY_AUTO_REJECT_SPAM = "key_auto_reject_spam"
        private const val KEY_BLOCK_UNKNOWN_INTL = "key_block_unknown_intl"
        private const val KEY_MONEY_ALERTS_ENABLED = "key_money_alerts_enabled"
        private const val KEY_MONEY_MIN_AMOUNT = "key_money_min_amount"
        private const val KEY_MONEY_VOICE_READOUT = "key_money_voice_readout"
        private const val KEY_MONEY_PRIVACY_MODE = "key_money_privacy_mode"
        private const val KEY_LOUD_ALERT_ENABLED = "key_loud_alert_enabled"
        private const val KEY_LOUD_ALERT_DURATION_SEC = "key_loud_alert_duration_sec"
        private const val KEY_LOUD_ALERT_VOLUME_PCT = "key_loud_alert_volume_pct"
        private const val KEY_LOUD_ON_PRIORITY_CALL = "key_loud_on_priority_call"
        private const val KEY_LOUD_ON_PRIORITY_SMS = "key_loud_on_priority_sms"
        private const val KEY_LOUD_ON_PRIORITY_MONEY = "key_loud_on_priority_money"
        private const val KEY_LOUD_ON_ALL_MONEY = "key_loud_on_all_money"
        private const val KEY_AUTO_SWITCH_NORMAL_PRIORITY = "key_auto_switch_normal_priority"
        private const val KEY_JARVIS_ALWAYS_LISTENING = "key_jarvis_always_listening"
        private const val KEY_JARVIS_PROACTIVE_VOICE = "key_jarvis_proactive_voice"
        private const val KEY_VOICE_NORMAL_MODE_ONLY = "key_voice_normal_mode_only"
        private const val KEY_VIP_VOICE_SILENT_VIBRATE = "key_vip_voice_silent_vibrate"
        private const val KEY_VIP_VOICE_ONLY_NO_ALARM = "key_vip_voice_only_no_alarm"
        private const val KEY_VOICE_VOLUME_PCT = "key_voice_volume_pct"
        private const val KEY_VOICE_PITCH = "key_voice_pitch"
        private const val KEY_VOICE_SPEECH_RATE = "key_voice_speech_rate"
        private const val KEY_VOICE_PROFILE = "key_voice_profile"
        private const val KEY_VOICE_ENGINE_NAME = "key_voice_engine_name"
        private const val KEY_LOG_ANSWERED_CALLS = "key_log_answered_calls"
        private const val KEY_PENDING_INCOMING = "key_pending_incoming"
        private const val KEY_PENDING_OUTGOING = "key_pending_outgoing"
        private const val KEY_PENDING_ANSWERED = "key_pending_answered"
        private const val KEY_PENDING_NUMBER = "key_pending_number"
        private const val KEY_PENDING_START_TIME = "key_pending_start_time"
        private const val KEY_PENDING_LOUD_TRIGGERED = "key_pending_loud_triggered"
        private const val KEY_LAST_LOGGED_NUM = "key_last_logged_num"
        private const val KEY_LAST_LOGGED_TIME = "key_last_logged_time"
        private const val KEY_LAST_APPLIED_SCHEDULE_ID = "key_last_applied_schedule_id"
        private const val KEY_LOUD_SCHEDULE_ENABLED = "key_loud_schedule_enabled"
        private const val KEY_LOUD_SCHEDULE_START = "key_loud_schedule_start"
        private const val KEY_LOUD_SCHEDULE_END = "key_loud_schedule_end"

        const val DEFAULT_MESSAGE =
            "Hi {caller}, {owner} is not able to answer right now. What message would you like to leave? Please reply to this SMS and I will inform {owner}."
    }
}
