package com.example.mindbridge

import android.app.Application
import android.content.Context
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.utils.NotificationHelper

class MindBridgeApp : Application() {
    companion object {
        lateinit var instance: MindBridgeApp
            private set
        val context: Context
            get() = instance.applicationContext
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        MindBridgePrefs.init(this)
        NotificationHelper.createChannels(this)
    }
}
