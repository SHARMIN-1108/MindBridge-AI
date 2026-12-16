package com.example.mindbridge.data.repository

import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.SavePreferencesRequest
import com.example.mindbridge.ui.preferences.PreferenceItem
import com.example.mindbridge.ui.preferences.PreferencesUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Repository syncing Personal Preferences ("Things I Like") with PHP/MySQL user_preferences table
 * and device local cache.
 */
object PreferencesRepository {

    private const val TAG = "PreferencesRepo"

    private val _preferences = MutableStateFlow<List<PreferenceItem>>(PreferencesUiState.defaultPreferences())
    val preferences: StateFlow<List<PreferenceItem>> = _preferences.asStateFlow()

    fun resetState() {
        _preferences.value = PreferencesUiState.defaultPreferences()
    }

    private fun resolvePatientId(patientId: Int?): Int? {
        return patientId ?: if (MindBridgePrefs.isCaregiverRole()) {
            MindBridgePrefs.getActivePatientId()
        } else null
    }

    suspend fun loadPreferences(patientId: Int? = null): List<PreferenceItem> = withContext(Dispatchers.IO) {
        val targetId = resolvePatientId(patientId)
        try {
            val response = ApiClient.apiService.getPreferences(targetId)
            if (response.isSuccessful && response.body()?.success == true) {
                val body = response.body()!!
                val jsonStr = body.preferencesJson
                if (!jsonStr.isNullOrBlank()) {
                    val jsonObject = JSONObject(jsonStr)
                    val mergedList = PreferencesUiState.defaultPreferences().map { item ->
                        if (jsonObject.has(item.id)) {
                            item.copy(subtitle = jsonObject.optString(item.id, "").trim())
                        } else {
                            item.copy(subtitle = "")
                        }
                    }
                    _preferences.value = mergedList
                    MindBridgePrefs.savePersonalPreferencesJson(jsonStr)
                    return@withContext mergedList
                } else if (body.preferences != null) {
                    val p = body.preferences
                    val byId = mapOf(
                        "1" to (p.favoriteActivities ?: ""),
                        "2" to (p.favoriteMusic ?: ""),
                        "3" to (p.favoriteFoods ?: ""),
                        "4" to (p.hobbies ?: ""),
                        "5" to (p.familiarPlaces ?: ""),
                        "6" to (p.conversationTopics ?: "")
                    )
                    val jsonObject = JSONObject()
                    byId.forEach { (id, value) -> jsonObject.put(id, value.trim()) }

                    val mergedList = PreferencesUiState.defaultPreferences().map { item ->
                        item.copy(subtitle = byId[item.id]?.trim().orEmpty())
                    }
                    _preferences.value = mergedList
                    MindBridgePrefs.savePersonalPreferencesJson(jsonObject.toString())
                    return@withContext mergedList
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to load preferences from server: ${e.message}")
        }

        // Fallback to local cache
        val localJson = MindBridgePrefs.getPersonalPreferencesJson()
        if (!localJson.isNullOrBlank()) {
            try {
                val jsonObject = JSONObject(localJson)
                val list = PreferencesUiState.defaultPreferences().map { item ->
                    if (jsonObject.has(item.id)) {
                        item.copy(subtitle = jsonObject.optString(item.id, "").trim())
                    } else item.copy(subtitle = "")
                }
                _preferences.value = list
                return@withContext list
            } catch (_: Throwable) {}
        }

        val emptyDefaults = PreferencesUiState.defaultPreferences()
        _preferences.value = emptyDefaults
        emptyDefaults
    }

    suspend fun savePreferences(list: List<PreferenceItem>, patientId: Int? = null): Boolean = withContext(Dispatchers.IO) {
        val targetId = resolvePatientId(patientId)
        val jsonObject = JSONObject()
        var favActivities: String? = null
        var favMusic: String? = null
        var favFoods: String? = null
        var hobbies: String? = null
        var famPlaces: String? = null
        var convTopics: String? = null

        list.forEach { item ->
            jsonObject.put(item.id, item.subtitle)
            when (item.id) {
                "1", "activities" -> favActivities = item.subtitle
                "2", "music" -> favMusic = item.subtitle
                "3", "food" -> favFoods = item.subtitle
                "4", "hobbies" -> hobbies = item.subtitle
                "5", "places" -> famPlaces = item.subtitle
                "6", "topics" -> convTopics = item.subtitle
            }
        }

        val jsonString = jsonObject.toString()
        _preferences.value = list
        MindBridgePrefs.savePersonalPreferencesJson(jsonString)

        try {
            val req = SavePreferencesRequest(
                favoriteActivities = favActivities,
                favoriteMusic = favMusic,
                favoriteFoods = favFoods,
                hobbies = hobbies,
                familiarPlaces = famPlaces,
                conversationTopics = convTopics,
                preferencesJson = jsonString,
                patientId = targetId
            )
            val res = ApiClient.apiService.savePreferences(req)
            if (res.isSuccessful && res.body()?.success == true) {
                Log.d(TAG, "Preferences saved successfully to MySQL for user $targetId")
                return@withContext true
            } else {
                Log.w(TAG, "Failed saving preferences: HTTP ${res.code()}")
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Network exception saving preferences: ${e.message}")
        }
        false
    }
}
