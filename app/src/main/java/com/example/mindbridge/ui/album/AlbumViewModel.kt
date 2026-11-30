package com.example.mindbridge.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.AlbumRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Family Album Screen adhering to MVVM architecture.
 */
class AlbumViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AlbumUiState(allPhotos = AlbumRepository.photos.value))
    val uiState: StateFlow<AlbumUiState> = _uiState.asStateFlow()

    private fun getActivePatientId(): Int? {
        return if (MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            MindBridgePrefs.getActivePatientId()
        } else null
    }

    init {
        refreshPhotos()
    }

    fun refreshPhotos() {
        val currentCat = _uiState.value.selectedCategory
        val patientId = getActivePatientId()
        viewModelScope.launch {
            val list = AlbumRepository.getPhotos(currentCat, patientId)
            _uiState.update { it.copy(allPhotos = list) }
        }
    }

    fun selectCategory(category: AlbumCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        val patientId = getActivePatientId()
        viewModelScope.launch {
            val list = AlbumRepository.getPhotos(category, patientId)
            _uiState.update { it.copy(allPhotos = list) }
        }
    }

    fun selectPhoto(id: String) {
        val updated = _uiState.value.allPhotos.map { p ->
            val isSel = p.id == id
            p.copy(isSelected = isSel)
        }
        val currentSelected = updated.find { it.id == id }
        _uiState.update {
            it.copy(
                allPhotos = updated,
                selectedPersonName = currentSelected?.title ?: ""
            )
        }
    }

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(selectedPersonName = name) }
    }

    fun saveName() {
        val st = _uiState.value
        val newName = st.selectedPersonName.trim()
        val updated = st.allPhotos.map { p ->
            if (p.isSelected) p.copy(title = newName) else p
        }
        _uiState.update { it.copy(allPhotos = updated) }
    }

    fun deleteSelectedPhoto() {
        val st = _uiState.value
        val selected = st.allPhotos.find { it.isSelected }
        if (selected != null) {
            val patientId = getActivePatientId()
            viewModelScope.launch {
                AlbumRepository.deletePhoto(selected.id, patientId)
                refreshPhotos()
            }
        }
    }

    fun addPhotoFromGallery(uriString: String) {
        val st = _uiState.value
        val patientId = getActivePatientId()
        viewModelScope.launch {
            val success = AlbumRepository.addPhoto(
                title = "Family Photo",
                category = st.selectedCategory,
                imageUrl = uriString,
                patientId = patientId
            )
            if (success) {
                refreshPhotos()
                _uiState.update { it.copy(errorMessage = null) }
            } else {
                _uiState.update { it.copy(errorMessage = "Failed to save photo to server. Check connection.") }
            }
        }
    }

    fun openVoice() {
        _uiState.update { it.copy(navigateToVoice = true) }
    }

    fun openPlaces() {
        _uiState.update { it.copy(navigateToPlaces = true) }
    }

    fun resetNavigation() {
        _uiState.update { it.copy(navigateToVoice = false, navigateToPlaces = false) }
    }

    fun resetState() {
        AlbumRepository.resetState()
        refreshPhotos()
    }
}
