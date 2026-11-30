package com.example.mindbridge.ui.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.PlacesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Safe / Familiar Places Screen adhering to MVVM architecture.
 */
class PlacesViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PlacesUiState(places = PlacesRepository.places.value))
    val uiState: StateFlow<PlacesUiState> = _uiState.asStateFlow()

    init {
        refreshPlaces()
    }

    fun refreshPlaces() {
        viewModelScope.launch {
            val list = PlacesRepository.getPlaces()
            _uiState.update { it.copy(places = list) }
        }
    }

    fun getDirections(placeId: String) {
        // Directions action
    }

    fun callCaregiver() {
        // Call caregiver action
    }

    fun resetState() {
        PlacesRepository.resetState()
        refreshPlaces()
    }
}
