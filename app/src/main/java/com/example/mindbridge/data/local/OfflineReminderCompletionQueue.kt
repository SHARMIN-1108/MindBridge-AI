package com.example.mindbridge.data.local

import com.example.mindbridge.ui.reminders.ReminderItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PendingReminderCompletion(
    val reminderId: String,
    val desiredCompleted: Boolean,
    val patientId: Int? = null,
    val queuedAtMillis: Long = System.currentTimeMillis(),
    val queuedDateStr: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(queuedAtMillis))
)

/**
 * Durable offline completion queue for reminder status changes.
 * Ensures offline completions are preserved across refreshes and reconciled
 * with the server once connectivity returns, without silently reverting to Pending.
 */
object OfflineReminderCompletionQueue {

    private val gson = Gson()
    private val lock = Any()

    fun getAll(): List<PendingReminderCompletion> = synchronized(lock) {
        val raw = MindBridgePrefs.getPendingReminderCompletionsJson() ?: return emptyList()
        return try {
            val type = object : TypeToken<List<PendingReminderCompletion>>() {}.type
            gson.fromJson<List<PendingReminderCompletion>>(raw, type) ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveAll(items: List<PendingReminderCompletion>) {
        if (items.isEmpty()) {
            MindBridgePrefs.savePendingReminderCompletionsJson(null)
        } else {
            MindBridgePrefs.savePendingReminderCompletionsJson(gson.toJson(items))
        }
    }

    fun enqueue(reminderId: String, desiredCompleted: Boolean, patientId: Int? = null) = synchronized(lock) {
        if (reminderId.isBlank()) return
        val current = getAll().filterNot { it.reminderId == reminderId && it.patientId == patientId }
        saveAll(current + PendingReminderCompletion(reminderId, desiredCompleted, patientId))
    }

    fun remove(reminderId: String, patientId: Int? = null) = synchronized(lock) {
        val updated = getAll().filterNot {
            it.reminderId == reminderId && (patientId == null || it.patientId == patientId || it.patientId == null)
        }
        saveAll(updated)
    }

    fun clear() = synchronized(lock) {
        MindBridgePrefs.savePendingReminderCompletionsJson(null)
    }

    /**
     * Reconciles server reminders with any queued local completions.
     * - If the server item already matches desiredCompleted, removes the queue entry.
     * - If the server item differs, invokes [pushToggleToServer]; if that succeeds with the desired state,
     *   removes the queue entry; if it fails, keeps the queue entry and preserves the local desired state
     *   so an unconfirmed offline completion is never silently overwritten with Pending.
     */
    suspend fun reconcileWithServer(
        serverList: List<ReminderItem>,
        targetPatientId: Int?,
        pushToggleToServer: suspend (PendingReminderCompletion) -> Boolean?
    ): List<ReminderItem> {
        val queued = getAll()
        if (queued.isEmpty()) return serverList

        val serverById = serverList.associateBy { it.id }
        val overrides = mutableMapOf<String, Boolean>()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        for (entry in queued) {
            val matchesScope = (entry.patientId == targetPatientId) || (entry.patientId == null)
            if (!matchesScope) continue

            val serverItem = serverById[entry.reminderId]
            if (serverItem == null) {
                // Reminder deleted/cancelled on server
                remove(entry.reminderId, entry.patientId)
                continue
            }

            val entryDate = entry.queuedDateStr.ifBlank {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(entry.queuedAtMillis))
            }
            val isRecurring = serverItem.repeatType.equals("Daily", ignoreCase = true) ||
                serverItem.repeatType.equals("Weekly", ignoreCase = true)
            if (isRecurring && entryDate != todayStr) {
                // Do NOT replay a previous day's offline completion onto today's new occurrence
                remove(entry.reminderId, entry.patientId)
                continue
            }

            if (serverItem.isCompleted == entry.desiredCompleted) {
                // Already synced on server
                remove(entry.reminderId, entry.patientId)
                continue
            }

            val pushedState = try {
                pushToggleToServer(entry)
            } catch (_: Throwable) {
                null
            }

            if (pushedState == entry.desiredCompleted) {
                remove(entry.reminderId, entry.patientId)
                overrides[entry.reminderId] = entry.desiredCompleted
            } else {
                // Keep queued and preserve local unconfirmed state
                overrides[entry.reminderId] = entry.desiredCompleted
            }
        }

        if (overrides.isEmpty()) return serverList

        return serverList.map { item ->
            val desired = overrides[item.id]
            if (desired == null) {
                item
            } else {
                item.copy(
                    isCompleted = desired,
                    status = if (desired) "Completed" else "To do",
                    detailedStatus = if (desired) "Completed" else "To do"
                )
            }
        }
    }
}
