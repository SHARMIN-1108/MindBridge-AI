package com.example.mindbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.ReminderRepository
import com.example.mindbridge.service.AlarmNotificationSyncManager
import com.example.mindbridge.utils.AlarmScheduler
import com.example.mindbridge.utils.AlarmSoundPlayer
import com.example.mindbridge.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
        val isRepeatAlert = intent.getBooleanExtra("IS_REPEAT_ALERT", false)
        val repeatSlotMillis = intent.getLongExtra("REPEAT_SLOT_MILLIS", 0L)

        Log.i(TAG, "Alarm triggered: taskId=$taskId, taskType=$taskType, repeat=$isRepeatAlert, title='$title'")

        if (MindBridgePrefs.isCaregiverRole()) {
            Log.i(TAG, "Suppressing patient task alarm in caregiver role: '$title'")
            return
        }

        // Suppress any test alarms
        if (title.contains("test", ignoreCase = true) || message.contains("test", ignoreCase = true)) {
            Log.i(TAG, "Suppressing test alarm: '$title'")
            return
        }

        val normalizedType = taskType.lowercase().trim()
        if ((normalizedType == "reminder" || normalizedType == "appointment") && taskId.isNotBlank()) {
            val localMatching = UserAccountDataStore.getReminders().find { it.id == taskId }
            if (localMatching != null && localMatching.isCompleted) {
                Log.i(TAG, "Reminder $taskId already completed locally, cancelling alarms and suppressing")
                AlarmScheduler.cancelTaskAlarm(context, taskId, "reminder")
                AlarmScheduler.cancelTaskAlarm(context, taskId, "appointment")
                return
            }

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val serverReminders = try {
                        ReminderRepository().getReminders().getOrNull()
                    } catch (e: Exception) {
                        Log.w(TAG, "Offline or failed authoritative check for $taskId, using local cache: ${e.message}")
                        null
                    }

                    val latestLocal = UserAccountDataStore.getReminders().find { it.id == taskId }
                    if (latestLocal != null && latestLocal.isCompleted) {
                        Log.i(TAG, "Reminder $taskId completed locally (offline safe), cancelling alarms")
                        AlarmScheduler.cancelTaskAlarm(context, taskId, "reminder")
                        AlarmScheduler.cancelTaskAlarm(context, taskId, "appointment")
                        return@launch
                    }

                    val serverMatching = if (serverReminders != null && serverReminders.isNotEmpty()) {
                        val found = serverReminders.find { it.id == taskId }
                        if (found == null) {
                            Log.i(TAG, "Reminder $taskId deleted/cancelled on server, cancelling alarms")
                            AlarmScheduler.cancelTaskAlarm(context, taskId, "reminder")
                            AlarmScheduler.cancelTaskAlarm(context, taskId, "appointment")
                            return@launch
                        }
                        if (found.isCompleted) {
                            Log.i(TAG, "Reminder $taskId confirmed Completed on server, cancelling alarms")
                            AlarmScheduler.cancelTaskAlarm(context, taskId, "reminder")
                            AlarmScheduler.cancelTaskAlarm(context, taskId, "appointment")
                            return@launch
                        }
                        found
                    } else null

                    val activeReminder = serverMatching ?: latestLocal

                    if (isRepeatAlert) {
                        val prefs = context.getSharedPreferences("mindbridge_repeat_dedup", Context.MODE_PRIVATE)
                        val slotKey = "last_slot_${normalizedType}_$taskId"
                        if (repeatSlotMillis > 0L && prefs.getLong(slotKey, 0L) == repeatSlotMillis) {
                            Log.i(TAG, "Repeat slot $repeatSlotMillis already fired for $taskType:$taskId, suppressing duplicate")
                            return@launch
                        }
                        if (repeatSlotMillis > 0L) {
                            prefs.edit().putLong(slotKey, repeatSlotMillis).apply()
                        }
                    } else {
                        if (AlarmNotificationSyncManager.hasOccurrenceTriggeredToday(context, taskType, taskId)) {
                            Log.i(TAG, "Initial occurrence already triggered today for $taskType:$taskId, ensuring repeat alarm only")
                            if (activeReminder != null && !activeReminder.isCompleted && activeReminder.isToday) {
                                AlarmScheduler.scheduleNext15MinRepeatAlarm(
                                    context = context,
                                    taskId = taskId,
                                    taskType = taskType,
                                    title = title,
                                    message = "Reminder still pending: ${activeReminder.title}",
                                    timeString = activeReminder.timeOrDate,
                                    dateString = "Today",
                                    isCompleted = false
                                )
                            }
                            return@launch
                        }
                        AlarmNotificationSyncManager.markOccurrenceTriggeredToday(context, taskType, taskId)
                    }

                    AlarmSoundPlayer.play(context)
                    NotificationHelper.createChannels(context)
                    NotificationHelper.showAlarmNotification(
                        context = context,
                        taskId = taskId,
                        taskType = taskType,
                        title = title,
                        message = message
                    )

                    if (activeReminder != null && !activeReminder.isCompleted && activeReminder.isToday) {
                        AlarmScheduler.scheduleNext15MinRepeatAlarm(
                            context = context,
                            taskId = taskId,
                            taskType = taskType,
                            title = title,
                            message = "Reminder still pending: ${activeReminder.title}",
                            timeString = activeReminder.timeOrDate,
                            dateString = "Today",
                            isCompleted = false
                        )
                    }
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        // Prevent duplicate notification for the same scheduled occurrence on the same day (routines/meds)
        if (taskId.isNotBlank()) {
            if (AlarmNotificationSyncManager.hasOccurrenceTriggeredToday(context, taskType, taskId)) {
                Log.i(TAG, "Occurrence already triggered today for $taskType:$taskId, suppressing duplicate")
                return
            }
        }

        // Verify task isn't already completed before sounding alarm
        if (taskId.isNotBlank()) {
            when (normalizedType) {
                "routine" -> {
                    val matching = UserAccountDataStore.getRoutines().find { it.id == taskId }
                    if (matching != null && matching.isCompleted) {
                        Log.i(TAG, "Routine $taskId already completed, suppressing alarm")
                        return
                    }
                }
            }
        }

        if (taskId.isNotBlank()) {
            AlarmNotificationSyncManager.markOccurrenceTriggeredToday(context, taskType, taskId)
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
