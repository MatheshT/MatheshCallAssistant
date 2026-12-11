package com.mathesh.callassistant.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mathesh.callassistant.util.LoudAlertPlayer

class LoudAlertStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        LoudAlertPlayer.stop(context)
    }
}
