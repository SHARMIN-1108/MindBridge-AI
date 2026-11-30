package com.example.mindbridge.ui.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.repository.CaregiverRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for Privacy and Sharing Screen adhering to MVVM architecture.
 */
class PrivacyViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PrivacyUiState())
    val uiState: StateFlow<PrivacyUiState> = _uiState.asStateFlow()

    init {
        refreshSettings()
    }

    fun refreshSettings() {
        val name = UserSessionManager.currentUserFullName
        _uiState.update {
            it.copy(
                subtitle = "Privacy preferences for $name. Review choices before making changes."
            )
        }
        viewModelScope.launch {
            val settings = CaregiverRepository.getPrivacySettings()
            if (settings != null && settings.success) {
                _uiState.update { st ->
                    st.copy(
                        caregiverName = settings.caregiverName,
                        caregiverRelationship = settings.relationship,
                        caregiverStatus = settings.status,
                        isApproved = settings.isApproved,
                        summary = settings.summary
                    )
                }
            }
        }
    }

    fun reviewCaregiver() {
        val st = _uiState.value
        val name = UserSessionManager.currentUserFullName
        _uiState.update {
            it.copy(
                showPermissionsDialog = true,
                permissionsDialogText = "Primary Caregiver: ${st.caregiverName} (${st.caregiverRelationship})\nStatus: ${st.caregiverStatus}\n\n${st.summary}"
            )
        }
    }

    fun reviewPermissions() {
        val st = _uiState.value
        val caregiverInfo = if (st.isApproved) {
            "Linked Care Partner: ${st.caregiverName} (${st.caregiverRelationship}) • Status: Approved"
        } else {
            "Care Partner Status: ${st.caregiverStatus}"
        }

        _uiState.update {
            it.copy(
                showPermissionsDialog = true,
                permissionsDialogText = """
                    MindBridge AI Care Partner Permission Review:
                    
                    $caregiverInfo
                    
                    • Daily Routines & Schedules: Enabled (Shared to coordinate daily care)
                    • Reminders & Medications: Enabled (Caregiver can add or review reminders)
                    • Family Album & Memories: Enabled (Shared family photos & memories)
                    • Safe Places & Emergency Contacts: Enabled (Quick navigation & dialing)
                    • Daily Mood & Activity Progress: Enabled (Wellness trends & exercises)
                    
                    🔒 AI Companion Conversations: STRICTLY PRIVATE.
                    Conversations with your AI Companion are never shared with caregivers, family members, or third parties.
                    
                    Account: ${UserSessionManager.currentUserEmail}
                """.trimIndent()
            )
        }
    }

    fun onAccessItemClicked(item: FixedAccessItem) {
        _uiState.update { it.copy(selectedAccessItem = item) }
    }

    fun closeAccessItemDialog() {
        _uiState.update { it.copy(selectedAccessItem = null) }
    }

    fun closePermissionsDialog() {
        _uiState.update { it.copy(showPermissionsDialog = false) }
    }

    fun requestDisconnectConfirmation() {
        _uiState.update { it.copy(showDisconnectConfirmation = true) }
    }

    fun keepConnected() {
        _uiState.update { it.copy(showDisconnectConfirmation = false) }
    }

    fun disconnectCaregiver() {
        _uiState.update { it.copy(showDisconnectConfirmation = false) }
        viewModelScope.launch {
            CaregiverRepository.updateConnectionStatus(null, null, "Revoked")
            refreshSettings()
        }
    }

    fun resetState() {
        CaregiverRepository.resetState()
        _uiState.value = PrivacyUiState()
        refreshSettings()
    }
}
