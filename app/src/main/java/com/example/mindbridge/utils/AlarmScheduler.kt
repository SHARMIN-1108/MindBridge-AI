package com.example.mindbridge.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.model.CaregiverMedicationItem
import com.example.mindbridge.receiver.RoutineAlarmReceiver
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Robust Alarm Scheduler for MindBridge AI.
 * Schedules exact wake-up alarms using Android AlarmManager for:
 * - Daily Routines
 * - Reminders
 * - Medical Appointments
 * - Scheduled Medications
 *
 * Ensures precise alarm triggering, and immediate cancellation when completed.
 */
object AlarmScheduler {

    private const val TAG = "AlarmScheduler"

    /**
     * Schedules an exact alarm for a specific task.
     */
    fun scheduleTaskAlarm(
        context: Context,
        taskId: String,
        taskType: String,
        title: String,
        message: String,
        timeString: String,
        dateString: String? = null,
        repeatType: String = "None"
    ) {
        if (taskId.isBlank()) return
        if (MindBridgePrefs.isCaregiverRole()) {
            Log.d(TAG, "Skipping task alarm scheduling in caregiver role for $taskType:$taskId")
            return
        }

        try {
            val now = Calendar.getInstance()
            val triggerTime = AlarmSchedulePlanner.computeNextTriggerMillis(
                timeString = timeString,
                dateString = dateString,
                repeatType = repeatType,
                isCompleted = false,
                now = now
            )

            val requestCode = AlarmSchedulePlanner.alarmRequestCode(taskType, taskId)

            // Cancel any stale/previous PendingIntent for this task before rescheduling
            cancelPendingIntentByCode(context, requestCode)

            if (triggerTime == null) {
                Log.d(TAG, "Task '$title' ($taskType:$taskId, repeat=$repeatType) has no future trigger, skipping")
                return
            }

            scheduleExactAlarm(
                context = context,
                requestCode = requestCode,
                triggerTime = triggerTime,
                taskId = taskId,
                taskType = taskType,
                title = title,
                message = message,
                isRepeat = false
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm for '$title': ${e.message}", e)
        }
    }

    /**
     * Schedules the next 15-minute repeat alarm for an uncompleted occurrence on today's date.
     * Anchored to the original scheduled time so refreshes and acknowledgements never reset the cadence.
     */
    fun scheduleNext15MinRepeatAlarm(
        context: Context,
        taskId: String,
        taskType: String,
        title: String,
        message: String,
        timeString: String,
        dateString: String? = null,
        isCompleted: Boolean = false
    ) {
        if (taskId.isBlank() || isCompleted) return
        if (MindBridgePrefs.isCaregiverRole()) return

        try {
            val now = Calendar.getInstance()
            val nextRepeatMillis = AlarmSchedulePlanner.computeNextRepeatMillis(
                timeString = timeString,
                dateString = dateString,
                isCompleted = isCompleted,
                now = now
            )

            val repeatCode = AlarmSchedulePlanner.repeatRequestCode(taskType, taskId)
            cancelPendingIntentByCode(context, repeatCode)

            if (nextRepeatMillis == null) {
                return
            }

            scheduleExactAlarm(
                context = context,
                requestCode = repeatCode,
                triggerTime = nextRepeatMillis,
                taskId = taskId,
                taskType = taskType,
                title = title,
                message = message,
                isRepeat = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule 15-min repeat alarm for '$title': ${e.message}", e)
        }
    }

    private fun scheduleExactAlarm(
        context: Context,
        requestCode: Int,
        triggerTime: Long,
        taskId: String,
        taskType: String,
        title: String,
        message: String,
        isRepeat: Boolean
    ) {
        val delayMillis = triggerTime - System.currentTimeMillis()
        val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
            putExtra("TASK_ID", taskId)
            putExtra("TASK_TYPE", taskType)
            putExtra("TITLE", title)
            putExtra("MESSAGE", message)
            putExtra("REQUEST_CODE", requestCode)
            putExtra("IS_REPEAT_ALERT", isRepeat)
            if (isRepeat) {
                putExtra("REPEAT_SLOT_MILLIS", triggerTime)
            }
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Create showIntent for setAlarmClock (wakes up to the exact relevant screen)
        val showIntent = Intent(context, com.example.mindbridge.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_target_screen", if (taskType == "routine") "SCHEDULE" else "REMINDERS")
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            requestCode + 100000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        var scheduledSuccessfully = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent),
                    pendingIntent
                )
                scheduledSuccessfully = true
                Log.i(TAG, "Exact alarm clock set (repeat=$isRepeat) for '$title' ($taskType:$taskId) at ${java.util.Date(triggerTime)}")
            } catch (e: Exception) {
                Log.w(TAG, "setAlarmClock exception: ${e.message}, falling back to setExactAndAllowWhileIdle")
            }
        }

        if (!scheduledSuccessfully) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                    scheduledSuccessfully = true
                } catch (se: SecurityException) {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                }
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        }

        Log.i(TAG, "Exact alarm scheduled (repeat=$isRepeat) for '$title' ($taskType:$taskId) at ${java.util.Date(triggerTime)} (in ${delayMillis / 1000}s)")
    }

    private fun cancelPendingIntentByCode(context: Context, requestCode: Int) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, RoutineAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (_: Throwable) {}
    }

    /**
     * Cancels an active or pending alarm for a task and silences any active ringing.
     */
    fun cancelTaskAlarm(context: Context, taskId: String, taskType: String) {
        if (taskId.isBlank()) return
        if (MindBridgePrefs.isCaregiverRole()) {
            Log.d(TAG, "Skipping task alarm scheduling in caregiver role for $taskType:$taskId")
            return
        }

        try {
            val requestCode = AlarmSchedulePlanner.alarmRequestCode(taskType, taskId)
            val repeatCode = AlarmSchedulePlanner.repeatRequestCode(taskType, taskId)
            cancelPendingIntentByCode(context, requestCode)
            cancelPendingIntentByCode(context, repeatCode)
            cancelPendingIntentByCode(context, taskId.hashCode())
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelling alarm for $taskType:$taskId: ${e.message}")
        }

        // Immediately silence any active ringtone
        AlarmSoundPlayer.stop()

        // Cancel notification from status bar
        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.cancel("$taskType:$taskId".hashCode())
            notificationManager.cancel(taskId.hashCode())
            val intId = taskId.toIntOrNull()
            if (intId != null) {
                notificationManager.cancel(intId)
            }
        } catch (_: Throwable) {}
    }

    /**
     * Synchronizes and reschedules exact alarms for all uncompleted daily tasks.
     */
    fun syncAllTaskAlarms(context: Context) {
        if (MindBridgePrefs.isCaregiverRole()) {
            Log.d(TAG, "Skipping syncAllTaskAlarms in caregiver role (patient-only alarms)")
            return
        }
        try {
            val routines = UserAccountDataStore.getRoutines()
            for (r in routines) {
                if (r.title.contains("test", ignoreCase = true)) {
                    cancelTaskAlarm(context, r.id, "routine")
                    continue
                }
                if (!r.isCompleted) {
                    scheduleTaskAlarm(
                        context = context,
                        taskId = r.id,
                        taskType = "routine",
                        title = "Daily Routine: ${r.title}",
                        message = "Time for your scheduled routine: ${r.title}",
                        timeString = r.time,
                        dateString = "Today",
                        repeatType = "Daily"
                    )
                } else {
                    cancelTaskAlarm(context, r.id, "routine")
                }
            }

            val reminders = UserAccountDataStore.getReminders()
            for (rem in reminders) {
                if (rem.title.contains("test", ignoreCase = true)) {
                    cancelTaskAlarm(context, rem.id, "reminder")
                    cancelTaskAlarm(context, rem.id, "appointment")
                    continue
                }
                if (!rem.isCompleted) {
                    val isAppt = rem.title.contains("appointment", ignoreCase = true) ||
                            rem.title.contains("doctor", ignoreCase = true) ||
                            rem.title.contains("clinic", ignoreCase = true) ||
                            rem.title.contains("checkup", ignoreCase = true) ||
                            rem.title.contains("therapy", ignoreCase = true) ||
                            rem.title.contains("hospital", ignoreCase = true)

                    val type = if (isAppt) "appointment" else "reminder"
                    val otherType = if (isAppt) "reminder" else "appointment"
                    val titlePrefix = if (isAppt) "🩺 Appointment" else "⏰ Reminder"

                    // Ensure no duplicate alarm under the opposite type if title was edited
                    cancelPendingIntentByCode(context, AlarmSchedulePlanner.alarmRequestCode(otherType, rem.id))
                    cancelPendingIntentByCode(context, AlarmSchedulePlanner.repeatRequestCode(otherType, rem.id))

                    scheduleTaskAlarm(
                        context = context,
                        taskId = rem.id,
                        taskType = type,
                        title = "$titlePrefix: ${rem.title}",
                        message = "Time for your scheduled $type: ${rem.title}",
                        timeString = rem.timeOrDate,
                        dateString = if (rem.isToday) "Today" else null,
                        repeatType = rem.repeatType
                    )

                    if (rem.isToday) {
                        scheduleNext15MinRepeatAlarm(
                            context = context,
                            taskId = rem.id,
                            taskType = type,
                            title = "$titlePrefix: ${rem.title}",
                            message = "Reminder still pending: ${rem.title}",
                            timeString = rem.timeOrDate,
                            dateString = "Today",
                            isCompleted = false
                        )
                    } else {
                        cancelPendingIntentByCode(context, AlarmSchedulePlanner.repeatRequestCode(type, rem.id))
                    }
                } else {
                    cancelTaskAlarm(context, rem.id, "reminder")
                    cancelTaskAlarm(context, rem.id, "appointment")
                }
            }

            // Also synchronize medication alarms from local storage
            try {
                val medJson = MindBridgePrefs.getLocalMedicationsJson()
                if (!medJson.isNullOrBlank()) {
                    val medType = object : TypeToken<List<CaregiverMedicationItem>>() {}.type
                    val meds: List<CaregiverMedicationItem> = Gson().fromJson(medJson, medType) ?: emptyList()
                    for (med in meds) {
                        val scheduleTime = med.scheduleTime
                        if (!med.isTakenToday && !scheduleTime.isNullOrBlank()) {
                            scheduleTaskAlarm(
                                context = context,
                                taskId = med.id,
                                taskType = "medication",
                                title = "💊 Medication Due: ${med.name}",
                                message = "Time for your prescribed medication: ${med.name} (${med.dosage ?: "As prescribed"})",
                                timeString = scheduleTime
                            )
                        } else if (med.isTakenToday) {
                            cancelTaskAlarm(context, med.id, "medication")
                        }
                    }
                }
            } catch (_: Throwable) {}

            Log.i(TAG, "syncAllTaskAlarms completed: checked ${routines.size} routines, ${reminders.size} reminders")
        } catch (e: Exception) {
            Log.e(TAG, "syncAllTaskAlarms failed: ${e.message}", e)
        }
    }

    /**
     * Parses combined time and optional date into a Calendar object.
     */
    fun parseDateTime(timeStr: String, dateStr: String?): Calendar? {
        return ReminderTimeUtils.parseDateTime(timeStr, dateStr)
    }

    // Backward-compatibility wrappers
    fun scheduleNotification(context: Context, title: String, message: String, delayMillis: Long = 10_000L) {
        val triggerTime = System.currentTimeMillis() + delayMillis
        val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
            putExtra("TITLE", title)
            putExtra("MESSAGE", message)
            putExtra("TASK_ID", title.hashCode().toString())
            putExtra("TASK_TYPE", "routine")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            title.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerTime, pendingIntent), pendingIntent)
        } catch (_: Throwable) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            } catch (_: Throwable) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        }
    }

    fun scheduleRoutineNotification(context: Context, title: String, timeString: String) {
        scheduleTaskAlarm(
            context = context,
            taskId = title.hashCode().toString(),
            taskType = "routine",
            title = "Daily Routine: $title",
            message = "Time for: $title",
            timeString = timeString
        )
    }
}
