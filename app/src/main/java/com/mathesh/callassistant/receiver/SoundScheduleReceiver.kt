package com.mathesh.callassistant.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mathesh.callassistant.util.SoundScheduleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SoundScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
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
