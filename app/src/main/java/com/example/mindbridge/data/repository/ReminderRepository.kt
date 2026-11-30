package com.example.mindbridge.data.repository

import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.ApiService
import com.example.mindbridge.data.network.model.*
import com.example.mindbridge.ui.reminders.ReminderItem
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
        return if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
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
                        ReminderItem(
                            id = api.id,
                            title = api.title,
                            timeOrDate = api.timeOrDate ?: "10:00 AM - To do",
                            status = api.status ?: "To do",
                            isCompleted = api.isCompleted,
                            isToday = api.isToday,
                            repeatType = api.repeatType ?: "None",
                            category = api.category ?: (if (api.isToday) "today" else "upcoming"),
                            detailedStatus = api.detailedStatus ?: (if (api.isCompleted) "Completed" else "To do")
                        )
                    }
                    // Server is authoritative: save confirmed server list to local cache
                    UserAccountDataStore.saveReminders(serverList)
                    return@withContext Result.success(serverList)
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
            if (response.isSuccessful && response.body()?.success == true) {
                val apiItem = response.body()!!.reminder
                val newId = apiItem?.id ?: response.body()!!.id ?: System.currentTimeMillis().toString()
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
                UserAccountDataStore.saveReminders(listOf(created) + current)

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
                        dateString = date
                    )
                } catch (alarmEx: Throwable) {
                    Log.w("ReminderRepository", "AlarmScheduler warning: ${alarmEx.message}")
                }

                return@withContext Result.success(created)
            } else {
                val errorMsg = response.body()?.message ?: "Failed to save reminder on server"
                return@withContext Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.w("ReminderRepository", "Backend addReminder failed: ${e.message}")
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

    suspend fun toggleReminder(id: String, patientId: Int? = null): Result<Boolean> = withContext(Dispatchers.IO) {
        val targetPatientId = resolvePatientId(patientId)
        try {
            val response = apiService.toggleReminder(ToggleReminderRequest(id = id, patientId = targetPatientId))
            if (response.isSuccessful && response.body()?.success == true) {
                val isCompleted = response.body()!!.isCompleted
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
            val msg = response.body()?.message ?: "Failed to toggle reminder on server"
            return@withContext Result.failure(Exception(msg))
        } catch (e: Exception) {
            Log.w("ReminderRepository", "Backend toggleReminder failed: ${e.message}")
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
