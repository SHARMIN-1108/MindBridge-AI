package com.example.mindbridge.data.repository

import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.AddVoiceMemoryRequest
import com.example.mindbridge.data.network.model.DeleteVoiceMemoryRequest
import com.example.mindbridge.ui.voice.VoiceMemoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Voice Memories with PHP/MySQL voice_memories table.
 * Requires backend persistence confirmation before updating local state.
 */
object VoiceRepository {

    private val _memos = MutableStateFlow<List<VoiceMemoItem>>(emptyList())
    val memos: StateFlow<List<VoiceMemoItem>> = _memos.asStateFlow()

    fun resetState() {
        _memos.value = UserAccountDataStore.getVoiceMemos()
    }

    suspend fun getVoiceMemories(patientId: Int? = null): List<VoiceMemoItem> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.getVoiceMemories(patientId)
            if (res.isSuccessful && res.body()?.success == true) {
                val list = res.body()?.records?.map { dto ->
                    VoiceMemoItem(
                        id = dto.id,
                        title = dto.title,
                        duration = dto.duration ?: "",
                        date = dto.date,
                        audioFilePath = dto.audioUrl
                    )
                } ?: emptyList()

                _memos.value = list
                UserAccountDataStore.saveVoiceMemos(list)
                return@withContext list
            }
        } catch (_: Throwable) {}

        val cached = UserAccountDataStore.getVoiceMemos()
        _memos.value = cached
        cached
    }

    suspend fun addVoiceMemory(title: String, duration: String, date: String, filePath: String?, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = AddVoiceMemoryRequest(
                title = title,
                duration = duration,
                date = date,
                audioUrl = filePath,
                patientId = patientId
            )
            val res = ApiClient.apiService.addVoiceMemory(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getVoiceMemories(patientId)
                return@withContext true
            }
        } catch (_: Throwable) {}

        false
    }

    suspend fun deleteVoiceMemory(id: String, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.deleteVoiceMemory(DeleteVoiceMemoryRequest(id = id, patientId = patientId))
            if (res.isSuccessful && res.body()?.success == true) {
                val updated = _memos.value.filter { it.id != id }
                _memos.value = updated
                UserAccountDataStore.saveVoiceMemos(updated)
                return@withContext true
            }
            false
        } catch (_: Throwable) {
            false
        }
    }
}
