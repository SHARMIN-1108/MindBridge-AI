package com.example.mindbridge.data.repository

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.SupportInfoResponse
import com.example.mindbridge.data.network.model.TriggerEmergencyRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Emergency Support info with PHP/MySQL backend.
 */
object SupportRepository {

    private val _supportInfo = MutableStateFlow<SupportInfoResponse?>(null)
    val supportInfo: StateFlow<SupportInfoResponse?> = _supportInfo.asStateFlow()

    fun resetState() {
        _supportInfo.value = null
    }

    suspend fun getSupportInfo(patientId: Int? = null): SupportInfoResponse? = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            MindBridgePrefs.getActivePatientId()
        } else null
        try {
            val res = ApiClient.apiService.getSupportInfo(targetId)
            if (res.isSuccessful && res.body()?.success == true) {
                _supportInfo.value = res.body()
                return@withContext res.body()
            }
        } catch (_: Throwable) {}
        _supportInfo.value
    }

    suspend fun triggerEmergency(patientId: Int? = null, message: String? = null): Boolean = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            MindBridgePrefs.getActivePatientId()
        } else null
        try {
            val res = ApiClient.apiService.triggerEmergency(TriggerEmergencyRequest(targetId, message))
            return@withContext (res.isSuccessful && res.body()?.success == true)
        } catch (_: Throwable) {
            false
        }
    }
}
