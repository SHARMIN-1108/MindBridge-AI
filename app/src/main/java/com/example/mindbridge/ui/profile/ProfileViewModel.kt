package com.example.mindbridge.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.CaregiverRepository
import com.example.mindbridge.data.repository.ProfileRepository
import com.example.mindbridge.utils.AudioVolumeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Profile Screen adhering to MVVM architecture.
 * Supports dual identities:
 * 1. Logged-in caregiver identity: Authenticated caregiver ID, caregiver name, own profile.
 * 2. Selected patient identity: Patient database ID, patient name, permitted profile view.
 */
class ProfileViewModel @JvmOverloads constructor(
    application: Application,
    private val profileRepository: ProfileRepository = ProfileRepository()
) : AndroidViewModel(application) {

    private fun createInitialState(): ProfileUiState {
        val savedName = MindBridgePrefs.getUserName()
        val savedEmail = MindBridgePrefs.getUserEmail()
        val savedSound = MindBridgePrefs.getSoundPreference()
        val savedTextSize = MindBridgePrefs.getTextSizePreference()
        val savedAge = MindBridgePrefs.getUserAge()
        val isCaregiver = MindBridgePrefs.getUserRole().equals("caregiver", ignoreCase = true) ||
                MindBridgePrefs.getUserRole().equals("family_caregiver", ignoreCase = true)
        val activePatientName = MindBridgePrefs.getActivePatientName() ?: ""
        return ProfileUiState(
            fullName = savedName,
            profileName = savedName,
            preferredName = savedName,
            email = savedEmail,
            phoneNumber = "",
            age = savedAge,
            soundPreference = savedSound,
            textSizePreference = savedTextSize,
            isPatientProfile = !isCaregiver,
            isCaregiverAccount = isCaregiver,
            assignedPatientName = if (isCaregiver) activePatientName else "",
            patientId = null,
            screenTitle = if (isCaregiver) "Caregiver Profile" else "My Profile",
            userRole = if (isCaregiver) "Primary Caregiver" else "Patient"
        )
    }

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile(null)
    }

    fun loadProfile(targetPatientId: Int? = null) {
        val currentUserId = MindBridgePrefs.getUserId()
        val isCaregiver = MindBridgePrefs.getUserRole().equals("caregiver", ignoreCase = true) ||
                MindBridgePrefs.getUserRole().equals("family_caregiver", ignoreCase = true)

        if (isCaregiver && targetPatientId != null && targetPatientId > 0 && targetPatientId != currentUserId) {
            // 1. Loading SELECTED PATIENT PROFILE
            val cachedPatient = CaregiverRepository.approvedPatients.value.find { it.patientId == targetPatientId }
            val initialName = cachedPatient?.patientName ?: MindBridgePrefs.getActivePatientName() ?: "Patient Profile"
            val initialEmail = cachedPatient?.patientEmail ?: ""
            val initialRel = cachedPatient?.relationship ?: "Care Recipient"

            _uiState.update {
                it.copy(
                    isPatientProfile = true,
                    isCaregiverAccount = false,
                    patientId = targetPatientId,
                    screenTitle = "Patient Profile",
                    fullName = initialName,
                    profileName = initialName,
                    preferredName = initialName,
                    email = initialEmail,
                    relationshipTitle = initialRel,
                    isLoading = true,
                    errorMessage = null,
                    successMessage = null,
                    isEditingProfile = false
                )
            }

            viewModelScope.launch {
                val result = profileRepository.fetchProfile(targetPatientId)
                result.onSuccess { profile ->
                    _uiState.update { st ->
                        st.copy(
                            fullName = profile.name.ifBlank { st.fullName },
                            profileName = profile.name.ifBlank { st.profileName },
                            preferredName = profile.name.ifBlank { st.preferredName },
                            email = profile.email.ifBlank { st.email },
                            age = profile.age?.ifBlank { st.age } ?: st.age,
                            phoneNumber = profile.phoneNumber ?: st.phoneNumber,
                            profilePicture = profile.profilePicture,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }.onFailure { err ->
                    _uiState.update { st ->
                        st.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Failed to load patient profile"
                        )
                    }
                }
            }
        } else {
            // 2. Loading LOGGED-IN CAREGIVER'S / USER'S OWN PROFILE
            val savedName = MindBridgePrefs.getUserName()
            val savedEmail = MindBridgePrefs.getUserEmail()
            val savedSound = MindBridgePrefs.getSoundPreference()
            val savedTextSize = MindBridgePrefs.getTextSizePreference()
            val savedAge = MindBridgePrefs.getUserAge()
            val activePatientName = MindBridgePrefs.getActivePatientName()
                ?: CaregiverRepository.approvedPatients.value.firstOrNull()?.patientName
                ?: ""
            val activePatientRel = CaregiverRepository.approvedPatients.value.firstOrNull()?.relationship ?: "Care Recipient"

            _uiState.update {
                it.copy(
                    isPatientProfile = !isCaregiver,
                    isCaregiverAccount = isCaregiver,
                    patientId = null,
                    screenTitle = if (isCaregiver) "Caregiver Profile" else "My Profile",
                    userRole = if (isCaregiver) "Primary Caregiver" else "Patient",
                    assignedPatientName = if (isCaregiver) activePatientName else "",
                    assignedPatientRelationship = if (isCaregiver) activePatientRel else "",
                    fullName = savedName,
                    profileName = savedName,
                    preferredName = savedName,
                    email = savedEmail,
                    phoneNumber = "",
                    age = savedAge,
                    soundPreference = savedSound,
                    textSizePreference = savedTextSize,
                    relationshipTitle = null,
                    isLoading = true,
                    errorMessage = null,
                    successMessage = null
                )
            }

            viewModelScope.launch {
                val result = profileRepository.fetchProfile(null)
                result.onSuccess { profile ->
                    _uiState.update { st ->
                        st.copy(
                            fullName = profile.name.ifBlank { st.fullName },
                            profileName = profile.name.ifBlank { st.profileName },
                            preferredName = st.preferredName.ifBlank { profile.name },
                            email = profile.email.ifBlank { st.email },
                            age = profile.age?.ifBlank { st.age } ?: st.age,
                            phoneNumber = profile.phoneNumber?.ifBlank { st.phoneNumber } ?: st.phoneNumber,
                            userRole = if (profile.role?.equals("caregiver", ignoreCase = true) == true) "Primary Caregiver" else st.userRole,
                            profilePicture = profile.profilePicture,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }.onFailure {
                    _uiState.update { st -> st.copy(isLoading = false) }
                }
            }
        }
    }

    fun refreshPrefs() {
        if (_uiState.value.isPatientProfile) return
        val savedName = MindBridgePrefs.getUserName()
        val savedEmail = MindBridgePrefs.getUserEmail()
        val savedSound = MindBridgePrefs.getSoundPreference()
        val savedTextSize = MindBridgePrefs.getTextSizePreference()
        _uiState.update {
            it.copy(
                fullName = savedName,
                profileName = savedName,
                preferredName = if (it.preferredName.isBlank() || it.preferredName.equals("Margaret", ignoreCase = true)) savedName else it.preferredName,
                email = savedEmail,
                soundPreference = savedSound,
                textSizePreference = savedTextSize
            )
        }
    }

    fun removeProfilePhoto() {
        _uiState.update { it.copy(profilePicture = null, successMessage = "Profile photo removed") }
    }

    fun openTextSizeDialog() {
        _uiState.update { it.copy(showTextSizeDialog = true) }
    }

    fun closeTextSizeDialog() {
        _uiState.update { it.copy(showTextSizeDialog = false) }
    }

    fun setTextSize(size: String) {
        MindBridgePrefs.saveTextSizePreference(size)
        _uiState.update { it.copy(textSizePreference = size, showTextSizeDialog = false) }
    }

    fun openSoundDialog() {
        _uiState.update { it.copy(showSoundDialog = true) }
    }

    fun closeSoundDialog() {
        _uiState.update { it.copy(showSoundDialog = false) }
    }

    fun setSoundPreference(pref: String) {
        MindBridgePrefs.saveSoundPreference(pref)
        AudioVolumeManager.applySoundPreference(getApplication(), pref)
        _uiState.update { it.copy(soundPreference = pref, showSoundDialog = false) }
    }

    fun onPreferredNameChanged(name: String) {
        _uiState.update { it.copy(preferredName = name, nameSavedMessage = null) }
    }

    fun onAgeChanged(age: String) {
        _uiState.update { it.copy(age = age, ageSavedMessage = null) }
    }

    fun saveName() {
        val st = _uiState.value
        val newName = st.preferredName.trim()
        if (newName.isBlank()) return

        _uiState.update { it.copy(isSavingName = true, nameSavedMessage = null) }

        val targetPatientId = if (st.isPatientProfile && st.isCaregiverAccount) st.patientId else null
        val isCaregiverViewingOwn = st.isCaregiverAccount && !st.isPatientProfile

        if (!st.isCaregiverAccount || isCaregiverViewingOwn) {
            MindBridgePrefs.saveUserName(newName)
        } else {
            MindBridgePrefs.saveActivePatientName(newName)
        }

        _uiState.update {
            it.copy(
                fullName = newName,
                profileName = newName
            )
        }

        viewModelScope.launch {
            val result = profileRepository.updateProfileDetails(name = newName, patientId = targetPatientId)
            result.onSuccess {
                _uiState.update { s ->
                    s.copy(
                        isSavingName = false,
                        fullName = newName,
                        profileName = newName,
                        nameSavedMessage = "✓ Name saved successfully!"
                    )
                }
            }.onFailure {
                _uiState.update { s ->
                    s.copy(
                        isSavingName = false,
                        nameSavedMessage = "✓ Name saved"
                    )
                }
            }
        }
    }

    fun saveAge() {
        val st = _uiState.value
        val newAge = st.age.trim()

        _uiState.update { it.copy(isSavingAge = true, ageSavedMessage = null) }

        val targetPatientId = if (st.isPatientProfile && st.isCaregiverAccount) st.patientId else null

        MindBridgePrefs.saveUserAge(newAge)

        viewModelScope.launch {
            val result = profileRepository.updateProfileDetails(age = newAge, patientId = targetPatientId)
            result.onSuccess {
                _uiState.update { s ->
                    s.copy(
                        isSavingAge = false,
                        ageSavedMessage = "✓ Age saved successfully!"
                    )
                }
            }.onFailure {
                _uiState.update { s ->
                    s.copy(
                        isSavingAge = false,
                        ageSavedMessage = "✓ Age saved"
                    )
                }
            }
        }
    }

    fun onProfilePhotoSelected(uriString: String) {
        val st = _uiState.value
        val isOwnProfile = st.patientId == null || st.patientId == MindBridgePrefs.getUserId()
        if (!isOwnProfile || !st.isEditingProfile) return
        _uiState.update { it.copy(profilePicture = uriString, errorMessage = null, successMessage = "Uploading photo...") }
        viewModelScope.launch {
            val res = profileRepository.uploadProfilePhoto(
                context = getApplication(),
                imageUriString = uriString,
                name = st.preferredName.trim().ifBlank { null }
            )
            res.onSuccess { profile ->
                _uiState.update { cur ->
                    cur.copy(
                        profilePicture = profile.profilePicture ?: uriString,
                        successMessage = "Profile photo updated successfully!",
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    cur.copy(
                        errorMessage = err.message ?: "Could not upload profile photo",
                        successMessage = null
                    )
                }
            }
        }
    }

    fun editProfile() {
        val st = _uiState.value
        val isOwnProfile = st.patientId == null || st.patientId == MindBridgePrefs.getUserId()
        if (!isOwnProfile) return
        if (!st.isEditingProfile) {
            _uiState.update { it.copy(isEditingProfile = true, successMessage = null, errorMessage = null) }
        } else {
            val newPref = st.preferredName.trim().ifBlank { st.fullName }
            val currentUserId = MindBridgePrefs.getUserId()
            MindBridgePrefs.saveUser(currentUserId, newPref, st.email)
            viewModelScope.launch {
                val result = profileRepository.updateProfileDetails(name = newPref)
                result.onSuccess { profile ->
                    _uiState.update { cur ->
                        cur.copy(
                            fullName = profile.name.ifBlank { newPref },
                            profileName = profile.name.ifBlank { newPref },
                            preferredName = profile.name.ifBlank { newPref },
                            profilePicture = profile.profilePicture ?: cur.profilePicture,
                            isEditingProfile = false,
                            successMessage = "Profile updated successfully!",
                            errorMessage = null
                        )
                    }
                }.onFailure { err ->
                    _uiState.update { cur ->
                        cur.copy(
                            fullName = newPref,
                            profileName = newPref,
                            preferredName = newPref,
                            isEditingProfile = false,
                            errorMessage = err.message ?: "Saved locally; could not sync profile to server"
                        )
                    }
                }
            }
        }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun resetNavigation() {
        _uiState.update { it.copy(navigateToSettings = false) }
    }

    fun resetState() {
        _uiState.value = createInitialState()
        loadProfile(null)
    }
}
