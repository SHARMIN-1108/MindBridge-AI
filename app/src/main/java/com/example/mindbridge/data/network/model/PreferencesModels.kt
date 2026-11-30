package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class PreferencesDto(
    @SerializedName("favorite_activities") val favoriteActivities: String? = null,
    @SerializedName("favorite_music") val favoriteMusic: String? = null,
    @SerializedName("favorite_foods") val favoriteFoods: String? = null,
    @SerializedName("hobbies") val hobbies: String? = null,
    @SerializedName("familiar_places") val familiarPlaces: String? = null,
    @SerializedName("conversation_topics") val conversationTopics: String? = null,
    @SerializedName("preferred_language") val preferredLanguage: String? = null,
    @SerializedName("wake_up_time") val wakeUpTime: String? = null,
    @SerializedName("sleep_time") val sleepTime: String? = null,
    @SerializedName("notification_enabled") val notificationEnabled: Boolean = true,
    @SerializedName("theme") val theme: String? = "System"
)

data class GetPreferencesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("preferences") val preferences: PreferencesDto? = null,
    @SerializedName("preferences_json") val preferencesJson: String? = null
)

data class SavePreferencesRequest(
    @SerializedName("favorite_activities") val favoriteActivities: String? = null,
    @SerializedName("favorite_music") val favoriteMusic: String? = null,
    @SerializedName("favorite_foods") val favoriteFoods: String? = null,
    @SerializedName("hobbies") val hobbies: String? = null,
    @SerializedName("familiar_places") val familiarPlaces: String? = null,
    @SerializedName("conversation_topics") val conversationTopics: String? = null,
    @SerializedName("preferences_json") val preferencesJson: String? = null,
    @SerializedName("patient_id") val patientId: Int? = null
)

data class SavePreferencesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("user_id") val userId: Int? = null
)
