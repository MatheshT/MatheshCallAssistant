package com.mathesh.callassistant.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mathesh.callassistant.service.AssistantGuardianService
import com.mathesh.callassistant.util.SoundScheduleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val prefs = com.mathesh.callassistant.util.PreferenceHelper(context)
            if (!prefs.isAssistantEnabled) return
            AssistantGuardianService.start(context)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SoundScheduleManager.evaluateAndReschedule(context.applicationContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
