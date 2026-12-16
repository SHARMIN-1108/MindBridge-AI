package com.example.mindbridge.ui.caregiver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.CaregiverMedicationItem
import com.example.mindbridge.data.repository.CaregiverRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel for the Caregiver Overview Screen adhering to MVVM architecture.
 */
class CaregiverViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CaregiverUiState())
    val uiState: StateFlow<CaregiverUiState> = _uiState.asStateFlow()
    private var autoRefreshJob: kotlinx.coroutines.Job? = null

    init {
        refreshUser()
        startAutoRefresh()
        viewModelScope.launch {
            val meds = CaregiverRepository.getMedications()
            _uiState.update { it.copy(medications = meds) }
        }
    }

    private fun startAutoRefresh() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                val currentTargetPid = MindBridgePrefs.getActivePatientId()
                CaregiverRepository.getCaregiverOverview(currentTargetPid)?.let { overviewResponse ->
                    if (overviewResponse.success) {
                        val overview = overviewResponse.overview
                        val cachedPatient = CaregiverRepository.approvedPatients.value.find { it.patientId == overviewResponse.patientId }
                        val rawName = overview?.memberName?.trim()
                        val patientName = if (!rawName.isNullOrBlank() && !rawName.equals("Patient", ignoreCase = true) && !rawName.equals("Caregiver", ignoreCase = true) && !rawName.equals("No Approved Patient Linked", ignoreCase = true)) {
                            rawName
                        } else {
                            cachedPatient?.patientName
                                ?: MindBridgePrefs.getActivePatientName()
                                ?: "Patient"
                        }
                        if (patientName != "Patient") {
                            MindBridgePrefs.saveActivePatientName(patientName)
                        }

                        val rawMemberRole = overview?.memberRole?.trim()
                        val patientRole = if (rawMemberRole.isNullOrBlank() ||
                            rawMemberRole.equals("caregiver", ignoreCase = true) ||
                            rawMemberRole.equals("family caregiver", ignoreCase = true) ||
                            rawMemberRole.equals("family_caregiver", ignoreCase = true)) {
                            cachedPatient?.role ?: MindBridgePrefs.getActivePatientRole() ?: "Patient"
                        } else {
                            rawMemberRole
                        }
                        MindBridgePrefs.saveActivePatientRole(patientRole)

                        _uiState.update { st ->
                            st.copy(
                                memberName = patientName,
                                memberRole = patientRole,
                                footerText = overview?.footerText?.ifBlank { st.footerText } ?: st.footerText,
                                hasApprovedPatient = overviewResponse.hasApprovedPatient,
                                activePatientId = overviewResponse.patientId,
                                approvedPatients = overviewResponse.approvedPatients,
                                metrics = overview?.metrics,
                                recentMoments = if (!overview?.recentMoments.isNullOrEmpty()) {
                                    overview.recentMoments.filter { m -> m.isNotBlank() }
                                } else if (!overview?.recentUpdates.isNullOrBlank()) {
                                    listOf(overview.recentUpdates)
                                } else st.recentMoments
                            )
                        }

                        if (overviewResponse.hasApprovedPatient && overviewResponse.patientId != null) {
                            val meds = CaregiverRepository.getMedications(overviewResponse.patientId)
                            val appts = CaregiverRepository.getAppointments(overviewResponse.patientId)
                            _uiState.update { st ->
                                st.copy(
                                    medications = meds,
                                    appointments = appts
                                )
                            }
                            loadCognitiveProgressForPatient(overviewResponse.patientId)
                        } else {
                            clearCognitiveProgress()
                        }
                    }
                }
            }
        }
    }

    fun loadOverviewData() {
        refreshUser()
    }

    fun selectPatient(patientId: Int) {
        val previousPid = MindBridgePrefs.getActivePatientId()
        if (previousPid != null && previousPid != patientId) {
            MindBridgePrefs.saveLocalMedicationsJson("")
            UserAccountDataStore.saveReminders(emptyList())
        }
        MindBridgePrefs.saveActivePatientId(patientId)
        val selected = _uiState.value.approvedPatients.find { it.patientId == patientId }
            ?: CaregiverRepository.approvedPatients.value.find { it.patientId == patientId }
        if (selected != null) {
            MindBridgePrefs.saveActivePatientName(selected.patientName)
            MindBridgePrefs.saveActivePatientRole(selected.role)
            _uiState.update { 
                it.copy(
                    activePatientId = patientId, 
                    memberName = selected.patientName,
                    memberRole = selected.role ?: "Patient",
                    showPatientSelectDialog = false
                ) 
            }
        } else {
            _uiState.update { it.copy(activePatientId = patientId, showPatientSelectDialog = false) }
        }
        refreshUser()
    }

    fun refreshUser() {
        val targetPatientId = MindBridgePrefs.getActivePatientId()
        val cachedPatient = CaregiverRepository.approvedPatients.value.find { it.patientId == targetPatientId }
            ?: CaregiverRepository.approvedPatients.value.firstOrNull()

        val initialPatientName = cachedPatient?.patientName
            ?: MindBridgePrefs.getActivePatientName()
            ?: _uiState.value.memberName.takeIf { !it.equals("Patient", ignoreCase = true) && !it.equals("Caregiver", ignoreCase = true) && it != UserSessionManager.currentUserFullName && it.isNotBlank() }
            ?: "Patient"
        val initialPatientRole = cachedPatient?.role
            ?: MindBridgePrefs.getActivePatientRole()
            ?: "Patient"

        val routines = UserAccountDataStore.getRoutines()
        val reminders = UserAccountDataStore.getReminders()

        val moments = mutableListOf<String>()
        if (routines.any { it.isCompleted }) {
            moments.add("Completed ${routines.count { it.isCompleted }} routines today.")
        }
        if (reminders.any { it.isCompleted }) {
            moments.add("Completed ${reminders.count { it.isCompleted }} reminders today.")
        }

        val upcoming = routines.filter { !it.isCompleted }.map { "${it.time} · ${it.title}" }

        _uiState.update {
            it.copy(
                memberName = initialPatientName,
                memberRole = initialPatientRole,
                footerText = "Summary of app activity for $initialPatientName. Review sharing choices together.",
                recentMoments = moments,
                upcomingItems = upcoming,
                isLoading = true
            )
        }

        viewModelScope.launch {
            val currentTargetPid = MindBridgePrefs.getActivePatientId()
            val overviewResponse = CaregiverRepository.getCaregiverOverview(currentTargetPid)
            if (overviewResponse != null && overviewResponse.success) {
                val overview = overviewResponse.overview
                val rawName = overview?.memberName?.trim()
                val patientName = if (!rawName.isNullOrBlank() && !rawName.equals("Patient", ignoreCase = true) && !rawName.equals("Caregiver", ignoreCase = true) && !rawName.equals("No Approved Patient Linked", ignoreCase = true)) {
                    rawName
                } else {
                    cachedPatient?.patientName
                        ?: MindBridgePrefs.getActivePatientName()
                        ?: "Patient"
                }
                if (patientName != "Patient") {
                    MindBridgePrefs.saveActivePatientName(patientName)
                }

                val rawMemberRole = overview?.memberRole?.trim()
                val patientRole = if (rawMemberRole.isNullOrBlank() ||
                    rawMemberRole.equals("caregiver", ignoreCase = true) ||
                    rawMemberRole.equals("family caregiver", ignoreCase = true) ||
                    rawMemberRole.equals("family_caregiver", ignoreCase = true)) {
                    cachedPatient?.role ?: MindBridgePrefs.getActivePatientRole() ?: "Patient"
                } else {
                    rawMemberRole
                }
                MindBridgePrefs.saveActivePatientRole(patientRole)

                _uiState.update { st ->
                    st.copy(
                        memberName = patientName,
                        memberRole = patientRole,
                        footerText = overview?.footerText?.ifBlank { st.footerText } ?: st.footerText,
                        hasApprovedPatient = overviewResponse.hasApprovedPatient,
                        activePatientId = overviewResponse.patientId,
                        approvedPatients = overviewResponse.approvedPatients,
                        metrics = overview?.metrics,
                        recentMoments = if (!overview?.recentMoments.isNullOrEmpty()) {
                            overview.recentMoments.filter { m -> m.isNotBlank() }
                        } else if (!overview?.recentUpdates.isNullOrBlank()) {
                            listOf(overview.recentUpdates)
                        } else st.recentMoments
                    )
                }

                // If patient is approved, fetch medications and appointments
                if (overviewResponse.hasApprovedPatient && overviewResponse.patientId != null) {
                    val meds = CaregiverRepository.getMedications(overviewResponse.patientId)
                    val appts = CaregiverRepository.getAppointments(overviewResponse.patientId)
                    _uiState.update { st ->
                        st.copy(
                            medications = meds,
                            appointments = appts
                        )
                    }
                    loadCognitiveProgressForPatient(overviewResponse.patientId)
                } else {
                    clearCognitiveProgress()
                }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun openMedicationDialog() {
        _uiState.update { it.copy(showMedicationDialog = true) }
        viewModelScope.launch {
            val meds = CaregiverRepository.getMedications(MindBridgePrefs.getActivePatientId())
            _uiState.update { it.copy(medications = meds) }
        }
    }

    fun closeMedicationDialog() {
        _uiState.update { it.copy(showMedicationDialog = false) }
    }

    fun openAddMedicationDialog() {
        _uiState.update {
            it.copy(
                showAddMedicationDialog = true,
                newMedicineName = "",
                newDosage = "",
                newMedicineTime = "08:00 AM",
                newFrequency = "Once a Day",
                newInstructions = "",
                medicationSaveError = null,
                isSavingMedication = false
            )
        }
    }

    fun closeAddMedicationDialog() {
        _uiState.update { it.copy(showAddMedicationDialog = false, medicationSaveError = null) }
    }

    fun onMedicineNameChanged(name: String) {
        _uiState.update { it.copy(newMedicineName = name, medicationSaveError = null) }
    }

    fun onDosageChanged(dosage: String) {
        _uiState.update { it.copy(newDosage = dosage) }
    }

    fun onMedicineTimeChanged(time: String) {
        _uiState.update { it.copy(newMedicineTime = time) }
    }

    fun onFrequencyChanged(frequency: String) {
        _uiState.update { it.copy(newFrequency = frequency) }
    }

    fun onInstructionsChanged(instructions: String) {
        _uiState.update { it.copy(newInstructions = instructions) }
    }

    fun saveNewMedication() {
        val state = _uiState.value
        val name = state.newMedicineName.trim()
        if (name.isBlank()) {
            _uiState.update { it.copy(medicationSaveError = "Please enter medication name") }
            return
        }
        val dosage = state.newDosage.trim().ifBlank { "As prescribed" }
        val time = state.newMedicineTime.trim().ifBlank { "08:00 AM" }
        val frequency = state.newFrequency.trim().ifBlank { "Once a Day" }
        val instructions = state.newInstructions.trim()

        _uiState.update { it.copy(isSavingMedication = true, medicationSaveError = null) }
        val targetPatientId = state.activePatientId ?: MindBridgePrefs.getActivePatientId()

        viewModelScope.launch {
            val (success, message) = CaregiverRepository.addMedication(
                name = name,
                dosage = dosage,
                time = time,
                frequency = frequency,
                instructions = instructions.ifBlank { null },
                patientId = targetPatientId
            )
            val updatedMeds = CaregiverRepository.getMedications(targetPatientId)
            _uiState.update {
                it.copy(
                    showAddMedicationDialog = false,
                    showMedicationDialog = true,
                    isSavingMedication = false,
                    medications = updatedMeds,
                    medicationSaveError = null,
                    newMedicineName = "",
                    newDosage = "",
                    newMedicineTime = "",
                    newInstructions = ""
                )
            }
            if (targetPatientId != null) {
                CaregiverRepository.getCaregiverOverview(targetPatientId)
            }
        }
    }

    fun promptDeleteMedication(med: CaregiverMedicationItem) {
        _uiState.update { it.copy(medicationToDelete = med) }
    }

    fun cancelDeleteMedication() {
        _uiState.update { it.copy(medicationToDelete = null) }
    }

    fun confirmDeleteMedication() {
        val med = _uiState.value.medicationToDelete ?: return
        val medicationId = med.id
        val targetPatientId = MindBridgePrefs.getActivePatientId()
        _uiState.update {
            it.copy(
                medicationToDelete = null,
                medications = it.medications.filter { m -> m.id != medicationId }
            )
        }
        viewModelScope.launch {
            CaregiverRepository.deleteMedication(medicationId, targetPatientId)
            val updatedMeds = CaregiverRepository.getMedications(targetPatientId)
            _uiState.update { it.copy(medications = updatedMeds) }
            CaregiverRepository.getCaregiverOverview(targetPatientId)
        }
    }

    fun deleteMedication(medicationId: String) {
        val med = _uiState.value.medications.find { it.id == medicationId }
        if (med != null) {
            promptDeleteMedication(med)
        } else {
            val targetPatientId = MindBridgePrefs.getActivePatientId()
            _uiState.update { it.copy(medications = it.medications.filter { m -> m.id != medicationId }) }
            viewModelScope.launch {
                CaregiverRepository.deleteMedication(medicationId, targetPatientId)
                val updatedMeds = CaregiverRepository.getMedications(targetPatientId)
                _uiState.update { it.copy(medications = updatedMeds) }
                CaregiverRepository.getCaregiverOverview(targetPatientId)
            }
        }
    }

    fun openAppointmentDialog() {
        _uiState.update { it.copy(showAppointmentDialog = true) }
        viewModelScope.launch {
            val appts = CaregiverRepository.getAppointments(MindBridgePrefs.getActivePatientId())
            _uiState.update { it.copy(appointments = appts) }
        }
    }

    fun closeAppointmentDialog() {
        _uiState.update { it.copy(showAppointmentDialog = false) }
    }

    fun openPatientSelectDialog() {
        _uiState.update { it.copy(showPatientSelectDialog = true) }
    }

    fun closePatientSelectDialog() {
        _uiState.update { it.copy(showPatientSelectDialog = false) }
    }

    fun openContactDialog() {
        _uiState.update { it.copy(showContactDialog = true) }
        loadContacts()
    }

    fun loadContacts() {
        val patientId = MindBridgePrefs.getActivePatientId()
        viewModelScope.launch {
            val people = com.example.mindbridge.data.repository.ImportantPeopleRepository.getPeople(patientId)
            val mapped = people.map { p ->
                CaregiverContact(
                    id = p.id,
                    name = p.name,
                    relation = p.relationship,
                    phoneNumber = p.phoneNumber?.ifBlank { null }
                        ?: p.notes.takeIf { it.startsWith("+") || it.any { c -> c.isDigit() } }
                        ?: "No phone listed"
                )
            }
            _uiState.update { it.copy(contacts = mapped) }
        }
    }

    fun closeContactDialog() {
        _uiState.update { it.copy(showContactDialog = false) }
    }

    fun openAddContactDialog() {
        _uiState.update { it.copy(showContactDialog = false, showAddContactDialog = true, newContactName = "", newContactPhone = "") }
    }

    fun closeAddContactDialog() {
        _uiState.update { it.copy(showAddContactDialog = false, showContactDialog = true) }
    }

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(newContactName = name) }
    }

    fun onRelationChanged(relation: String) {
        _uiState.update { it.copy(newContactRelation = relation) }
    }

    fun onPhoneChanged(phone: String) {
        _uiState.update { it.copy(newContactPhone = phone) }
    }

    fun saveContact() {
        val st = _uiState.value
        val name = st.newContactName.trim()
        val phone = st.newContactPhone.trim()
        val relation = st.newContactRelation.ifBlank { "Family Member" }
        if (name.isNotEmpty()) {
            val patientId = MindBridgePrefs.getActivePatientId()
            viewModelScope.launch {
                com.example.mindbridge.data.repository.ImportantPeopleRepository.addPerson(
                    name = name,
                    relationship = relation,
                    notes = phone,
                    phoneNumber = phone,
                    patientId = patientId
                )
                loadContacts()
            }
            _uiState.update {
                it.copy(
                    showAddContactDialog = false,
                    showContactDialog = true,
                    newContactName = "",
                    newContactPhone = ""
                )
            }
        }
    }

    fun deleteContact(id: String) {
        val patientId = MindBridgePrefs.getActivePatientId()
        viewModelScope.launch {
            com.example.mindbridge.data.repository.ImportantPeopleRepository.deletePerson(id, patientId)
            loadContacts()
        }
    }

    fun openSupport() {
        _uiState.update { it.copy(navigateToSupport = true) }
    }

    fun openMemories() {
        _uiState.update { it.copy(navigateToMemories = true) }
    }

    fun openReminders() {
        _uiState.update { it.copy(navigateToReminders = true) }
    }

    private suspend fun loadCognitiveProgressForPatient(patientId: Int) {
        try {
            val res = ApiClient.apiService.getProgress(patientId)
            if (res.isSuccessful && res.body()?.success == true) {
                val body = res.body()!!
                val gamesPlayed = body.gamesPlayed ?: 0
                val totalScore = body.totalScore ?: 0
                val highestLevel = (body.highestLevel ?: 1).coerceAtLeast(1)
                val brainMetric = body.metrics.firstOrNull {
                    it.title.contains("Brain", ignoreCase = true) ||
                        it.title.contains("Game", ignoreCase = true) ||
                        it.title.contains("Cognitive", ignoreCase = true)
                }
                val hasActivity = gamesPlayed > 0 || totalScore > 0
                _uiState.update { st ->
                    st.copy(
                        cognitiveGamesPlayed = gamesPlayed,
                        cognitiveTotalScore = totalScore,
                        cognitiveHighestLevel = highestLevel,
                        cognitiveLastActivityDate = body.dateRange?.takeIf { it.isNotBlank() },
                        cognitiveSummaryText = brainMetric?.valueText?.takeIf { it.isNotBlank() }
                            ?: if (hasActivity) "$totalScore pts ($gamesPlayed played)" else "",
                        cognitiveProgressFraction = (brainMetric?.progress ?: 0f).coerceIn(0f, 1f),
                        hasCognitiveActivity = hasActivity
                    )
                }
            }
        } catch (_: Throwable) {
            // Preserve existing state gracefully without fabricating progress
        }
    }

    private fun clearCognitiveProgress() {
        _uiState.update {
            it.copy(
                cognitiveGamesPlayed = 0,
                cognitiveTotalScore = 0,
                cognitiveHighestLevel = 1,
                cognitiveLastActivityDate = null,
                cognitiveSummaryText = "",
                cognitiveProgressFraction = 0f,
                hasCognitiveActivity = false
            )
        }
    }

    fun openSchedule() {
        _uiState.update { it.copy(navigateToSchedule = true) }
    }

    fun resetNavigation() {
        _uiState.update {
            it.copy(
                navigateToSupport = false,
                navigateToMemories = false,
                navigateToReminders = false,
                navigateToSchedule = false
            )
        }
    }

    fun resetState() {
        refreshUser()
        _uiState.update {
            it.copy(
                navigateToSupport = false,
                navigateToMemories = false,
                navigateToReminders = false,
                navigateToSchedule = false,
                showContactDialog = false,
                showAddContactDialog = false,
                showPatientSelectDialog = false,
                showMedicationDialog = false,
                medicationToDelete = null,
                showAppointmentDialog = false
            )
        }
    }
}
