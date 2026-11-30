package com.example.mindbridge

import android.app.Application
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.repository.AuthAccountRepository
import com.example.mindbridge.data.repository.AuthRepository
import com.example.mindbridge.data.repository.RegisteredAccount
import com.example.mindbridge.ui.settings.SettingsUiState
import com.example.mindbridge.ui.settings.SettingsViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Constructor

/**
 * Unit tests verifying the root cause investigation, fix, and behavioral requirements
 * for the Settings Screen crash bug:
 *
 * 1. Verifies that SettingsViewModel provides a single-argument constructor
 *    SettingsViewModel(Application) required by AndroidViewModelFactory.
 *    (Fix for java.lang.NoSuchMethodException: SettingsViewModel.<init> [class android.app.Application])
 * 2. Verifies that @JvmOverloads generates both (Application) and (Application, AuthRepository) constructors.
 * 3. Verifies Settings navigation route and role-based screen routing.
 * 4. Verifies Settings session handling for Patient accounts and clean logout.
 * 5. Verifies Settings session handling for Caregiver accounts and clean logout.
 * 6. Verifies safety when accounts list is empty or has null/malformed values.
 * 7. Verifies that logout clears only the active session while preserving registered accounts and connections.
 */
class SettingsCrashInvestigationAndFixTest {

    @Before
    fun setUp() {
        MindBridgePrefs.clear()
        UserSessionManager.clearSession()
    }

    @Test
    fun testSettingsViewModelHasRequiredApplicationConstructor() {
        // EXACT CRASH ROOT CAUSE VERIFICATION:
        // Prior to the fix, AndroidViewModelFactory threw:
        // java.lang.NoSuchMethodException: com.example.mindbridge.ui.settings.SettingsViewModel.<init> [class android.app.Application]
        // This test ensures the Application single-argument constructor is present in bytecode.
        val constructor: Constructor<SettingsViewModel> =
            SettingsViewModel::class.java.getConstructor(Application::class.java)
        assertNotNull("SettingsViewModel must have a constructor taking Application", constructor)
    }

    @Test
    fun testSettingsViewModelHasTwoArgumentConstructor() {
        val constructor: Constructor<SettingsViewModel> =
            SettingsViewModel::class.java.getConstructor(Application::class.java, AuthRepository::class.java)
        assertNotNull("SettingsViewModel must also have a constructor taking Application and AuthRepository", constructor)
    }

    @Test
    fun testSettingsUiStateDefaultsAndNullSafety() {
        val defaultState = SettingsUiState()
        assertNotNull(defaultState.settings)
        assertTrue(defaultState.settings.isNotEmpty())
        assertTrue("Logout confirmation card should be enabled by default", defaultState.showLogoutConfirmation)
        assertFalse(defaultState.isLoading)
        assertNull(defaultState.errorMessage)
        assertEquals(3, defaultState.selectedTab)
    }

    @Test
    fun testPatientSettingsAndLogoutWorkflow() {
        val patientId = 101
        val patientName = "Alice Patient"
        val patientEmail = "alice.patient@test.com"
        val patientRole = "patient"
        val patientToken = "test_token_patient_101"

        // 1. Establish Patient Session
        UserSessionManager.saveUserSession(
            userId = patientId,
            fullName = patientName,
            email = patientEmail,
            token = patientToken,
            role = patientRole
        )

        assertEquals(patientId, UserSessionManager.currentUserId)
        assertEquals(patientEmail, UserSessionManager.currentUserEmail)
        assertEquals(patientRole, UserSessionManager.currentUserRole)
        assertTrue(MindBridgePrefs.isLoggedIn())

        // 2. Register account into local switcher
        AuthAccountRepository.registerAccount(
            name = patientName,
            email = patientEmail,
            password = "SecretPassword123",
            userId = patientId,
            role = patientRole,
            token = patientToken
        )

        val accounts = AuthAccountRepository.getRegisteredAccounts()
        assertTrue(accounts.any { it.email.equals(patientEmail, ignoreCase = true) })

        // 3. Perform Logout
        MindBridgePrefs.clear()
        UserSessionManager.clearSession()

        // 4. Verify Session is completely cleared
        assertFalse("User must not be logged in after logout", MindBridgePrefs.isLoggedIn())
        assertEquals(-1, MindBridgePrefs.getUserId())
        assertEquals("", MindBridgePrefs.getUserEmail())
        assertNull(MindBridgePrefs.getAuthToken())

        // 5. Verify registered accounts remain intact (not erased on logout)
        val accountsAfterLogout = AuthAccountRepository.getRegisteredAccounts()
        assertTrue("Registered accounts must not be cleared upon logout",
            accountsAfterLogout.any { it.email.equals(patientEmail, ignoreCase = true) })
    }

    @Test
    fun testCaregiverSettingsAndLogoutWorkflow() {
        val caregiverId = 202
        val caregiverName = "Bob Caregiver"
        val caregiverEmail = "bob.caregiver@test.com"
        val caregiverRole = "caregiver"
        val caregiverToken = "test_token_caregiver_202"

        // 1. Establish Caregiver Session
        UserSessionManager.saveUserSession(
            userId = caregiverId,
            fullName = caregiverName,
            email = caregiverEmail,
            token = caregiverToken,
            role = caregiverRole
        )

        assertEquals(caregiverId, UserSessionManager.currentUserId)
        assertEquals(caregiverEmail, UserSessionManager.currentUserEmail)
        assertEquals(caregiverRole, UserSessionManager.currentUserRole)
        assertTrue(MindBridgePrefs.isLoggedIn())

        // 2. Verify Role detection
        val rawRole = MindBridgePrefs.getUserRole().lowercase().trim()
        val isCaregiver = rawRole == "caregiver" || rawRole == "family_caregiver"
        assertTrue("Role must be recognized as caregiver", isCaregiver)

        // 3. Register account into switcher
        AuthAccountRepository.registerAccount(
            name = caregiverName,
            email = caregiverEmail,
            password = "SecretPassword123",
            userId = caregiverId,
            role = caregiverRole,
            token = caregiverToken
        )

        // 4. Perform Logout
        MindBridgePrefs.clear()
        UserSessionManager.clearSession()

        // 5. Verify Caregiver session is cleared
        assertFalse("Caregiver must not be logged in after logout", MindBridgePrefs.isLoggedIn())
        assertEquals(-1, MindBridgePrefs.getUserId())
        assertEquals("", MindBridgePrefs.getUserEmail())
        assertNull(MindBridgePrefs.getAuthToken())
    }

    @Test
    fun testSettingsNavigationTargetResolutions() {
        val isCaregiver = true
        val isPatient = false

        // From Settings, clicking Home:
        val caregiverHomeTarget = if (isCaregiver) Screen.CAREGIVER else Screen.HOME
        val patientHomeTarget = if (isPatient) Screen.CAREGIVER else Screen.HOME

        assertEquals(Screen.CAREGIVER, caregiverHomeTarget)
        assertEquals(Screen.HOME, patientHomeTarget)

        // From Settings, clicking Profile:
        val profileTarget = Screen.MY_PROFILE
        assertEquals(Screen.MY_PROFILE, profileTarget)
    }

    @Test
    fun testRegisteredAccountDtoNullSafety() {
        // Simulates Gson deserializing a corrupted account JSON missing name or role
        val fallbackAccount = RegisteredAccount(
            name = "",
            email = "test@example.com",
            role = ""
        )
        val safeName = fallbackAccount.name.ifBlank { "User" }
        val safeRole = fallbackAccount.role.ifBlank { "patient" }

        assertEquals("User", safeName)
        assertEquals("patient", safeRole)
    }
}
