package com.mathesh.callassistant.util

import android.app.NotificationManager
import android.content.Context
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.service.AssistantGuardianService
import com.mathesh.callassistant.service.LoudAlertService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Coordinates Start, Stop, and Reset lifecycle transitions across SharedPreferences,
 * AssistantGuardianService, LoudAlertService, SoundScheduleManager, and Room database.
 */
object AppLifecycleController {

    fun startApp(context: Context) {
        val ctx = context.applicationContext
        val prefs = PreferenceHelper(ctx)
        prefs.isAssistantEnabled = true
        AssistantGuardianService.start(ctx, force = true)
        CoroutineScope(Dispatchers.IO).launch {
            SoundScheduleManager.evaluateAndReschedule(ctx)
        }
    }

    fun stopApp(context: Context) {
        val ctx = context.applicationContext
        val prefs = PreferenceHelper(ctx)
        prefs.isAssistantEnabled = false
        LoudAlertService.stop(ctx)
        SoundScheduleManager.cancelScheduledAlarms(ctx)
        AssistantGuardianService.stop(ctx)
    }

    suspend fun resetApp(context: Context, wipeDatabase: Boolean) {
        val ctx = context.applicationContext
        LoudAlertService.stop(ctx)
        SoundScheduleManager.cancelScheduledAlarms(ctx)
        AssistantGuardianService.stop(ctx)

        if (wipeDatabase) {
            val db = CallAssistantApp.instance.database
            db.callLogDao().clearAll()
            db.moneyTransactionDao().clearAll()
            db.topPriorityDao().clearAll()
            db.spamRuleDao().clearAll()
            db.soundScheduleDao().clearAll()
        }

        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancelAll()
        } catch (_: Exception) {}

        val prefs = PreferenceHelper(ctx)
        prefs.resetToDefaults()

        AssistantGuardianService.start(ctx, force = true)
        SoundScheduleManager.evaluateAndReschedule(ctx)
    }
}
