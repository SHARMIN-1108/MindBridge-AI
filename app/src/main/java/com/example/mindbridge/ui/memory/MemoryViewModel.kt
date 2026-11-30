package com.example.mindbridge.ui.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.MemoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for the Memory Journey Screen adhering to MVVM architecture.
 */
class MemoryViewModel : ViewModel() {

    private val _navigateToAlbum = MutableStateFlow(false)
    private val _navigateToAddMemory = MutableStateFlow(false)

    val uiState: StateFlow<MemoryUiState> = combine(
        MemoryRepository.memories,
        _navigateToAlbum,
        _navigateToAddMemory
    ) { memories, navAlbum, navAdd ->
        MemoryUiState(
            memories = memories,
            navigateToAlbum = navAlbum,
            navigateToAddMemory = navAdd
        )
    }.stateInInitial(viewModelScope, MemoryUiState())

    init {
        refreshMemories()
    }

    fun refreshMemories() {
        val patientId = if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        viewModelScope.launch {
            MemoryRepository.getMemories(patientId)
        }
    }

    fun addMemory() {
        _navigateToAddMemory.value = true
    }

    fun openAlbum() {
        _navigateToAlbum.value = true
    }

    fun deleteMemory(id: String) {
        val patientId = if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        viewModelScope.launch {
            MemoryRepository.deleteMemory(id, patientId)
        }
    }

    fun resetNavigation() {
        _navigateToAlbum.value = false
        _navigateToAddMemory.value = false
    }

    fun resetState() {
        _navigateToAlbum.value = false
        _navigateToAddMemory.value = false
        refreshMemories()
    }
}

private fun <T> Flow<T>.stateInInitial(
    scope: CoroutineScope,
    initialValue: T
): StateFlow<T> {
    return this.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        initialValue
    )
}
