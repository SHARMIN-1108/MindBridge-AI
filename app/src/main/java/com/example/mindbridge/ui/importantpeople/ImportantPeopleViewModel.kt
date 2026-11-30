package com.example.mindbridge.ui.importantpeople

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.ImportantPeopleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Important People Screen adhering to MVVM architecture.
 */
class ImportantPeopleViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ImportantPeopleUiState())
    val uiState: StateFlow<ImportantPeopleUiState> = _uiState.asStateFlow()

    init {
        loadPeople()
    }

    fun loadPeople() {
        val patientId = if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        viewModelScope.launch {
            val list = ImportantPeopleRepository.getPeople(patientId)
            _uiState.update { it.copy(people = list) }
        }
    }

    fun addPerson() {
        openAddDialog()
    }

    fun openAddDialog() {
        _uiState.update { it.copy(showAddDialog = true, newPersonName = "", newPersonRelation = "Family", newPersonNotes = "") }
    }

    fun dismissAddDialog() {
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun onNewNameChanged(value: String) = _uiState.update { it.copy(newPersonName = value) }
    fun onNewRelationChanged(value: String) = _uiState.update { it.copy(newPersonRelation = value) }
    fun onNewNotesChanged(value: String) = _uiState.update { it.copy(newPersonNotes = value) }

    fun saveNewPerson() {
        val st = _uiState.value
        val name = st.newPersonName.trim()
        if (name.isBlank()) return
        _uiState.update { it.copy(isSaving = true) }
        val patientId = if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        viewModelScope.launch {
            val success = ImportantPeopleRepository.addPerson(
                name = name,
                relationship = st.newPersonRelation,
                notes = st.newPersonNotes,
                patientId = patientId
            )
            if (success) {
                val updated = ImportantPeopleRepository.getPeople(patientId)
                _uiState.update {
                    it.copy(
                        people = updated,
                        showAddDialog = false,
                        isSaving = false,
                        showConfirmation = true,
                        confirmationName = name
                    )
                }
            } else {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun editPerson(id: String) {
        // Edit person action
    }

    fun removePerson(id: String) {
        viewModelScope.launch {
            ImportantPeopleRepository.deletePerson(id)
            _uiState.update { state ->
                state.copy(people = state.people.filter { it.id != id }, showConfirmation = false)
            }
        }
    }

    fun dismissConfirmation() {
        _uiState.update { it.copy(showConfirmation = false) }
    }

    fun resetState() {
        ImportantPeopleRepository.resetState()
        _uiState.value = ImportantPeopleUiState()
        loadPeople()
    }
}
