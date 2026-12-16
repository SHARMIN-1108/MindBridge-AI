package com.example.mindbridge.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.NotificationRepository
import com.example.mindbridge.receiver.AlarmSyncReceiver
import com.example.mindbridge.utils.NotificationHelper
import kotlinx.coroutines.*

/**
 * Manages alarm-style repeating notification synchronisation and delivery across
 * foreground, background, app closure, and device restart.
 */
object AlarmNotificationSyncManager {

    private const val TAG = "AlarmSyncManager"
    private const val PREFS_ALARM_SYNC = "mindbridge_alarm_sync_prefs"
    private const val KEY_SHOWN_IDS = "key_shown_notification_ids"
    private const val KEY_SHOWN_OCCURRENCES = "key_shown_occurrence_keys"
    private const val SYNC_INTERVAL_MS = 20_000L // 20s foreground poll

    private var foregroundSyncJob: Job? = null

    /**
     * Retrieves the set of notification IDs that have already been presented on this device.
     */
    private fun getShownNotificationIds(context: Context): MutableSet<String> {
        val sp = context.getSharedPreferences(PREFS_ALARM_SYNC, Context.MODE_PRIVATE)
        return sp.getStringSet(KEY_SHOWN_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    fun hasOccurrenceTriggeredToday(context: Context, taskType: String, taskId: String): Boolean {
        val key = com.example.mindbridge.utils.AlarmSchedulePlanner.occurrenceDedupKey(taskType, taskId)
        val sp = context.getSharedPreferences(PREFS_ALARM_SYNC, Context.MODE_PRIVATE)
        val set = sp.getStringSet(KEY_SHOWN_OCCURRENCES, emptySet()) ?: emptySet()
        return set.contains(key)
    }

    fun markOccurrenceTriggeredToday(context: Context, taskType: String, taskId: String) {
        val key = com.example.mindbridge.utils.AlarmSchedulePlanner.occurrenceDedupKey(taskType, taskId)
        val sp = context.getSharedPreferences(PREFS_ALARM_SYNC, Context.MODE_PRIVATE)
        val existing = sp.getStringSet(KEY_SHOWN_OCCURRENCES, emptySet())?.toMutableSet() ?: mutableSetOf()
        existing.add(key)
        if (existing.size > 200) {
            sp.edit().putStringSet(KEY_SHOWN_OCCURRENCES, existing.toList().takeLast(150).toSet()).apply()
        } else {
            sp.edit().putStringSet(KEY_SHOWN_OCCURRENCES, existing).apply()
        }
    }

    /**
     * Marks a notification ID as presented so it is never displayed twice.
     */
    private fun markNotificationShown(context: Context, id: Int) {
        val sp = context.getSharedPreferences(PREFS_ALARM_SYNC, Context.MODE_PRIVATE)
        val shown = getShownNotificationIds(context)
        shown.add(id.toString())
        // Keep the set bounded to the last 200 IDs
        if (shown.size > 200) {
            val trimmed = shown.toList().takeLast(150).toSet()
            sp.edit().putStringSet(KEY_SHOWN_IDS, trimmed).apply()
        } else {
            sp.edit().putStringSet(KEY_SHOWN_IDS, shown).apply()
        }
    }

    /**
     * Queries the backend for unread notifications and triggers alarm-style notifications
     * for any newly due or repeating task alarms.
     */
    suspend fun syncAndShowDueAlarms(context: Context): Int = withContext(Dispatchers.IO) {
        if (!MindBridgePrefs.isLoggedIn() || MindBridgePrefs.isCaregiverRole()) {
            return@withContext 0
        }

        try {
            NotificationHelper.createChannels(context)
            val result = NotificationRepository.getDueAlarms()
            if (result.isSuccess) {
                val notifications = result.getOrNull()?.notifications ?: emptyList()
                val shownIds = getShownNotificationIds(context)
                var newCount = 0

                for (n in notifications) {
                    val idStr = n.id.toString()
                    val refType = n.referenceType?.lowercase()?.trim()
                    val refId = n.referenceId
                    val isTaskAlarm = refType in listOf("routine", "reminder", "appointment", "medication") && refId != null && refId > 0
                    val isTest = n.title.contains("test", ignoreCase = true) || n.message.contains("test", ignoreCase = true)

                    val alreadyTriggeredToday = isTaskAlarm && refId != null &&
                        hasOccurrenceTriggeredToday(context, refType ?: "reminder", refId.toString())

                    if (!n.isRead && !shownIds.contains(idStr) && isTaskAlarm && !isTest && !alreadyTriggeredToday) {
                        Log.i(TAG, "Displaying alarm notification ID ${n.id}: ${n.title}")
                        NotificationHelper.showNotification(
                            context = context,
                            notificationId = n.id,
                            title = n.title,
                            message = n.message,
                            type = n.type,
                            referenceId = n.referenceId,
                            referenceType = n.referenceType
                        )
                        markNotificationShown(context, n.id)
                        if (refId != null) {
                            markOccurrenceTriggeredToday(context, refType ?: "reminder", refId.toString())
                        }
                        newCount++
                    } else if (!isTaskAlarm || isTest || alreadyTriggeredToday) {
                        markNotificationShown(context, n.id)
                    }
                }
                return@withContext newCount
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error synchronising due alarms: ${e.message}")
        }
        return@withContext 0
    }

    /**
     * Starts continuous fast polling while the application is active in the foreground.
     */
    fun startForegroundSync(context: Context, scope: CoroutineScope) {
        foregroundSyncJob?.cancel()
        foregroundSyncJob = scope.launch(Dispatchers.IO) {
            NotificationHelper.createChannels(context)
            while (isActive) {
                syncAndShowDueAlarms(context)
                delay(SYNC_INTERVAL_MS)
            }
        }
        scheduleNextCheck(context)
    }

    /**
     * Cancels the foreground polling loop when the app goes into the background.
     */
    fun stopForegroundSync() {
        foregroundSyncJob?.cancel()
        foregroundSyncJob = null
    }

    /**
     * Schedules the next background check with AlarmManager, ensuring checks continue
     * even when the application is closed or device enters doze.
     */
    fun scheduleNextCheck(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmSyncReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            9001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = SystemClock.elapsedRealtime() + 60_000L // 1 minute from now

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } catch (_: Throwable) {}
    }
}
