package com.example.mindbridge.data.repository

import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.AddPlaceRequest
import com.example.mindbridge.data.network.model.DeletePlaceRequest
import com.example.mindbridge.ui.places.PlaceItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Safe Places with PHP/MySQL safe_places table.
 */
object PlacesRepository {

    private val _places = MutableStateFlow<List<PlaceItem>>(emptyList())
    val places: StateFlow<List<PlaceItem>> = _places.asStateFlow()

    fun resetState() {
        _places.value = emptyList()
    }

    suspend fun getPlaces(patientId: Int? = null): List<PlaceItem> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.getPlaces(patientId)
            if (res.isSuccessful && res.body()?.success == true) {
                val list = res.body()?.places?.map { dto ->
                    PlaceItem(
                        id = dto.id,
                        title = dto.title,
                        description = dto.description,
                        iconEmoji = dto.iconEmoji ?: "🏡"
                    )
                } ?: emptyList()

                _places.value = list
                return@withContext list
            }
        } catch (_: Throwable) {}

        _places.value
    }

    suspend fun addPlace(title: String, description: String, address: String? = null, iconEmoji: String? = "🏡", patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = AddPlaceRequest(
                title = title,
                description = description,
                address = address,
                iconEmoji = iconEmoji,
                patientId = patientId
            )
            val res = ApiClient.apiService.addPlace(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getPlaces(patientId)
                return@withContext true
            }
        } catch (_: Throwable) {}
        false
    }

    suspend fun deletePlace(id: String, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        val updated = _places.value.filter { it.id != id }
        _places.value = updated

        try {
            val res = ApiClient.apiService.deletePlace(DeletePlaceRequest(id = id, patientId = patientId))
            res.isSuccessful
        } catch (_: Throwable) {
            true
        }
    }
}

