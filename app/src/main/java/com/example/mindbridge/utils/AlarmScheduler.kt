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
        dateString: String? = null
    ) {
        if (taskId.isBlank()) return

        try {
            val targetCal = parseDateTime(timeString, dateString) ?: run {
                Log.w(TAG, "Could not parse date/time: time='$timeString', date='$dateString'")
                return
            }

            val now = Calendar.getInstance()
            var delayMillis = targetCal.timeInMillis - now.timeInMillis

            // If it's a daily recurring task (no specific date or 'today') and the time has already passed today,
            // schedule it for tomorrow at this time instead of skipping it.
            if (delayMillis <= 0 && (dateString.isNullOrBlank() || dateString.equals("today", ignoreCase = true))) {
                targetCal.add(Calendar.DAY_OF_YEAR, 1)
                delayMillis = targetCal.timeInMillis - now.timeInMillis
            }

            // If the time is still in the past (e.g. past specific date), do not schedule
            if (delayMillis <= 0) {
                Log.d(TAG, "Task '$title' ($taskId) scheduled time is in the past ($delayMillis ms), skipping")
                return
            }

            val requestCode = "$taskType:$taskId".hashCode()
            val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
                putExtra("TASK_ID", taskId)
                putExtra("TASK_TYPE", taskType)
                putExtra("TITLE", title)
                putExtra("MESSAGE", message)
                putExtra("REQUEST_CODE", requestCode)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerTime = targetCal.timeInMillis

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
                    // setAlarmClock is the most reliable, exact wake-up method in Android.
                    // It bypasses Doze mode and App Standby, firing to the exact second.
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent),
                        pendingIntent
                    )
                    scheduledSuccessfully = true
                    Log.i(TAG, "Exact alarm clock set for '$title' ($taskType:$taskId) at ${targetCal.time}")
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

            Log.i(TAG, "Exact alarm scheduled for '$title' ($taskType:$taskId) at ${targetCal.time} (in ${delayMillis / 1000}s)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm for '$title': ${e.message}", e)
        }
    }

    /**
     * Cancels an active or pending alarm for a task and silences any active ringing.
     */
    fun cancelTaskAlarm(context: Context, taskId: String, taskType: String) {
        if (taskId.isBlank()) return

        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val requestCode = "$taskType:$taskId".hashCode()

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
                Log.i(TAG, "PendingIntent cancelled for $taskType:$taskId (code=$requestCode)")
            }

            // Also cancel direct hashCode variant
            val directCode = taskId.hashCode()
            val directPending = PendingIntent.getBroadcast(
                context,
                directCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (directPending != null) {
                alarmManager.cancel(directPending)
                directPending.cancel()
            }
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
                        timeString = r.time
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
                if (!rem.isCompleted && rem.isToday) {
                    val isAppt = rem.title.contains("appointment", ignoreCase = true) ||
                            rem.title.contains("doctor", ignoreCase = true) ||
                            rem.title.contains("clinic", ignoreCase = true) ||
                            rem.title.contains("checkup", ignoreCase = true) ||
                            rem.title.contains("therapy", ignoreCase = true) ||
                            rem.title.contains("hospital", ignoreCase = true)

                    val type = if (isAppt) "appointment" else "reminder"
                    val titlePrefix = if (isAppt) "🩺 Appointment" else "⏰ Reminder"

                    scheduleTaskAlarm(
                        context = context,
                        taskId = rem.id,
                        taskType = type,
                        title = "$titlePrefix: ${rem.title}",
                        message = "Time for your scheduled $type: ${rem.title}",
                        timeString = rem.timeOrDate
                    )
                } else if (rem.isCompleted) {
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
        val timeCal = parseTimeString(timeStr) ?: return null
        val target = Calendar.getInstance()

        if (!dateStr.isNullOrBlank() &&
            !dateStr.equals("today", ignoreCase = true) &&
            !dateStr.equals("upcoming", ignoreCase = true)) {
            val parsedDate = parseDateString(dateStr)
            if (parsedDate != null) {
                target.set(Calendar.YEAR, parsedDate.get(Calendar.YEAR))
                target.set(Calendar.MONTH, parsedDate.get(Calendar.MONTH))
                target.set(Calendar.DAY_OF_MONTH, parsedDate.get(Calendar.DAY_OF_MONTH))
            }
        }

        target.set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY))
        target.set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE))
        target.set(Calendar.SECOND, 0)
        target.set(Calendar.MILLISECOND, 0)

        return target
    }

    private fun parseTimeString(timeStr: String): Calendar? {
        val patternRegex = Regex("""(\d{1,2}:\d{2}(?::\d{2})?\s*(?:AM|PM|am|pm)?)""")
        val match = patternRegex.find(timeStr)
        val clean = match?.value?.trim() ?: run {
            var s = timeStr.trim()
            val dashIdx = s.indexOfAny(charArrayOf('-', '·'))
            if (dashIdx != -1) s.substring(0, dashIdx).trim() else s
        }

        val formats = listOf(
            "h:mm a", "hh:mm a", "h:mma", "hh:mma",
            "H:mm", "HH:mm", "HH:mm:ss"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                val date = sdf.parse(clean)
                if (date != null) {
                    val cal = Calendar.getInstance()
                    cal.time = date
                    return cal
                }
            } catch (_: Throwable) {}
        }
        return null
    }

    private fun parseDateString(dateStr: String): Calendar? {
        val formats = listOf(
            "yyyy-MM-dd",
            "EEE, d MMM yyyy",
            "d MMM yyyy",
            "MM/dd/yyyy",
            "dd/MM/yyyy"
        )
        val clean = dateStr.trim()
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                val date = sdf.parse(clean)
                if (date != null) {
                    val cal = Calendar.getInstance()
                    cal.time = date
                    return cal
                }
            } catch (_: Throwable) {}
        }
        return null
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
