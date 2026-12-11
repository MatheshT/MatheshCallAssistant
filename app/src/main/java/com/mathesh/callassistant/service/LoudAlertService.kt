package com.mathesh.callassistant.service

import android.content.Context
import com.mathesh.callassistant.util.LoudAlertPlayer

/**
 * Facade delegating loud alert playback to [LoudAlertPlayer] so triggers work reliably
 * from background receivers, CallScreeningService, and UI without Android 14+ FGS crashes.
 */
object LoudAlertService {

    fun trigger(context: Context, title: String, subtitle: String) {
        LoudAlertPlayer.start(context, title, subtitle)
    }

    fun stop(context: Context) {
        LoudAlertPlayer.stop(context)
    }
}
