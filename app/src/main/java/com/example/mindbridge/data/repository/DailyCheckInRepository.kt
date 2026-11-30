package com.example.mindbridge.data.repository

import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.DailyCheckInResponse
import com.example.mindbridge.data.network.model.SaveCheckInRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Daily Check-Ins with PHP/MySQL daily_checkins table.
 */
object DailyCheckInRepository {

    private val _todayCheckIn = MutableStateFlow<DailyCheckInResponse?>(null)
    val todayCheckIn: StateFlow<DailyCheckInResponse?> = _todayCheckIn.asStateFlow()

    fun resetState() {
        _todayCheckIn.value = null
    }

    suspend fun getDailyCheckIn(patientId: Int? = null): DailyCheckInResponse? = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.getDailyCheckIn(patientId)
            if (res.isSuccessful && res.body()?.success == true) {
                _todayCheckIn.value = res.body()
                return@withContext res.body()
            }
        } catch (_: Throwable) {}
        _todayCheckIn.value
    }

    suspend fun saveDailyCheckIn(moodId: String, note: String?, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = SaveCheckInRequest(
                moodId = moodId,
                note = note,
                patientId = patientId
            )
            val res = ApiClient.apiService.saveDailyCheckIn(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getDailyCheckIn(patientId)
                return@withContext true
            }
        } catch (_: Throwable) {}
        false
    }
}

