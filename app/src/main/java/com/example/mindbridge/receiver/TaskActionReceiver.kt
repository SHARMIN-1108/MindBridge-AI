package com.example.mindbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.RecordDoseRequest
import com.example.mindbridge.data.repository.ReminderRepository
import com.example.mindbridge.data.repository.ScheduleRepository
import com.example.mindbridge.utils.AlarmScheduler
import com.example.mindbridge.utils.AlarmSoundPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles actions from Alarm notifications:
 * - ACTION_COMPLETE_TASK: Stops alarm, cancels notification, marks task completed in DB, updates caregiver.
 * - ACTION_DISMISS_ALARM: Stops alarm sound and dismisses notification.
 */
class TaskActionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "TaskActionReceiver"
        const val ACTION_COMPLETE_TASK = "com.example.mindbridge.ACTION_COMPLETE_TASK"
        const val ACTION_DISMISS_ALARM = "com.example.mindbridge.ACTION_DISMISS_ALARM"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TYPE = "extra_task_type"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: ""
        val taskType = intent.getStringExtra(EXTRA_TASK_TYPE) ?: "routine"

        Log.i(TAG, "Received action: $action, taskId=$taskId, taskType=$taskType, notifId=$notifId")

        // 1. Immediately silence alarm ringtone
        AlarmSoundPlayer.stop()

        // 2. Dismiss notification from status bar
        if (notifId != 0) {
            try {
                NotificationManagerCompat.from(context).cancel(notifId)
            } catch (_: Throwable) {}
        }

        // 3. Only cancel future/repeat alarms when the user explicitly marks the task completed.
        // Dismissing a reminder alert ("ACTION_DISMISS_ALARM") only silences/dismisses the current alert
        // so 15-minute repeat alerts continue until Completed.
        if (action == ACTION_COMPLETE_TASK && taskId.isNotBlank()) {
            AlarmScheduler.cancelTaskAlarm(context, taskId, taskType)
            if (taskType.equals("reminder", ignoreCase = true) || taskType.equals("appointment", ignoreCase = true)) {
                AlarmScheduler.cancelTaskAlarm(context, taskId, "reminder")
                AlarmScheduler.cancelTaskAlarm(context, taskId, "appointment")
            }
        }

        // 4. If Mark Complete action, update backend and local storage
        if (action == ACTION_COMPLETE_TASK && taskId.isNotBlank()) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    when (taskType.lowercase().trim()) {
                        "routine" -> {
                            ScheduleRepository.toggleRoutine(taskId)
                            // Update local cache
                            val routines = UserAccountDataStore.getRoutines().map {
                                if (it.id == taskId) it.copy(isCompleted = true) else it
                            }
                            UserAccountDataStore.saveRoutines(routines)
                            Log.i(TAG, "Routine $taskId marked completed via notification action")
                        }
                        "reminder", "appointment" -> {
                            val reminders = UserAccountDataStore.getReminders().map {
                                if (it.id == taskId) it.copy(
                                    isCompleted = true,
                                    status = "Completed",
                                    detailedStatus = "Completed"
                                ) else it
                            }
                            UserAccountDataStore.saveReminders(reminders)
                            ReminderRepository().toggleReminder(taskId, desiredCompleted = true)
                            Log.i(TAG, "Reminder $taskId marked completed via notification action")
                        }
                        "medication" -> {
                            try {
                                ApiClient.apiService.recordMedicationDose(RecordDoseRequest(id = taskId, action = "take"))
                                Log.i(TAG, "Medication $taskId marked dose taken via notification action")
                            } catch (e: Exception) {
                                Log.w(TAG, "Failed to record dose via API: ${e.message}")
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error executing task completion: ${e.message}", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
