package com.mathesh.callassistant.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.detector.SoundScheduleEvaluator
import com.mathesh.callassistant.receiver.SoundScheduleReceiver

object SoundScheduleManager {

    private const val ALARM_REQUEST_CODE = 8081

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    suspend fun evaluateAndReschedule(context: Context, forceApply: Boolean = false): String {
        val ctx = context.applicationContext
        val prefs = PreferenceHelper(ctx)
        val dao = CallAssistantApp.instance.database.soundScheduleDao()
        val schedules = dao.getEnabledSchedulesSync()

        val eval = SoundScheduleEvaluator.evaluate(schedules)
        val currentMode = PhoneController.getCurrentRingerMode(ctx)
        var statusMsg = "No active schedule right now (Mode: $currentMode)."

        if (eval.activeSchedule != null && eval.targetMode != null) {
            val sched = eval.activeSchedule
            val target = eval.targetMode
            val shouldApply = forceApply || currentMode != target || prefs.lastAppliedScheduleId != sched.id
            prefs.lastAppliedScheduleId = sched.id

            if (shouldApply && currentMode != target) {
                statusMsg = PhoneController.setRingerMode(ctx, target, prefs.loudAlertVolumePercent)
            } else {
                statusMsg = "Schedule \"${sched.label}\" active: $target"
            }
        } else if (prefs.lastAppliedScheduleId != -1L) {
            val prevId = prefs.lastAppliedScheduleId
            prefs.lastAppliedScheduleId = -1L
            val prevSched = schedules.firstOrNull { it.id == prevId }
            if (prevSched == null || prevSched.revertToNormalOnEnd) {
                if (currentMode != "NORMAL") {
                    statusMsg = PhoneController.setRingerMode(ctx, "NORMAL", prefs.loudAlertVolumePercent)
                }
            }
        }

        val nextMillis = SoundScheduleEvaluator.computeNextBoundaryMillis(schedules)
        if (nextMillis != null) {
            scheduleAlarmAt(ctx, nextMillis)
        } else {
            cancelAlarm(ctx)
        }
        return statusMsg
    }

    fun cancelScheduledAlarms(context: Context) {
        val ctx = context.applicationContext
        PreferenceHelper(ctx).lastAppliedScheduleId = -1L
        cancelAlarm(ctx)
    }

    private fun scheduleAlarmAt(context: Context, triggerAtMillis: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmPendingIntent(context)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } catch (_: Exception) {}
    }

    private fun cancelAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(alarmPendingIntent(context))
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SoundScheduleReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
