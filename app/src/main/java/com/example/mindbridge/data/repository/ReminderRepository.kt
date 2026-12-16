package com.example.mindbridge.data.repository

import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.OfflineReminderCompletionQueue
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.ApiService
import com.example.mindbridge.data.network.model.*
import com.example.mindbridge.ui.reminders.ReminderItem
import com.example.mindbridge.utils.ReminderTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for managing reminders synced with the PHP MySQL backend.
 * Requires backend persistence confirmation before updating local cache.
 */
class ReminderRepository(
    private val apiService: ApiService = ApiClient.apiService
) {

    private fun resolvePatientId(explicitId: Int?): Int? {
        if (explicitId != null) return explicitId
        return if (MindBridgePrefs.isCaregiverRole()) {
            MindBridgePrefs.getActivePatientId()
        } else null
    }

    suspend fun getReminders(patientId: Int? = null): Result<List<ReminderItem>> = withContext(Dispatchers.IO) {
        val targetPatientId = resolvePatientId(patientId)
        try {
            val response = apiService.getReminders(targetPatientId)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    val serverList = body.reminders.map { api ->
                        val effectiveCompleted = ReminderTimeUtils.resolveEffectiveCompletion(
                            rawIsCompleted = api.isCompleted,
                            status = api.status,
                            detailedStatus = api.detailedStatus,
                            repeatType = api.repeatType,
                            completedAt = api.completedAt
                        )
                        val normalizedStatus = if (effectiveCompleted) {
                            api.status?.takeIf { it.isNotBlank() } ?: "Completed"
                        } else {
                            if (api.status.equals("Completed", ignoreCase = true)) "To do"
                            else (api.status ?: "To do")
                        }
                        ReminderItem(
                            id = api.id,
                            title = api.title,
                            timeOrDate = api.timeOrDate ?: "10:00 AM - To do",
                            status = normalizedStatus,
                            isCompleted = effectiveCompleted,
                            isToday = api.isToday,
                            repeatType = api.repeatType ?: "None",
                            category = api.category ?: (if (api.isToday) "today" else "upcoming"),
                            detailedStatus = if (effectiveCompleted) "Completed" else (api.detailedStatus?.takeIf { !it.equals("Completed", ignoreCase = true) } ?: "To do"),
                            acknowledgedAt = api.acknowledgedAt
                        )
                    }
                    // Reconcile any queued offline completions before saving/returning
                    val reconciledList = OfflineReminderCompletionQueue.reconcileWithServer(
                        serverList = serverList,
                        targetPatientId = targetPatientId
                    ) { pending ->
                        val toggleResp = apiService.toggleReminder(
                            ToggleReminderRequest(
                                id = pending.reminderId,
                                patientId = pending.patientId ?: targetPatientId
                            )
                        )
                        if (toggleResp.isSuccessful && toggleResp.body()?.success == true) {
                            toggleResp.body()!!.isCompleted
                        } else {
                            null
                        }
                    }
                    // Server + reconciled pending completions are authoritative
                    UserAccountDataStore.saveReminders(reconciledList)
                    return@withContext Result.success(reconciledList)
                } else {
                    val errorMsg = body.message?.takeIf { it.isNotBlank() } ?: "Server returned unsuccessful response"
                    return@withContext Result.failure(Exception(errorMsg))
                }
            }
            val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                ?: "HTTP ${response.code()}: Unable to load reminders from server"
            return@withContext Result.failure(Exception(errorMsg))
        } catch (e: Exception) {
            Log.w("ReminderRepository", "Failed to fetch reminders from server: ${e.message}")
            return@withContext Result.failure(e)
        }
    }

    suspend fun addReminder(
        title: String,
        time: String,
        date: String = "Today",
        isToday: Boolean = true,
        repeatType: String = "None",
        patientId: Int? = null
    ): Result<ReminderItem> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val isTodayItem = isToday || repeatType.equals("Daily", ignoreCase = true)
        val timeNote = if (isTodayItem) "$time - To do" else "Upcoming · $time"
        val targetPatientId = resolvePatientId(patientId)
        val traceId = "rem_${System.currentTimeMillis()}"
        Log.i("ReminderTrace", "[$traceId] addReminder() start endpoint=reminders/add_reminder.php targetPatientId=$targetPatientId isToday=$isToday repeat=$repeatType")

        try {
            val request = AddReminderRequest(
                title = cleanTitle,
                time = time,
                date = date,
                isToday = isToday,
                repeatType = repeatType,
                patientId = targetPatientId
            )
            val response = apiService.addReminder(request)
            val httpCode = response.code()
            val body = response.body()
            val errRaw = if (!response.isSuccessful) response.errorBody()?.string() else null
            Log.i("ReminderTrace", "[$traceId] addReminder() HTTP=$httpCode success=${body?.success} id=${body?.id ?: body?.reminder?.id} err=$errRaw")

            if (response.isSuccessful && body?.success == true) {
                val apiItem = body.reminder
                val newId = apiItem?.id ?: body.id ?: System.currentTimeMillis().toString()
                val created = ReminderItem(
                    id = newId,
                    title = cleanTitle,
                    timeOrDate = apiItem?.timeOrDate ?: timeNote,
                    status = "To do",
                    isCompleted = false,
                    isToday = isTodayItem,
                    repeatType = repeatType,
                    category = if (isTodayItem) "today" else "upcoming",
                    detailedStatus = "To do"
                )
                val current = UserAccountDataStore.getReminders()
                UserAccountDataStore.saveReminders(listOf(created) + current.filter { it.id != newId })

                try {
                    val isAppt = cleanTitle.contains("appointment", ignoreCase = true) ||
                            cleanTitle.contains("doctor", ignoreCase = true) ||
                            cleanTitle.contains("clinic", ignoreCase = true) ||
                            cleanTitle.contains("checkup", ignoreCase = true) ||
                            cleanTitle.contains("therapy", ignoreCase = true) ||
                            cleanTitle.contains("hospital", ignoreCase = true)
                    val taskType = if (isAppt) "appointment" else "reminder"
                    val titlePrefix = if (isAppt) "🩺 Appointment" else "⏰ Reminder"

                    com.example.mindbridge.utils.AlarmScheduler.scheduleTaskAlarm(
                        context = com.example.mindbridge.MindBridgeApp.context,
                        taskId = newId,
                        taskType = taskType,
                        title = "$titlePrefix: $cleanTitle",
                        message = "Time for your scheduled $taskType: $cleanTitle",
                        timeString = time,
                        dateString = date,
                        repeatType = repeatType
                    )
                } catch (alarmEx: Throwable) {
                    Log.w("ReminderRepository", "AlarmScheduler warning: ${alarmEx.message}")
                }

                return@withContext Result.success(created)
            } else {
                val errorMsg = body?.message
                    ?: errRaw?.takeIf { it.isNotBlank() }
                    ?: "Server error HTTP $httpCode: Failed to save reminder"
                Log.w("ReminderTrace", "[$traceId] addReminder() rejected: $errorMsg")
                return@withContext Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("ReminderTrace", "[$traceId] addReminder() exception: ${e.javaClass.simpleName}: ${e.message}", e)
            return@withContext Result.failure(e)
        }
    }

    suspend fun editReminder(
        id: String,
        title: String,
        time: String? = null,
        date: String? = null,
        description: String? = null,
        repeatType: String? = null,
        status: String? = null,
        patientId: Int? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val targetPatientId = resolvePatientId(patientId)
        try {
            val req = EditReminderRequest(
                id = id,
                title = title,
                time = time,
                date = date,
                description = description,
                repeatType = repeatType,
                status = status,
                patientId = targetPatientId
            )
            val response = apiService.editReminder(req)
            if (response.isSuccessful && response.body()?.success == true) {
                return@withContext Result.success(true)
            }
            val msg = response.body()?.message ?: "Failed to edit reminder on server"
            return@withContext Result.failure(Exception(msg))
        } catch (e: Exception) {
            Log.w("ReminderRepository", "Backend editReminder failed: ${e.message}")
            return@withContext Result.failure(e)
        }
    }

    suspend fun toggleReminder(
        id: String,
        patientId: Int? = null,
        desiredCompleted: Boolean? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val targetPatientId = resolvePatientId(patientId)
        try {
            val response = apiService.toggleReminder(ToggleReminderRequest(id = id, patientId = targetPatientId))
            if (response.isSuccessful && response.body()?.success == true) {
                val isCompleted = response.body()!!.isCompleted
                OfflineReminderCompletionQueue.remove(id, targetPatientId)
                val current = UserAccountDataStore.getReminders()
                val updated = current.map { 
                    if (it.id == id) it.copy(
                        isCompleted = isCompleted, 
                        status = if (isCompleted) "Completed" else "To do",
                        detailedStatus = if (isCompleted) "Completed" else "To do"
                    ) else it 
                }
                UserAccountDataStore.saveReminders(updated)
                if (isCompleted) {
                    com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                        com.example.mindbridge.MindBridgeApp.context,
                        id,
                        "reminder"
                    )
                    com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                        com.example.mindbridge.MindBridgeApp.context,
                        id,
                        "appointment"
                    )
                }
                return@withContext Result.success(isCompleted)
            }
            if (desiredCompleted != null) {
                OfflineReminderCompletionQueue.enqueue(id, desiredCompleted, targetPatientId)
            }
            val msg = response.body()?.message ?: "Failed to toggle reminder on server"
            return@withContext Result.failure(Exception(msg))
        } catch (e: Exception) {
            if (desiredCompleted != null) {
                OfflineReminderCompletionQueue.enqueue(id, desiredCompleted, targetPatientId)
            }
            Log.w("ReminderRepository", "Backend toggleReminder failed (queued=$desiredCompleted): ${e.message}")
            return@withContext Result.failure(e)
        }
    }

    /**
     * Records that the patient has seen/acknowledged the reminder WITHOUT marking it completed
     * and WITHOUT cancelling future recurring occurrences.
     */
    suspend fun acknowledgeReminder(id: String, patientId: Int? = null): Result<AcknowledgeReminderResponse> = withContext(Dispatchers.IO) {
        val targetPatientId = resolvePatientId(patientId)
        try {
            val response = apiService.acknowledgeReminder(AcknowledgeReminderRequest(id = id, patientId = targetPatientId))
            if (response.isSuccessful && response.body()?.success == true) {
                val body = response.body()!!
                val current = UserAccountDataStore.getReminders()
                val updated = current.map {
                    if (it.id == id) it.copy(acknowledgedAt = body.acknowledgedAt) else it
                }
                UserAccountDataStore.saveReminders(updated)
                return@withContext Result.success(body)
            }
            val msg = response.body()?.message ?: "Failed to acknowledge reminder on server (HTTP ${response.code()})"
            return@withContext Result.failure(Exception(msg))
        } catch (e: Exception) {
            Log.w("ReminderRepository", "Backend acknowledgeReminder failed: ${e.message}")
            return@withContext Result.failure(e)
        }
    }

    suspend fun deleteReminder(id: String, patientId: Int? = null): Result<Boolean> = withContext(Dispatchers.IO) {
        val targetPatientId = resolvePatientId(patientId)
        try {
            val response = apiService.deleteReminder(DeleteReminderRequest(id = id, patientId = targetPatientId))
            if (response.isSuccessful && response.body()?.success == true) {
                com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                    com.example.mindbridge.MindBridgeApp.context,
                    id,
                    "reminder"
                )
                com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                    com.example.mindbridge.MindBridgeApp.context,
                    id,
                    "appointment"
                )
                val current = UserAccountDataStore.getReminders().filter { it.id != id }
                UserAccountDataStore.saveReminders(current)
                return@withContext Result.success(true)
            }
            val msg = response.body()?.message ?: "Failed to delete reminder on server"
            return@withContext Result.failure(Exception(msg))
        } catch (e: Exception) {
            Log.w("ReminderRepository", "Backend deleteReminder failed: ${e.message}")
            return@withContext Result.failure(e)
        }
    }
}
