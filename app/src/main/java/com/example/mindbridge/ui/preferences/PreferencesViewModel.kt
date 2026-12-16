package com.example.mindbridge.ui.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * ViewModel for the Personal Preferences Screen adhering to MVVM architecture.
 * Syncs preferences with MySQL user_preferences table and local persistent cache.
 */
class PreferencesViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PreferencesUiState())
    val uiState: StateFlow<PreferencesUiState> = _uiState.asStateFlow()

    init {
        loadSavedPreferences()
        refreshFromServer()
    }

    private fun loadSavedPreferences() {
        val json = MindBridgePrefs.getPersonalPreferencesJson()
        if (!json.isNullOrBlank()) {
            try {
                val jsonObject = JSONObject(json)
                val currentList = PreferencesUiState.defaultPreferences().map { item ->
                    if (jsonObject.has(item.id)) {
                        val savedSubtitle = jsonObject.optString(item.id, item.subtitle)
                        item.copy(subtitle = savedSubtitle)
                    } else {
                        item
                    }
                }
                _uiState.update { it.copy(preferences = currentList) }
            } catch (_: Throwable) {}
        }
    }

    fun refreshFromServer() {
        viewModelScope.launch {
            val list = PreferencesRepository.loadPreferences()
            _uiState.update { it.copy(preferences = list) }
        }
    }

    private fun persistPreferences(list: List<PreferenceItem>, successText: String) {
        viewModelScope.launch {
            val synced = PreferencesRepository.savePreferences(list)
            _uiState.update {
                it.copy(
                    successMessage = if (synced) {
                        successText
                    } else {
                        "Saved locally only — could not sync with server. Please check connection or log in again."
                    }
                )
            }
        }
    }

    fun editPreference(id: String) {
        val item = _uiState.value.preferences.find { it.id == id } ?: return
        _uiState.update {
            it.copy(
                editingItem = item,
                editingText = item.subtitle,
                showEditDialog = true,
                successMessage = null
            )
        }
    }

    fun onEditingTextChanged(newText: String) {
        _uiState.update { it.copy(editingText = newText) }
    }

    fun toggleSuggestion(suggestion: String) {
        val currentText = _uiState.value.editingText
        val items = currentText.split("·", ",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        val index = items.indexOfFirst { it.equals(suggestion, ignoreCase = true) }
        if (index >= 0) {
            items.removeAt(index)
        } else {
            items.add(suggestion)
        }
        val updatedText = items.joinToString(" · ")
        _uiState.update { it.copy(editingText = updatedText) }
    }

    fun closeEditDialog() {
        _uiState.update {
            it.copy(
                showEditDialog = false,
                editingItem = null
            )
        }
    }

    fun saveEditingItem() {
        val currentEditing = _uiState.value.editingItem ?: return
        val newSubtitle = _uiState.value.editingText.trim().ifEmpty { currentEditing.subtitle }
        val updatedList = _uiState.value.preferences.map { item ->
            if (item.id == currentEditing.id) {
                item.copy(subtitle = newSubtitle)
            } else {
                item
            }
        }
        _uiState.update {
            it.copy(
                preferences = updatedList,
                editingItem = null,
                showEditDialog = false,
                successMessage = "Saving ${currentEditing.title} to database..."
            )
        }
        persistPreferences(updatedList, "${currentEditing.title} updated & saved to database!")
    }

    fun savePreferences() {
        _uiState.update {
            it.copy(successMessage = "Syncing preferences to database...")
        }
        persistPreferences(_uiState.value.preferences, "✓ All preferences saved to database!")
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun resetState() {
        loadSavedPreferences()
        refreshFromServer()
        _uiState.update {
            it.copy(
                showEditDialog = false,
                editingItem = null,
                successMessage = null
            )
        }
    }
}
