package com.example.mindbridge.data.repository

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.*
import com.example.mindbridge.ui.reminders.ReminderItem
import com.example.mindbridge.ui.schedule.RoutineItem
import com.example.mindbridge.ui.schedule.RoutinePeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Singleton repository syncing Caregiver dashboard, connections, and privacy with PHP backend.
 */
object CaregiverRepository {

    private val _overview = MutableStateFlow<CaregiverOverviewDto?>(null)
    val overview: StateFlow<CaregiverOverviewDto?> = _overview.asStateFlow()

    private val _approvedPatients = MutableStateFlow<List<CaregiverPatientDto>>(emptyList())
    val approvedPatients: StateFlow<List<CaregiverPatientDto>> = _approvedPatients.asStateFlow()

    private val _hasApprovedPatient = MutableStateFlow(true)
    val hasApprovedPatient: StateFlow<Boolean> = _hasApprovedPatient.asStateFlow()

    private val _medications = MutableStateFlow<List<CaregiverMedicationItem>>(emptyList())
    val medications: StateFlow<List<CaregiverMedicationItem>> = _medications.asStateFlow()

    private val _appointments = MutableStateFlow<List<CaregiverAppointmentItem>>(emptyList())
    val appointments: StateFlow<List<CaregiverAppointmentItem>> = _appointments.asStateFlow()

    private val _connections = MutableStateFlow<List<CaregiverConnectionDto>>(emptyList())
    val connections: StateFlow<List<CaregiverConnectionDto>> = _connections.asStateFlow()

    private val _privacySettings = MutableStateFlow<PrivacySettingsResponse?>(null)
    val privacySettings: StateFlow<PrivacySettingsResponse?> = _privacySettings.asStateFlow()

    fun resetState() {
        _overview.value = null
        _approvedPatients.value = emptyList()
        _hasApprovedPatient.value = true
        _medications.value = emptyList()
        _appointments.value = emptyList()
        _connections.value = emptyList()
        _privacySettings.value = null
    }

    suspend fun getCaregiverOverview(patientId: Int? = null): CaregiverOverviewResponse? = withContext(Dispatchers.IO) {
        try {
            val targetId = patientId ?: MindBridgePrefs.getActivePatientId()
            val res = ApiClient.apiService.getCaregiverOverview(targetId)
            if (res.isSuccessful && res.body()?.success == true) {
                val body = res.body()!!
                _overview.value = body.overview
                _approvedPatients.value = body.approvedPatients
                _hasApprovedPatient.value = body.hasApprovedPatient
                if (body.patientId != null && body.patientId > 0) {
                    MindBridgePrefs.saveActivePatientId(body.patientId)
                }
                val resolvedName = body.overview?.memberName?.takeIf {
                    it.isNotBlank() && !it.equals("Patient", ignoreCase = true) && !it.equals("Caregiver", ignoreCase = true)
                } ?: body.approvedPatients.find { it.patientId == body.patientId }?.patientName
                  ?: body.approvedPatients.firstOrNull()?.patientName

                if (!resolvedName.isNullOrBlank()) {
                    MindBridgePrefs.saveActivePatientName(resolvedName)
                }
                val resolvedRole = body.overview?.memberRole?.takeIf { it.isNotBlank() } ?: "Patient"
                MindBridgePrefs.saveActivePatientRole(resolvedRole)
                return@withContext body
            }
        } catch (_: Throwable) {}
        null
    }

    private val gson = com.google.gson.Gson()

    private fun loadLocalMedications(): List<CaregiverMedicationItem> {
        val json = MindBridgePrefs.getLocalMedicationsJson() ?: return emptyList()
        return try {
            val type = object : com.google.gson.reflect.TypeToken<List<CaregiverMedicationItem>>() {}.type
            gson.fromJson<List<CaregiverMedicationItem>>(json, type) ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun persistLocalMedications(list: List<CaregiverMedicationItem>) {
        try {
            MindBridgePrefs.saveLocalMedicationsJson(gson.toJson(list))
        } catch (_: Throwable) {}
    }

    suspend fun getMedications(patientId: Int? = null): List<CaregiverMedicationItem> = withContext(Dispatchers.IO) {
        val localList = loadLocalMedications()
        if (_medications.value.isEmpty() && localList.isNotEmpty()) {
            _medications.value = localList
        }
        try {
            val targetId = patientId ?: MindBridgePrefs.getActivePatientId()
            val res = ApiClient.apiService.getCaregiverMedications(targetId)
            if (res.isSuccessful && res.body()?.success == true) {
                val remoteList = res.body()?.medications ?: emptyList()
                val merged = (remoteList + localList).distinctBy { if (it.id.isNotBlank()) it.id else it.name.trim().lowercase() }
                persistLocalMedications(merged)
                _medications.value = merged
                return@withContext merged
            }
        } catch (_: Throwable) {}

        val result = if (_medications.value.isNotEmpty()) _medications.value else localList
        _medications.value = result
        result
    }

    suspend fun addMedication(
        name: String,
        dosage: String,
        time: String,
        frequency: String,
        instructions: String?,
        patientId: Int? = null
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val localId = "med_" + System.currentTimeMillis()
        val localItem = CaregiverMedicationItem(
            id = localId,
            name = name.trim(),
            dosage = dosage.trim(),
            scheduleTime = time.trim(),
            instructions = instructions?.trim(),
            status = "Not Confirmed",
            doseStatus = "Not Confirmed"
        )
        // 1. Immediately save locally so it's instantly available and visible
        val currentList = loadLocalMedications().toMutableList()
        currentList.add(0, localItem)
        persistLocalMedications(currentList)
        _medications.value = currentList

        // Also add to UserAccountDataStore (Reminders & Schedule screens) so it appears in its particular screens!
        try {
            val reminders = UserAccountDataStore.getReminders().toMutableList()
            reminders.removeAll { it.id == "med_$localId" || it.id == localId }
            reminders.add(
                0,
                ReminderItem(
                    id = "med_$localId",
                    title = "💊 Take ${name.trim()} (${dosage.trim()})",
                    timeOrDate = time.trim(),
                    status = "To do",
                    isCompleted = false,
                    isToday = true,
                    repeatType = frequency.trim(),
                    category = "today",
                    detailedStatus = instructions?.trim() ?: "Prescribed medication"
                )
            )
            UserAccountDataStore.saveReminders(reminders)

            val period = if (time.contains("PM", ignoreCase = true) && !time.startsWith("12")) {
                if (time.startsWith("5") || time.startsWith("6") || time.startsWith("7") || time.startsWith("8") || time.startsWith("9")) RoutinePeriod.EVENING else RoutinePeriod.AFTERNOON
            } else RoutinePeriod.MORNING
            val routines = UserAccountDataStore.getRoutines().toMutableList()
            routines.removeAll { it.id == "med_$localId" || it.id == localId }
            routines.add(
                0,
                RoutineItem(
                    id = "med_$localId",
                    time = time.trim(),
                    title = "💊 ${name.trim()} (${dosage.trim()})",
                    period = period,
                    isCompleted = false,
                    subtitle = instructions?.trim() ?: "Medication schedule"
                )
            )
            UserAccountDataStore.saveRoutines(routines)
        } catch (_: Throwable) {}

        // Schedule local reminder alarm
        try {
            com.example.mindbridge.utils.AlarmScheduler.scheduleTaskAlarm(
                context = com.example.mindbridge.MindBridgeApp.context,
                taskId = localId,
                taskType = "medication",
                title = "💊 Medication Due: ${name.trim()}",
                message = "Time for your prescribed medication: ${name.trim()} (${dosage.trim()})",
                timeString = time.trim()
            )
        } catch (_: Throwable) {}

        // 2. Sync to server in background
        try {
            val targetId = patientId ?: MindBridgePrefs.getActivePatientId()
            val req = AddMedicationRequest(
                name = name.trim(),
                dosage = dosage.trim(),
                time = time.trim(),
                frequency = frequency.trim(),
                instructions = instructions?.trim(),
                patientId = targetId
            )
            val res = ApiClient.apiService.addMedication(req)
            if (res.isSuccessful && res.body()?.success == true) {
                val remoteId = res.body()?.id ?: res.body()?.medication?.id ?: localId
                val updatedList = currentList.map {
                    if (it.id == localId) it.copy(id = remoteId) else it
                }
                persistLocalMedications(updatedList)
                _medications.value = updatedList
                try { getCaregiverOverview(targetId) } catch (_: Throwable) {}
                return@withContext Pair(true, res.body()?.message ?: "Medication prescription added successfully")
            }
        } catch (_: Throwable) {}

        Pair(true, "Medication prescription added successfully")
    }

    suspend fun deleteMedication(medicationId: String, patientId: Int? = null): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        // 1. Immediately remove from local list
        val currentList = loadLocalMedications().filter { it.id != medicationId }
        persistLocalMedications(currentList)
        _medications.value = currentList

        // Also remove from UserAccountDataStore (Reminders & Schedule screens)
        try {
            val reminders = UserAccountDataStore.getReminders().filter { it.id != "med_$medicationId" && it.id != medicationId }
            UserAccountDataStore.saveReminders(reminders)
            val routines = UserAccountDataStore.getRoutines().filter { it.id != "med_$medicationId" && it.id != medicationId }
            UserAccountDataStore.saveRoutines(routines)
        } catch (_: Throwable) {}

        try {
            com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                context = com.example.mindbridge.MindBridgeApp.context,
                taskId = medicationId,
                taskType = "medication"
            )
            com.example.mindbridge.utils.AlarmScheduler.cancelTaskAlarm(
                context = com.example.mindbridge.MindBridgeApp.context,
                taskId = "med_$medicationId",
                taskType = "medication"
            )
        } catch (_: Throwable) {}

        // 2. Sync deletion to server
        try {
            val targetId = patientId ?: MindBridgePrefs.getActivePatientId()
            val req = DeleteMedicationRequest(id = medicationId, patientId = targetId)
            ApiClient.apiService.deleteMedication(req)
            try { getCaregiverOverview(targetId) } catch (_: Throwable) {}
        } catch (_: Throwable) {}

        Pair(true, "Medication deleted successfully")
    }

    suspend fun getAppointments(patientId: Int? = null): List<CaregiverAppointmentItem> = withContext(Dispatchers.IO) {
        try {
            val targetId = patientId ?: MindBridgePrefs.getActivePatientId()
            val res = ApiClient.apiService.getCaregiverAppointments(targetId)
            if (res.isSuccessful && res.body()?.success == true) {
                val list = res.body()?.appointments ?: emptyList()
                _appointments.value = list
                return@withContext list
            }
        } catch (_: Throwable) {}
        _appointments.value
    }

    suspend fun requestCaregiverLink(patientEmail: String, relationship: String = "Caregiver"): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val req = RequestCaregiverLinkRequest(patientEmail = patientEmail.trim(), relationship = relationship.trim())
            val res = ApiClient.apiService.requestCaregiverLink(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getCaregiverConnections()
                return@withContext Pair(true, res.body()?.message ?: "Connection request sent to patient for approval")
            } else {
                val errorMsg = res.errorBody()?.string() ?: res.body()?.message ?: "Failed to send connection request"
                val parsed = try {
                    com.google.gson.JsonParser.parseString(errorMsg).asJsonObject.get("message").asString
                } catch (_: Throwable) {
                    errorMsg
                }
                return@withContext Pair(false, parsed)
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: "Connection request failed")
        }
    }

    suspend fun getCaregiverConnections(): List<CaregiverConnectionDto> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.getCaregiverConnections()
            if (res.isSuccessful && res.body()?.success == true) {
                val list = res.body()?.connections ?: emptyList()
                _connections.value = list
                return@withContext list
            }
        } catch (_: Throwable) {}
        _connections.value
    }

    suspend fun updateConnectionStatus(connectionId: String?, caregiverId: Int?, status: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val req = UpdateConnectionStatusRequest(connectionId = connectionId, caregiverId = caregiverId, status = status)
            val res = ApiClient.apiService.updateConnectionStatus(req)
            if (res.isSuccessful && res.body()?.success == true) {
                getCaregiverConnections()
                getPrivacySettings()
                return@withContext Pair(true, res.body()?.message ?: "Connection status updated to $status")
            } else {
                val errorMsg = res.errorBody()?.string() ?: res.body()?.message ?: "Failed to update connection"
                val parsed = try {
                    com.google.gson.JsonParser.parseString(errorMsg).asJsonObject.get("message").asString
                } catch (_: Throwable) {
                    errorMsg
                }
                return@withContext Pair(false, parsed)
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: "Update failed")
        }
    }

    suspend fun getPrivacySettings(): PrivacySettingsResponse? = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.apiService.getPrivacySettings()
            if (res.isSuccessful && res.body()?.success == true) {
                _privacySettings.value = res.body()
                return@withContext res.body()
            }
        } catch (_: Throwable) {}
        _privacySettings.value
    }
}
