package com.example.mindbridge.ui.helpfulinformation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.HelpfulInfoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Helpful Information Screen adhering to MVVM architecture.
 */
class HelpfulInformationViewModel : ViewModel() {

    private fun fallbackPatientCallName(): String {
        return MindBridgePrefs.getPreferredCallName()
            ?: if (MindBridgePrefs.isCaregiverRole()) {
                MindBridgePrefs.getActivePatientName().orEmpty()
            } else {
                MindBridgePrefs.getSafeUserDisplayName()
            }
    }

    private val _uiState = MutableStateFlow(
        HelpfulInformationUiState(
            pleaseCallMe = fallbackPatientCallName()
        )
    )
    val uiState: StateFlow<HelpfulInformationUiState> = _uiState.asStateFlow()

    init {
        loadInfo()
    }

    fun loadInfo() {
        viewModelScope.launch {
            val info = HelpfulInfoRepository.getHelpfulInfo()
            if (info != null) {
                _uiState.update { st ->
                    st.copy(
                        pleaseCallMe = MindBridgePrefs.sanitizeDisplayName(info.pleaseCallMe) ?: fallbackPatientCallName(),
                        caregiverContact = info.caregiverContact,
                        phoneNumber = info.phoneNumber,
                        communicationStyle = info.communicationStyle,
                        importantNotes = info.importantNotes,
                        noticeText = info.noticeText.ifBlank { st.noticeText }
                    )
                }
            }
        }
    }

    fun editInformation() {
        val st = _uiState.value
        _uiState.update {
            it.copy(
                showEditDialog = true,
                editPleaseCallMe = st.pleaseCallMe,
                editCaregiverContact = st.caregiverContact,
                editPhoneNumber = st.phoneNumber,
                editCommunicationStyle = st.communicationStyle,
                editImportantNotes = st.importantNotes
            )
        }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(showEditDialog = false) }
    }

    fun onEditPleaseCallMeChanged(value: String) = _uiState.update { it.copy(editPleaseCallMe = value) }
    fun onEditCaregiverContactChanged(value: String) = _uiState.update { it.copy(editCaregiverContact = value) }
    fun onEditPhoneNumberChanged(value: String) = _uiState.update { it.copy(editPhoneNumber = value) }
    fun onEditCommunicationStyleChanged(value: String) = _uiState.update { it.copy(editCommunicationStyle = value) }
    fun onEditImportantNotesChanged(value: String) = _uiState.update { it.copy(editImportantNotes = value) }

    fun saveInformation() {
        val st = _uiState.value
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val success = HelpfulInfoRepository.saveHelpfulInfo(
                pleaseCallMe = st.editPleaseCallMe,
                caregiverContact = st.editCaregiverContact,
                phoneNumber = st.editPhoneNumber,
                communicationStyle = st.editCommunicationStyle,
                importantNotes = st.editImportantNotes
            )
            if (success) {
                _uiState.update {
                    it.copy(
                        showEditDialog = false,
                        isSaving = false,
                        pleaseCallMe = st.editPleaseCallMe,
                        caregiverContact = st.editCaregiverContact,
                        phoneNumber = st.editPhoneNumber,
                        communicationStyle = st.editCommunicationStyle,
                        importantNotes = st.editImportantNotes
                    )
                }
            } else {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun resetState() {
        HelpfulInfoRepository.resetState()
        _uiState.value = HelpfulInformationUiState(
            pleaseCallMe = fallbackPatientCallName()
        )
        loadInfo()
    }
}
