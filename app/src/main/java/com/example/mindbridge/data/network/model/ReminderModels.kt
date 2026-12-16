package com.example.mindbridge.data.network.model

import com.google.gson.annotations.SerializedName

data class ReminderApiItem(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("timeOrDate") val timeOrDate: String? = null,
    @SerializedName("status") val status: String? = "To do",
    @SerializedName("detailedStatus") val detailedStatus: String? = null,
    @SerializedName("isCompleted") val isCompleted: Boolean = false,
    @SerializedName("isToday") val isToday: Boolean = true,
    @SerializedName("repeatType") val repeatType: String? = "None",
    @SerializedName("category") val category: String? = "today",
    @SerializedName("reminderDate") val reminderDate: String? = null,
    @SerializedName("reminderTime") val reminderTime: String? = null,
    @SerializedName("completedAt") val completedAt: String? = null,
    @SerializedName("completedTimestamp") val completedTimestamp: String? = null,
    @SerializedName("acknowledgedAt") val acknowledgedAt: String? = null,
    @SerializedName("acknowledgedBy") val acknowledgedBy: Int? = null
)

data class GetRemindersResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("dateText") val dateText: String? = null,
    @SerializedName("subtitleText") val subtitleText: String? = null,
    @SerializedName("reminders") val reminders: List<ReminderApiItem> = emptyList()
)

data class AddReminderRequest(
    @SerializedName("title") val title: String,
    @SerializedName("time") val time: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("isToday") val isToday: Boolean = true,
    @SerializedName("repeat_type") val repeatType: String? = "None",
    @SerializedName("patientId") val patientId: Int? = null
)

data class AddReminderResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("reminder") val reminder: ReminderApiItem? = null
)

data class EditReminderRequest(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("time") val time: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("repeat_type") val repeatType: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("patientId") val patientId: Int? = null
)

data class EditReminderResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("reminder") val reminder: ReminderApiItem? = null
)

data class ToggleReminderRequest(
    @SerializedName("id") val id: String,
    @SerializedName("patientId") val patientId: Int? = null
)

data class ToggleReminderResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("isCompleted") val isCompleted: Boolean = false,
    @SerializedName("status") val status: String? = null
)

data class AcknowledgeReminderRequest(
    @SerializedName("id") val id: String,
    @SerializedName("patientId") val patientId: Int? = null
)

data class AcknowledgeReminderResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("isCompleted") val isCompleted: Boolean = false,
    @SerializedName("status") val status: String? = null,
    @SerializedName("acknowledgedAt") val acknowledgedAt: String? = null,
    @SerializedName("acknowledgedBy") val acknowledgedBy: Int? = null
)

data class DeleteReminderRequest(
    @SerializedName("id") val id: String,
    @SerializedName("patientId") val patientId: Int? = null
)

data class DeleteReminderResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null
)
