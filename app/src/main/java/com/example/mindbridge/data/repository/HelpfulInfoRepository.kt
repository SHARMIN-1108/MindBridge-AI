package com.example.mindbridge.data.repository

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.HelpfulInfoDto
import com.example.mindbridge.data.network.model.SaveHelpfulInfoRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Helpful Information with PHP/MySQL helpful_information table.
 */
object HelpfulInfoRepository {

    private val _info = MutableStateFlow<HelpfulInfoDto?>(null)
    val info: StateFlow<HelpfulInfoDto?> = _info.asStateFlow()

    fun resetState() {
        _info.value = null
    }

    private fun resolvePatientId(patientId: Int?): Int? {
        return patientId ?: if (MindBridgePrefs.isCaregiverRole()) {
            MindBridgePrefs.getActivePatientId()
        } else null
    }

    suspend fun getHelpfulInfo(patientId: Int? = null): HelpfulInfoDto? = withContext(Dispatchers.IO) {
        val targetId = resolvePatientId(patientId)
        try {
            val res = ApiClient.apiService.getHelpfulInfo(targetId)
            if (res.isSuccessful && res.body()?.success == true) {
                val data = res.body()?.info
                val cachedCallName = MindBridgePrefs.getPreferredCallName()
                val resolvedData = if (data != null) {
                    val cleanCallMe = MindBridgePrefs.sanitizeDisplayName(data.pleaseCallMe)
                    if (cleanCallMe != null) {
                        MindBridgePrefs.savePreferredCallName(cleanCallMe)
                        data.copy(pleaseCallMe = cleanCallMe)
                    } else if (cachedCallName != null) {
                        data.copy(pleaseCallMe = cachedCallName)
                    } else {
                        data
                    }
                } else null
                _info.value = resolvedData
                return@withContext resolvedData
            }
        } catch (_: Throwable) {}
        _info.value
    }

    suspend fun saveHelpfulInfo(
        pleaseCallMe: String?,
        caregiverContact: String?,
        phoneNumber: String?,
        communicationStyle: String?,
        importantNotes: String?,
        patientId: Int? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val targetId = resolvePatientId(patientId)
        val preservedCallMe = MindBridgePrefs.sanitizeDisplayName(pleaseCallMe)
            ?: MindBridgePrefs.sanitizeDisplayName(_info.value?.pleaseCallMe)
            ?: MindBridgePrefs.getPreferredCallName()
        try {
            val req = SaveHelpfulInfoRequest(
                pleaseCallMe = preservedCallMe ?: pleaseCallMe,
                caregiverContact = caregiverContact,
                phoneNumber = phoneNumber,
                communicationStyle = communicationStyle,
                importantNotes = importantNotes,
                patientId = targetId,
                updatedByRole = if (MindBridgePrefs.isCaregiverRole()) "caregiver" else "patient"
            )
            val res = ApiClient.apiService.saveHelpfulInfo(req)
            if (res.isSuccessful && res.body()?.success == true) {
                if (preservedCallMe != null) {
                    MindBridgePrefs.savePreferredCallName(preservedCallMe)
                }
                getHelpfulInfo(targetId)
                return@withContext true
            }
        } catch (_: Throwable) {}
        false
    }
}

