package com.example.mindbridge.ui.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.repository.SupportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Emergency Support Screen adhering to MVVM architecture.
 */
class SupportViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SupportUiState())
    val uiState: StateFlow<SupportUiState> = _uiState.asStateFlow()

    init {
        loadSupport()
    }

    fun loadSupport(patientId: Int? = null) {
        val targetId = patientId ?: if (com.example.mindbridge.data.local.MindBridgePrefs.getUserRole().equals("CAREGIVER", ignoreCase = true)) {
            com.example.mindbridge.data.local.MindBridgePrefs.getActivePatientId()
        } else null
        viewModelScope.launch {
            val res = SupportRepository.getSupportInfo(targetId)
            if (res != null && res.success) {
                _uiState.update { st ->
                    st.copy(
                        headerTitle = res.headerTitle ?: st.headerTitle,
                        subtitle = res.subtitle ?: st.subtitle,
                        emergencyContact = EmergencyContact(
                            name = res.emergencyContact?.name ?: "",
                            phone = res.emergencyContact?.phone ?: "",
                            note = res.emergencyContact?.note ?: ""
                        ),
                        noticeTitle = res.noticeTitle ?: st.noticeTitle,
                        noticeText = res.noticeText ?: st.noticeText
                    )
                }
            }
        }
    }

    fun triggerEmergencyAlert(message: String? = null, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val success = SupportRepository.triggerEmergency(null, message)
            onResult(success)
        }
    }

    fun callCaregiver() {
        // Handled in UI via ACTION_DIAL intent with emergency contact phone
    }

    fun viewContacts() {
        // View contacts action
    }

    fun resetState() {
        SupportRepository.resetState()
        _uiState.value = SupportUiState()
        loadSupport()
    }
}
