package com.mathesh.callassistant

import android.app.Application
import com.mathesh.callassistant.data.AppDatabase
import com.mathesh.callassistant.util.NotificationHelper

class CallAssistantApp : Application() {
    
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Initialize notification channels
        NotificationHelper.createNotificationChannels(this)
    }

    companion object {
        lateinit var instance: CallAssistantApp
            private set
    }
}
