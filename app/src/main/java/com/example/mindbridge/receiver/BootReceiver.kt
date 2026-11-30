package com.example.mindbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.mindbridge.service.AlarmNotificationSyncManager

/**
 * BroadcastReceiver triggered when the device finishes booting to reschedule
 * background alarm notification checks.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            AlarmNotificationSyncManager.scheduleNextCheck(context.applicationContext)
            com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(context.applicationContext)
        }
    }
}
