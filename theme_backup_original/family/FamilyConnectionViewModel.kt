package com.example.mindbridge.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.CaregiverRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Family Connection Screen adhering to MVVM architecture.
 * Supports universal role-based workflows for both Patients and Caregivers.
 */
class FamilyConnectionViewModel : ViewModel() {

    private fun checkIsCaregiver(): Boolean {
        val rawRole = MindBridgePrefs.getUserRole().lowercase().trim()
        return rawRole == "caregiver" || rawRole == "family_caregiver"
    }

    private val _uiState = MutableStateFlow(
        FamilyConnectionUiState(
            isCaregiverRole = checkIsCaregiver(),
            familyMembers = UserAccountDataStore.getFamilyMembers(),
            activePatientId = MindBridgePrefs.getActivePatientId()
        )
    )
    val uiState: StateFlow<FamilyConnectionUiState> = _uiState.asStateFlow()

    init {
        refreshFamily()
    }

    fun refreshFamily() {
        val isCaregiver = checkIsCaregiver()
        val localList = UserAccountDataStore.getFamilyMembers()
        _uiState.update {
            it.copy(
                isCaregiverRole = isCaregiver,
                activePatientId = MindBridgePrefs.getActivePatientId(),
                isLoading = true
            )
        }

        viewModelScope.launch {
            val connections = CaregiverRepository.getCaregiverConnections()
            val approved = connections.filter { it.status.equals("Approved", ignoreCase = true) }
            val pending = connections.filter { it.status.equals("Pending", ignoreCase = true) }
            val others = connections.filter {
                !it.status.equals("Approved", ignoreCase = true) && !it.status.equals("Pending", ignoreCase = true)
            }

            // Sync active patient for caregiver
            if (isCaregiver && approved.isNotEmpty()) {
                val currentActive = MindBridgePrefs.getActivePatientId()
                val activeStillValid = approved.any { it.patientId == currentActive }
                if (!activeStillValid) {
                    val firstId = approved.first().patientId
                    if (firstId != null && firstId > 0) {
                        MindBridgePrefs.saveActivePatientId(firstId)
                    }
                }
            }

            val dbMembers = if (!isCaregiver && connections.isNotEmpty()) {
                connections.map { conn ->
                    FamilyMemberItem(
                        id = conn.id,
                        name = conn.name,
                        relation = "${conn.relationship} · ${conn.status}",
                        status = conn.status,
                        sharePhotos = true,
                        shareReminders = true
                    )
                }
            } else {
                localList
            }

            _uiState.update {
                it.copy(
                    isCaregiverRole = isCaregiver,
                    familyMembers = dbMembers,
                    rawConnections = connections,
                    approvedConnections = approved,
                    pendingConnections = pending,
                    otherConnections = others,
                    activePatientId = MindBridgePrefs.getActivePatientId(),
                    isLoading = false
                )
            }
        }
    }

    fun onTargetEmailChanged(email: String) {
        _uiState.update { it.copy(targetEmailInput = email, statusMessage = null) }
    }

    fun onRelationshipChanged(rel: String) {
        _uiState.update { it.copy(relationshipInput = rel) }
    }

    fun openConnectDialog() {
        _uiState.update {
            it.copy(
                showConnectDialog = true,
                targetEmailInput = "",
                relationshipInput = if (checkIsCaregiver()) "Family Caregiver" else "Caregiver",
                statusMessage = null
            )
        }
    }

    fun closeConnectDialog() {
        _uiState.update { it.copy(showConnectDialog = false) }
    }

    fun sendConnectionRequest() {
        val email = _uiState.value.targetEmailInput.trim()
        val rel = _uiState.value.relationshipInput.trim().ifEmpty { "Family Caregiver" }

        if (email.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Please enter a valid email address", isStatusSuccess = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val (success, message) = CaregiverRepository.requestCaregiverLink(email, rel)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    showConnectDialog = false,
                    statusMessage = message,
                    isStatusSuccess = success
                )
            }
            refreshFamily()
        }
    }

    fun approveConnection(connectionId: String, caregiverId: Int? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val (success, message) = CaregiverRepository.updateConnectionStatus(connectionId, caregiverId, "Approved")
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (success) "Connection approved successfully" else message,
                    isStatusSuccess = success
                )
            }
            refreshFamily()
        }
    }

    fun rejectConnection(connectionId: String, caregiverId: Int? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val (success, message) = CaregiverRepository.updateConnectionStatus(connectionId, caregiverId, "Rejected")
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (success) "Connection request declined" else message,
                    isStatusSuccess = success
                )
            }
            refreshFamily()
        }
    }

    fun revokeConnection(connectionId: String, caregiverId: Int? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val (success, message) = CaregiverRepository.updateConnectionStatus(connectionId, caregiverId, "Revoked")
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (success) "Connection revoked" else message,
                    isStatusSuccess = success
                )
            }
            refreshFamily()
        }
    }

    fun selectActivePatient(patientId: Int) {
        MindBridgePrefs.saveActivePatientId(patientId)
        _uiState.update {
            it.copy(
                activePatientId = patientId,
                statusMessage = "Active patient selected",
                isStatusSuccess = true
            )
        }
        viewModelScope.launch {
            CaregiverRepository.getCaregiverOverview(patientId)
        }
    }

    fun dismissStatusBanner() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun togglePhotoSharing(id: String) {
        _uiState.update { st ->
            val updated = st.familyMembers.map { mem ->
                if (mem.id == id) mem.copy(sharePhotos = !mem.sharePhotos) else mem
            }
            UserAccountDataStore.saveFamilyMembers(updated)
            st.copy(familyMembers = updated)
        }
    }

    fun toggleReminderSharing(id: String) {
        _uiState.update { st ->
            val updated = st.familyMembers.map { mem ->
                if (mem.id == id) mem.copy(shareReminders = !mem.shareReminders) else mem
            }
            UserAccountDataStore.saveFamilyMembers(updated)
            st.copy(familyMembers = updated)
        }
    }

    fun resetState() {
        _uiState.value = FamilyConnectionUiState(
            isCaregiverRole = checkIsCaregiver(),
            familyMembers = UserAccountDataStore.getFamilyMembers(),
            activePatientId = MindBridgePrefs.getActivePatientId()
        )
        refreshFamily()
    }
}
