package com.example.mindbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.mindbridge.service.AlarmNotificationSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver triggered periodically by AlarmManager to fetch and trigger
 * repeating alarm notifications even when the app is in background or closed.
 */
class AlarmSyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmNotificationSyncManager.syncAndShowDueAlarms(context.applicationContext)
            } finally {
                AlarmNotificationSyncManager.scheduleNextCheck(context.applicationContext)
                pendingResult.finish()
            }
        }
    }
}
