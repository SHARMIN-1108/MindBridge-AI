package com.example.mindbridge.data.repository

import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.AddScheduleRequest
import com.example.mindbridge.data.network.model.DeleteScheduleRequest
import com.example.mindbridge.data.network.model.ToggleScheduleRequest
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing daily routines with PHP/MySQL daily_routines table
 * and local offline UserAccountDataStore cache.
 * Requires backend persistence confirmation before updating local state.
 */
object ScheduleRepository {

    private const val TAG = "ScheduleDiag"

    private val _routines = MutableStateFlow<List<RoutineItem>>(emptyList())
    val routines: StateFlow<List<RoutineItem>> = _routines.asStateFlow()

    fun resetState() {
        _routines.value = UserAccountDataStore.getRoutines()
    }

    private fun resolvePatientId(explicitId: Int?): Int? {
        if (explicitId != null) return explicitId
        return if (MindBridgePrefs.isCaregiverRole()) {
            MindBridgePrefs.getActivePatientId()
        } else null
    }

    suspend fun getSchedule(patientId: Int? = null, date: String? = null): List<RoutineItem> = withContext(Dispatchers.IO) {
        val targetPatientId = resolvePatientId(patientId)
        Log.d(TAG, "getSchedule() called: patientId=$targetPatientId, date=$date")
        try {
            val response = ApiClient.apiService.getSchedule(targetPatientId, date)
            val code = response.code()
            Log.d(TAG, "getSchedule() HTTP response: code=$code, isSuccessful=${response.isSuccessful}")
            if (response.isSuccessful && response.body()?.success == true) {
                val list = response.body()?.items?.map { dto ->
                    val p = when (dto.period.uppercase()) {
                        "AFTERNOON" -> RoutinePeriod.AFTERNOON
                        "EVENING" -> RoutinePeriod.EVENING
                        else -> RoutinePeriod.MORNING
                    }
                    RoutineItem(
                        id = dto.id,
                        time = dto.time,
                        title = dto.title,
                        period = p,
                        isCompleted = dto.isCompleted,
                        subtitle = dto.subtitle
                    )
                } ?: emptyList()

                Log.d(TAG, "getSchedule() SUCCESS: retrieved ${list.size} routines from server")
                _routines.value = list
                UserAccountDataStore.saveRoutines(list)
                return@withContext list
            } else {
                val err = response.errorBody()?.string()
                Log.w(TAG, "getSchedule() failed: code=$code, errorBody=$err")
            }
        } catch (e: Throwable) {
            Log.e(TAG, "getSchedule() network exception: ${e.javaClass.simpleName} - ${e.message}", e)
        }

        val cached = UserAccountDataStore.getRoutines()
        Log.d(TAG, "getSchedule() fallback: returning ${cached.size} routines from UserAccountDataStore")
        _routines.value = cached
        cached
    }

    suspend fun addRoutine(
        title: String,
        time: String,
        period: RoutinePeriod,
        subtitle: String? = null,
        patientId: Int? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val req = AddScheduleRequest(
            title = title,
            time = time,
            period = period.name,
            subtitle = subtitle,
            patientId = patientId
        )
        Log.d(TAG, "addRoutine() called: payload=[title='$title', time='$time', period=${period.name}, patientId=$patientId]")
        try {
            val res = ApiClient.apiService.addScheduleItem(req)
            val code = res.code()
            val isSuccess = res.isSuccessful
            val body = res.body()
            val errorBody = res.errorBody()?.string()

            Log.d(TAG, "addRoutine() HTTP response: code=$code, isSuccessful=$isSuccess, body=$body, errorBody=$errorBody")

            if (isSuccess && body?.success == true) {
                val insertedId = body.id ?: ""
                Log.d(TAG, "addRoutine() SUCCESS: MySQL inserted row ID=$insertedId")
                try {
                    com.example.mindbridge.utils.AlarmScheduler.scheduleTaskAlarm(
                        context = com.example.mindbridge.MindBridgeApp.context,
                        taskId = insertedId,
                        taskType = "routine",
                        title = "Daily Routine: $title",
                        message = "Time for your scheduled routine: $title",
                        timeString = time
                    )
                } catch (alarmEx: Throwable) {
                    Log.w(TAG, "AlarmScheduler warning: ${alarmEx.message}")
                }
                // Fetch verified routines from server for today
                val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                getSchedule(patientId, todayStr)
                return@withContext Result.success(true)
            } else {
                val errorMsg = body?.message ?: errorBody ?: "Server error HTTP $code"
                Log.e(TAG, "addRoutine() backend error: $errorMsg")
                return@withContext Result.failure(Exception(errorMsg))
            }
        } catch (e: Throwable) {
            Log.e(TAG, "addRoutine() network exception: ${e.javaClass.simpleName} - ${e.message}", e)
            val friendlyMsg = when (e) {
                is java.net.ConnectException -> "Cannot connect to server. Ensure USB is connected and 'start_backend.bat' is running."
                is java.net.SocketTimeoutException -> "Server connection timed out. Please check network/USB connection."
                else -> e.localizedMessage ?: "Network error connecting to backend"
            }
            return@withContext Result.failure(Exception(friendlyMsg))
        }
    }

    suspend fun toggleRoutine(id: String, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        Log.d(TAG, "toggleRoutine() called: id=$id, patientId=$patientId")
        try {
            val res = ApiClient.apiService.toggleScheduleItem(ToggleScheduleRequest(id = id, patientId = patientId))
            if (res.isSuccessful && res.body()?.success == true) {
                val updated = _routines.value.map { item ->
                    if (item.id == id) item.copy(isCompleted = !item.isCompleted) else item
                }
                _routines.value = updated
                UserAccountDataStore.saveRoutines(updated)
                val targetItem = updated.find { it.id == id }
                if (targetItem?.isCompleted == true) {
                    com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                        com.example.mindbridge.MindBridgeApp.context,
                        id,
                        "routine"
                    )
                }
                Log.d(TAG, "toggleRoutine() SUCCESS for id=$id")
                return@withContext true
            }
            Log.w(TAG, "toggleRoutine() failed: code=${res.code()}")
            false
        } catch (e: Throwable) {
            Log.e(TAG, "toggleRoutine() exception: ${e.message}", e)
            false
        }
    }

    suspend fun deleteRoutine(id: String, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        Log.d(TAG, "deleteRoutine() called: id=$id, patientId=$patientId")
        try {
            val res = ApiClient.apiService.deleteScheduleItem(DeleteScheduleRequest(id = id, patientId = patientId))
            if (res.isSuccessful && res.body()?.success == true) {
                com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                    com.example.mindbridge.MindBridgeApp.context,
                    id,
                    "routine"
                )
                val updated = _routines.value.filter { it.id != id }
                _routines.value = updated
                UserAccountDataStore.saveRoutines(updated)
                Log.d(TAG, "deleteRoutine() SUCCESS for id=$id")
                return@withContext true
            }
            Log.w(TAG, "deleteRoutine() failed: code=${res.code()}")
            false
        } catch (e: Throwable) {
            Log.e(TAG, "deleteRoutine() exception: ${e.message}", e)
            false
        }
    }
}
