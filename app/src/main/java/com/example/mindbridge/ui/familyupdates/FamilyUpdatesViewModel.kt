package com.example.mindbridge.ui.familyupdates

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.ApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Family Updates Screen adhering to MVVM architecture.
 */
class FamilyUpdatesViewModel(
    private val apiService: ApiService = ApiClient.apiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilyUpdatesUiState())
    val uiState: StateFlow<FamilyUpdatesUiState> = _uiState.asStateFlow()

    init {
        refreshUpdates()
    }

    fun refreshUpdates() {
        viewModelScope.launch {
            try {
                val response = apiService.getFamilyUpdates()
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.success) {
                        val mapped = body.feedItems.map { apiItem ->
                            when (apiItem.type) {
                                "AudioUpdate" -> FeedItem.AudioUpdate(
                                    id = apiItem.id,
                                    title = apiItem.title,
                                    details = apiItem.details,
                                    icon = apiItem.icon ?: "🎤"
                                )
                                "CallUpdate" -> FeedItem.CallUpdate(
                                    id = apiItem.id,
                                    title = apiItem.title,
                                    details = apiItem.details,
                                    icon = apiItem.icon ?: "📞"
                                )
                                else -> FeedItem.PhotoUpdate(
                                    id = apiItem.id,
                                    title = apiItem.title,
                                    senderAndDate = apiItem.senderAndDate,
                                    message = apiItem.details
                                )
                            }
                        }
                        _uiState.update {
                            it.copy(
                                feedItems = mapped,
                                subtitle = body.subtitle ?: it.subtitle,
                                feedHeader = body.feedHeader ?: it.feedHeader,
                                showEmptyState = mapped.isEmpty()
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("FamilyUpdatesViewModel", "Failed to fetch family updates: ${e.message}")
            }
        }
    }

    fun openUpdate(id: String) {
        // Open update action
    }

    fun resetState() {
        _uiState.value = FamilyUpdatesUiState()
        refreshUpdates()
    }
}
