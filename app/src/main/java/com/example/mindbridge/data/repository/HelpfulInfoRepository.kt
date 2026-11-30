package com.example.mindbridge.data.repository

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

    suspend fun getHelpfulInfo(patientId: Int? = null): HelpfulInfoDto? = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.getHelpfulInfo(patientId)
            if (res.isSuccessful && res.body()?.success == true) {
                val data = res.body()?.info
                _info.value = data
                return@withContext data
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
        try {
            val req = SaveHelpfulInfoRequest(
                pleaseCallMe = pleaseCallMe,
                caregiverContact = caregiverContact,
                phoneNumber = phoneNumber,
                communicationStyle = communicationStyle,
                importantNotes = importantNotes,
                patientId = patientId
            )
            val res = ApiClient.apiService.saveHelpfulInfo(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getHelpfulInfo(patientId)
                return@withContext true
            }
        } catch (_: Throwable) {}
        false
    }
}

