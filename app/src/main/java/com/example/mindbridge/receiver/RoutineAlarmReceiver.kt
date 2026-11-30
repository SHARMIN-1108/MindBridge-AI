package com.example.mindbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.utils.AlarmSoundPlayer
import com.example.mindbridge.utils.NotificationHelper

/**
 * BroadcastReceiver triggered by AlarmManager at the exact scheduled time.
 * - Plays loud alarm ringtone
 * - Displays high-priority notification with "✓ Mark Complete" and "Dismiss" buttons
 * - Cancels automatically if the task was already completed
 */
class RoutineAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "RoutineAlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("TASK_ID") ?: ""
        val taskType = intent.getStringExtra("TASK_TYPE") ?: "routine"
        val title = intent.getStringExtra("TITLE") ?: "Daily Routine Reminder"
        val message = intent.getStringExtra("MESSAGE") ?: "Time for your scheduled routine."

        Log.i(TAG, "Alarm triggered: taskId=$taskId, taskType=$taskType, title='$title'")

        // Suppress any test alarms
        if (title.contains("test", ignoreCase = true) || message.contains("test", ignoreCase = true)) {
            Log.i(TAG, "Suppressing test alarm: '$title'")
            return
        }

        // Verify task isn't already completed before sounding alarm
        if (taskId.isNotBlank()) {
            when (taskType.lowercase().trim()) {
                "routine" -> {
                    val matching = UserAccountDataStore.getRoutines().find { it.id == taskId }
                    if (matching != null && matching.isCompleted) {
                        Log.i(TAG, "Routine $taskId already completed, suppressing alarm")
                        return
                    }
                }
                "reminder", "appointment" -> {
                    val matching = UserAccountDataStore.getReminders().find { it.id == taskId }
                    if (matching != null && matching.isCompleted) {
                        Log.i(TAG, "Reminder $taskId already completed, suppressing alarm")
                        return
                    }
                }
            }
        }

        // 1. Play loud alarm ringtone
        AlarmSoundPlayer.play(context)

        // 2. Display alarm notification with action buttons
        NotificationHelper.createChannels(context)
        NotificationHelper.showAlarmNotification(
            context = context,
            taskId = taskId.ifBlank { System.currentTimeMillis().toString() },
            taskType = taskType,
            title = title,
            message = message
        )
    }
}
