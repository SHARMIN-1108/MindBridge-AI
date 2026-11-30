package com.example.mindbridge.data.repository

import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.AddMemoryRequest
import com.example.mindbridge.data.network.model.DeleteMemoryRequest
import com.example.mindbridge.ui.memory.MemoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository to manage memories synced with PHP/MySQL memories table
 * and local offline UserAccountDataStore cache.
 * Requires backend persistence confirmation before updating local state.
 */
object MemoryRepository {
    private val _memories = MutableStateFlow<List<MemoryItem>>(UserAccountDataStore.getMemories())
    val memories: StateFlow<List<MemoryItem>> = _memories.asStateFlow()

    fun resetState() {
        _memories.value = UserAccountDataStore.getMemories()
    }

    suspend fun getMemories(patientId: Int? = null): List<MemoryItem> = withContext(Dispatchers.IO) {
        val targetId = patientId ?: if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        try {
            val response = ApiClient.apiService.getMemories(targetId)
            if (response.isSuccessful && response.body()?.success == true) {
                val list = response.body()?.memories?.map { dto ->
                    MemoryItem(
                        id = dto.id,
                        date = dto.date.ifBlank { "Today" },
                        title = dto.title,
                        description = dto.description
                    )
                } ?: emptyList()

                _memories.value = list
                UserAccountDataStore.saveMemories(list)
                return@withContext list
            }
        } catch (_: Throwable) {}

        val cached = UserAccountDataStore.getMemories()
        _memories.value = cached
        cached
    }

    suspend fun addMemory(
        title: String,
        date: String,
        description: String,
        people: String? = null,
        imageUrl: String? = null,
        audioUrl: String? = null,
        patientId: Int? = null
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = AddMemoryRequest(
                title = title,
                date = date.ifBlank { "Today" },
                description = description.ifBlank { "Saved memory moment." },
                associatedPeople = people,
                imageUrl = imageUrl,
                audioUrl = audioUrl,
                patientId = patientId
            )
            val res = ApiClient.apiService.addMemory(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getMemories(patientId)
                return@withContext true
            }
        } catch (_: Throwable) {}

        false
    }

    suspend fun deleteMemory(id: String, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.deleteMemory(DeleteMemoryRequest(id = id, patientId = patientId))
            if (res.isSuccessful && res.body()?.success == true) {
                val updated = _memories.value.filter { it.id != id }
                _memories.value = updated
                UserAccountDataStore.saveMemories(updated)
                return@withContext true
            }
            false
        } catch (_: Throwable) {
            false
        }
    }
}
