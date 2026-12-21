package com.mathesh.callassistant.detector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePolicyEvaluatorTest {

    @Test
    fun nonVipSpeaksOnlyInNormalMode() {
        val normalDecision = VoicePolicyEvaluator.evaluate(
            isVipEvent = false,
            ringerMode = VoicePolicyEvaluator.MODE_NORMAL
        )
        assertTrue(normalDecision.shouldSpeak)
        assertFalse(normalDecision.useAlarmStream)

        val vibrateDecision = VoicePolicyEvaluator.evaluate(
            isVipEvent = false,
            ringerMode = VoicePolicyEvaluator.MODE_VIBRATE
        )
        assertFalse(vibrateDecision.shouldSpeak)

        val silentDecision = VoicePolicyEvaluator.evaluate(
            isVipEvent = false,
            ringerMode = VoicePolicyEvaluator.MODE_SILENT
        )
        assertFalse(silentDecision.shouldSpeak)

        val dndDecision = VoicePolicyEvaluator.evaluate(
            isVipEvent = false,
            ringerMode = VoicePolicyEvaluator.MODE_NORMAL,
            interruptionFilter = VoicePolicyEvaluator.FILTER_PRIORITY
        )
        assertFalse(dndDecision.shouldSpeak)
    }

    @Test
    fun vipSpeaksInVibrateAndSilentUsingAlarmStreamWithoutRingtone() {
        val vibrateVip = VoicePolicyEvaluator.evaluate(
            isVipEvent = true,
            vipMemberAlertEnabled = true,
            ringerMode = VoicePolicyEvaluator.MODE_VIBRATE
        )
        assertTrue(vibrateVip.shouldSpeak)
        assertTrue(vibrateVip.useAlarmStream)
        assertTrue(vibrateVip.suppressAlarmRingtone)

        val silentVip = VoicePolicyEvaluator.evaluate(
            isVipEvent = true,
            vipMemberAlertEnabled = true,
            ringerMode = VoicePolicyEvaluator.MODE_SILENT
        )
        assertTrue(silentVip.shouldSpeak)
        assertTrue(silentVip.useAlarmStream)
        assertTrue(silentVip.suppressAlarmRingtone)

        val normalVip = VoicePolicyEvaluator.evaluate(
            isVipEvent = true,
            vipMemberAlertEnabled = true,
            ringerMode = VoicePolicyEvaluator.MODE_NORMAL
        )
        assertTrue(normalVip.shouldSpeak)
        assertFalse(normalVip.useAlarmStream)
        assertTrue(normalVip.suppressAlarmRingtone)
    }

    @Test
    fun vipRespectsMemberAndGlobalBypassToggles() {
        val memberDisabled = VoicePolicyEvaluator.evaluate(
            isVipEvent = true,
            vipMemberAlertEnabled = false,
            ringerMode = VoicePolicyEvaluator.MODE_SILENT
        )
        assertFalse(memberDisabled.shouldSpeak)

        val memberDisabledNormal = VoicePolicyEvaluator.evaluate(
            isVipEvent = true,
            vipMemberAlertEnabled = false,
            ringerMode = VoicePolicyEvaluator.MODE_NORMAL
        )
        assertFalse(memberDisabledNormal.shouldSpeak)

        val bypassDisabled = VoicePolicyEvaluator.evaluate(
            isVipEvent = true,
            vipMemberAlertEnabled = true,
            vipVoiceInSilentVibrateEnabled = false,
            ringerMode = VoicePolicyEvaluator.MODE_VIBRATE
        )
        assertFalse(bypassDisabled.shouldSpeak)

        val allowAlarmAlso = VoicePolicyEvaluator.evaluate(
            isVipEvent = true,
            vipMemberAlertEnabled = true,
            vipVoiceInSilentVibrateEnabled = true,
            vipVoiceOnlyNoAlarm = false,
            ringerMode = VoicePolicyEvaluator.MODE_SILENT
        )
        assertTrue(allowAlarmAlso.shouldSpeak)
        assertEquals(false, allowAlarmAlso.suppressAlarmRingtone)
    }
}
