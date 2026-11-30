package com.example.mindbridge.data.repository

import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.AddPhotoRequest
import com.example.mindbridge.data.network.model.DeletePhotoRequest
import com.example.mindbridge.ui.album.AlbumCategory
import com.example.mindbridge.ui.album.AlbumPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Family Album with PHP/MySQL family_album table.
 * Requires backend persistence confirmation before updating local state.
 */
object AlbumRepository {

    private val _photos = MutableStateFlow<List<AlbumPhoto>>(emptyList())
    val photos: StateFlow<List<AlbumPhoto>> = _photos.asStateFlow()

    fun resetState() {
        _photos.value = UserAccountDataStore.getAlbumPhotos()
    }

    suspend fun getPhotos(category: AlbumCategory? = null, patientId: Int? = null): List<AlbumPhoto> = withContext(Dispatchers.IO) {
        try {
            val catStr = category?.name
            val res = ApiClient.apiService.getPhotos(catStr, patientId)
            if (res.isSuccessful && res.body()?.success == true) {
                val list = res.body()?.photos?.map { dto ->
                    AlbumPhoto(
                        id = dto.id,
                        title = dto.title,
                        date = dto.date,
                        emojiThumb = dto.emojiThumb ?: "👥",
                        imageUri = dto.imageUrl,
                        category = category ?: AlbumCategory.MY_FAMILY,
                        isSelected = dto.isSelected
                    )
                } ?: emptyList()

                _photos.value = list
                UserAccountDataStore.saveAlbumPhotos(list)
                return@withContext list
            }
        } catch (_: Throwable) {}

        val cached = UserAccountDataStore.getAlbumPhotos()
        _photos.value = cached
        cached
    }

    suspend fun addPhoto(title: String, category: AlbumCategory, date: String? = null, personName: String? = null, imageUrl: String? = null, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val req = AddPhotoRequest(
                title = title,
                category = category.name,
                date = date,
                personName = personName,
                imageUrl = imageUrl,
                patientId = patientId
            )
            val res = ApiClient.apiService.addPhoto(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getPhotos(category, patientId)
                return@withContext true
            }
        } catch (_: Throwable) {}

        false
    }

    suspend fun deletePhoto(id: String, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.deletePhoto(DeletePhotoRequest(id = id, patientId = patientId))
            if (res.isSuccessful && res.body()?.success == true) {
                val updated = _photos.value.filter { it.id != id }
                _photos.value = updated
                UserAccountDataStore.saveAlbumPhotos(updated)
                return@withContext true
            }
            false
        } catch (_: Throwable) {
            false
        }
    }
}
