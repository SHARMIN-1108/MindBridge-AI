package com.example.mindbridge.data.network

import com.example.mindbridge.data.network.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Retrofit API Service for MindBridge PHP Backend
 */
interface ApiService {

    @POST("auth/signup.php")
    suspend fun signup(
        @Body request: SignupRequest
    ): Response<SignupResponse>

    @POST("auth/login.php")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @POST("auth/logout.php")
    suspend fun logout(
        @Header("Authorization") authHeader: String? = null
    ): Response<ApiResponse>

    @POST("auth/forgot_password.php")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequest
    ): Response<ForgotPasswordResponse>

    @POST("auth/reset_password.php")
    suspend fun resetPassword(
        @Body request: ResetPasswordRequest
    ): Response<ApiResponse>

    @GET("profile/profile_fetch.php")
    suspend fun fetchProfile(
        @Header("Authorization") authHeader: String? = null,
        @Query("patient_id") patientId: Int? = null
    ): Response<ProfileResponse>

    @FormUrlEncoded
    @POST("profile/profile_edit.php")
    suspend fun updateProfile(
        @Field("name") name: String? = null,
        @Field("age") age: String? = null,
        @Field("patient_id") patientId: Int? = null,
        @Header("Authorization") authHeader: String? = null
    ): Response<ProfileResponse>

    @Multipart
    @POST("profile/profile_edit.php")
    suspend fun updateProfileWithPhoto(
        @Part("name") name: RequestBody? = null,
        @Part profileImage: MultipartBody.Part,
        @Header("Authorization") authHeader: String? = null
    ): Response<ProfileResponse>

    // Reminders
    @GET("reminders/get_reminders.php")
    suspend fun getReminders(
        @Query("patient_id") patientId: Int? = null
    ): Response<GetRemindersResponse>

    @POST("reminders/add_reminder.php")
    suspend fun addReminder(
        @Body request: AddReminderRequest
    ): Response<AddReminderResponse>

    @POST("reminders/toggle_reminder.php")
    suspend fun toggleReminder(
        @Body request: ToggleReminderRequest
    ): Response<ToggleReminderResponse>

    @POST("reminders/acknowledge_reminder.php")
    suspend fun acknowledgeReminder(
        @Body request: AcknowledgeReminderRequest
    ): Response<AcknowledgeReminderResponse>

    @POST("reminders/delete_reminder.php")
    suspend fun deleteReminder(
        @Body request: DeleteReminderRequest
    ): Response<DeleteReminderResponse>

    @POST("reminders/edit_reminder.php")
    suspend fun editReminder(
        @Body request: EditReminderRequest
    ): Response<EditReminderResponse>

    // Family Updates Feed
    @GET("familyupdates/get_updates.php")
    suspend fun getFamilyUpdates(
        @Query("patient_id") patientId: Int? = null
    ): Response<FamilyUpdatesResponse>

    // Daily Schedule / Routines
    @GET("schedule/get_schedule.php")
    suspend fun getSchedule(
        @Query("patient_id") patientId: Int? = null,
        @Query("date") date: String? = null
    ): Response<ScheduleResponse>

    @POST("schedule/add_item.php")
    suspend fun addScheduleItem(
        @Body request: AddScheduleRequest
    ): Response<AddScheduleResponse>

    @POST("schedule/toggle_item.php")
    suspend fun toggleScheduleItem(
        @Body request: ToggleScheduleRequest
    ): Response<ApiResponse>

    @POST("schedule/delete_item.php")
    suspend fun deleteScheduleItem(
        @Body request: DeleteScheduleRequest
    ): Response<ApiResponse>

    // Family Album
    @GET("album/get_photos.php")
    suspend fun getPhotos(
        @Query("category") category: String? = null,
        @Query("patient_id") patientId: Int? = null
    ): Response<AlbumPhotosResponse>

    @POST("album/add_photo.php")
    suspend fun addPhoto(
        @Body request: AddPhotoRequest
    ): Response<ApiResponse>

    @POST("album/delete_photo.php")
    suspend fun deletePhoto(
        @Body request: DeletePhotoRequest
    ): Response<ApiResponse>

    // Memories Library
    @GET("memories/get_memories.php")
    suspend fun getMemories(
        @Query("patient_id") patientId: Int? = null
    ): Response<MemoriesResponse>

    @GET("memories/get_memory_details.php")
    suspend fun getMemoryDetails(
        @Query("id") id: String? = null,
        @Query("patient_id") patientId: Int? = null
    ): Response<MemoryDetailResponse>

    @POST("memories/add_memory.php")
    suspend fun addMemory(
        @Body request: AddMemoryRequest
    ): Response<ApiResponse>

    @POST("memories/delete_memory.php")
    suspend fun deleteMemory(
        @Body request: DeleteMemoryRequest
    ): Response<ApiResponse>

    // Voice Memories
    @GET("voice/get_voice_memories.php")
    suspend fun getVoiceMemories(
        @Query("patient_id") patientId: Int? = null
    ): Response<VoiceMemoriesResponse>

    @POST("voice/add_voice_memory.php")
    suspend fun addVoiceMemory(
        @Body request: AddVoiceMemoryRequest
    ): Response<ApiResponse>

    @POST("voice/delete_voice_memory.php")
    suspend fun deleteVoiceMemory(
        @Body request: DeleteVoiceMemoryRequest
    ): Response<ApiResponse>

    // Safe Places
    @GET("places/get_places.php")
    suspend fun getPlaces(
        @Query("patient_id") patientId: Int? = null
    ): Response<PlacesResponse>

    @POST("places/add_place.php")
    suspend fun addPlace(
        @Body request: AddPlaceRequest
    ): Response<ApiResponse>

    @POST("places/delete_place.php")
    suspend fun deletePlace(
        @Body request: DeletePlaceRequest
    ): Response<ApiResponse>

    // Personal Preferences ("Things I Like")
    @GET("preferences/get_preferences.php")
    suspend fun getPreferences(
        @Query("patient_id") patientId: Int? = null
    ): Response<com.example.mindbridge.data.network.model.GetPreferencesResponse>

    @POST("preferences/save_preferences.php")
    suspend fun savePreferences(
        @Body request: com.example.mindbridge.data.network.model.SavePreferencesRequest
    ): Response<com.example.mindbridge.data.network.model.SavePreferencesResponse>

    // Daily Mood Check-In
    @GET("dailycheckin/get_today.php")
    suspend fun getDailyCheckIn(
        @Query("patient_id") patientId: Int? = null
    ): Response<DailyCheckInResponse>

    @POST("dailycheckin/save_checkin.php")
    suspend fun saveDailyCheckIn(
        @Body request: SaveCheckInRequest
    ): Response<ApiResponse>

    // Important Information
    @GET("helpfulinformation/get_info.php")
    suspend fun getHelpfulInfo(
        @Query("patient_id") patientId: Int? = null
    ): Response<HelpfulInfoResponse>

    @POST("helpfulinformation/save_info.php")
    suspend fun saveHelpfulInfo(
        @Body request: SaveHelpfulInfoRequest
    ): Response<ApiResponse>

    // Important People (Family Members)
    @GET("importantpeople/get_people.php")
    suspend fun getImportantPeople(
        @Query("patient_id") patientId: Int? = null
    ): Response<ImportantPeopleResponse>

    @POST("importantpeople/add_person.php")
    suspend fun addImportantPerson(
        @Body request: AddPersonRequest
    ): Response<ApiResponse>

    @POST("importantpeople/edit_person.php")
    suspend fun editImportantPerson(
        @Body request: EditPersonRequest
    ): Response<ApiResponse>

    @POST("importantpeople/delete_person.php")
    suspend fun deleteImportantPerson(
        @Body request: DeletePersonRequest
    ): Response<ApiResponse>

    // Caregiver Overview & Link Requests
    @GET("caregiver/get_overview.php")
    suspend fun getCaregiverOverview(
        @Query("patient_id") patientId: Int? = null
    ): Response<CaregiverOverviewResponse>

    @GET("caregiver/get_medications.php")
    suspend fun getCaregiverMedications(
        @Query("patient_id") patientId: Int? = null
    ): Response<CaregiverMedicationsResponse>

    @POST("caregiver/add_medication.php")
    suspend fun addMedication(
        @Body request: AddMedicationRequest
    ): Response<AddMedicationResponse>

    @POST("caregiver/delete_medication.php")
    suspend fun deleteMedication(
        @Body request: DeleteMedicationRequest
    ): Response<ApiResponse>

    @POST("medications/record_dose.php")
    suspend fun recordMedicationDose(
        @Body request: RecordDoseRequest
    ): Response<ApiResponse>

    @GET("caregiver/get_appointments.php")
    suspend fun getCaregiverAppointments(
        @Query("patient_id") patientId: Int? = null
    ): Response<CaregiverAppointmentsResponse>

    @GET("progress/get_progress.php")
    suspend fun getProgress(
        @Query("patient_id") patientId: Int? = null
    ): Response<ProgressApiResponse>

    @POST("progress/save_game_score.php")
    suspend fun saveGameScore(
        @Body request: SaveGameScoreRequest
    ): Response<ApiResponse>

    @POST("caregiver/request_link.php")
    suspend fun requestCaregiverLink(
        @Body request: RequestCaregiverLinkRequest
    ): Response<ApiResponse>

    @GET("family/get_connections.php")
    suspend fun getCaregiverConnections(): Response<CaregiverConnectionsResponse>

    @POST("family/update_connection_status.php")
    suspend fun updateConnectionStatus(
        @Body request: UpdateConnectionStatusRequest
    ): Response<ApiResponse>

    @GET("privacy/get_settings.php")
    suspend fun getPrivacySettings(): Response<PrivacySettingsResponse>

    @GET("support/get_support.php")
    suspend fun getSupportInfo(
        @Query("patient_id") patientId: Int? = null
    ): Response<SupportInfoResponse>

    @POST("support/trigger_emergency.php")
    suspend fun triggerEmergency(
        @Body request: TriggerEmergencyRequest
    ): Response<TriggerEmergencyResponse>

    // Notifications & Device Tokens
    @POST("notifications/register_token.php")
    suspend fun registerDeviceToken(
        @Body request: RegisterTokenRequest
    ): Response<ApiResponse>

    @POST("notifications/unregister_token.php")
    suspend fun unregisterDeviceToken(
        @Body request: UnregisterTokenRequest
    ): Response<ApiResponse>

    @GET("notifications/get_notifications.php")
    suspend fun getNotifications(): Response<GetNotificationsResponse>

    @GET("notifications/get_due_alarms.php")
    suspend fun getDueAlarms(): Response<GetNotificationsResponse>

    @POST("notifications/mark_read.php")
    suspend fun markNotificationRead(
        @Body request: MarkReadRequest
    ): Response<ApiResponse>

    @POST("notifications/delete_notification.php")
    suspend fun deleteNotification(
        @Body request: DeleteNotificationRequest
    ): Response<ApiResponse>

    // AI Companion Endpoints
    @GET("companion/chat.php")
    suspend fun getCompanionState(): Response<com.example.mindbridge.data.network.model.CompanionChatResponse>

    @POST("companion/chat.php")
    suspend fun sendCompanionMessage(
        @Body request: com.example.mindbridge.data.network.model.CompanionChatRequest
    ): Response<com.example.mindbridge.data.network.model.CompanionChatResponse>

    @GET("ai/get_recommendations.php")
    suspend fun getAiRecommendations(
        @Query("patient_id") patientId: Int? = null
    ): Response<com.example.mindbridge.data.network.model.GetAiRecommendationsResponse>

    @POST("ai/retrieve_knowledge.php")
    suspend fun retrieveKnowledge(
        @Body request: com.example.mindbridge.data.network.model.RetrieveKnowledgeRequest
    ): Response<com.example.mindbridge.data.network.model.RetrieveKnowledgeResponse>
}
