package com.example.mindbridge.ui.about

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel for About MindBridge AI Screen adhering to MVVM architecture.
 */
class AboutViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AboutUiState())
    val uiState: StateFlow<AboutUiState> = _uiState.asStateFlow()

    fun openLink(id: String) {
        when (id) {
            "1" -> _uiState.update {
                it.copy(
                    activeDialogTitle = "Terms of Use",
                    activeDialogContent = "MindBridge AI is designed to support everyday routines and memories at your own pace. All data is stored securely and privately for your personal use."
                )
            }
            "2" -> _uiState.update {
                it.copy(
                    activeDialogTitle = "Privacy Information",
                    activeDialogContent = "Your privacy is our priority. Example sharing choices and memory data are kept strictly private and secure to your account."
                )
            }
            "3" -> _uiState.update {
                it.copy(navigateToSupport = true)
            }
        }
    }

    fun closeDialog() {
        _uiState.update { it.copy(activeDialogTitle = null, activeDialogContent = "") }
    }

    fun resetNavigation() {
        _uiState.update { it.copy(navigateToSupport = false) }
    }

    fun resetState() {
        _uiState.value = AboutUiState()
    }
}
