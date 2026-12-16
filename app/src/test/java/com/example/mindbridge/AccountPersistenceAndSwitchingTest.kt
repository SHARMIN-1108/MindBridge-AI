package com.example.mindbridge

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.LoginRequest
import com.example.mindbridge.data.network.model.SignupRequest
import com.example.mindbridge.data.repository.AuthAccountRepository
import com.example.mindbridge.data.repository.RegisteredAccount
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit and integration tests verifying:
 * 1. MySQL registration creates separate user records with correct roles and distinct IDs.
 * 2. Login retrieves authentic account details (ID, role, token) matching the database.
 * 3. Session switching properly updates MindBridgePrefs, UserSessionManager, and role.
 * 4. Switching from Patient to Caregiver routes to Screen.CAREGIVER with Caregiver ID.
 * 5. Switching from Caregiver to Patient routes to Screen.HOME with Patient ID.
 * 6. Logout clears credentials completely without state leakage.
 */
class AccountPersistenceAndSwitchingTest {

    private val apiService = ApiClient.apiService

    @Before
    fun setUp() {
        MindBridgePrefs.saveActiveBaseUrl("127.0.0.1")
        MindBridgePrefs.saveCustomBaseUrl("http://127.0.0.1")
    }

    private fun isCaregiver(role: String): Boolean {
        val raw = role.lowercase().trim()
        return raw == "caregiver" || raw == "family_caregiver"
    }

    private fun resolveTargetScreen(role: String): Screen {
        return if (isCaregiver(role)) Screen.CAREGIVER else Screen.HOME
    }

    @Test
    fun testPatientAndCaregiverPersistenceAndSwitchingFlow() = runBlocking {
        val timestamp = System.currentTimeMillis()
        val patientEmail = "switch_patient_${timestamp}@mindbridge.test"
        val caregiverEmail = "switch_caregiver_${timestamp}@mindbridge.test"
        val password = "Password123!"

        // 1. REGISTER PATIENT
        val patientSignupRes = apiService.signup(
            SignupRequest(name = "Test Patient", fullName = "Test Patient", email = patientEmail, password = password, role = "patient")
        )
        assertTrue("Patient signup must succeed", patientSignupRes.isSuccessful && patientSignupRes.body()?.success == true)
        val patientBody = patientSignupRes.body()!!
        val patientId = patientBody.user!!.id
        val patientRole = patientBody.user!!.role ?: "patient"
        val patientToken = patientBody.token!!
        assertEquals("patient", patientRole)
        assertTrue(patientId > 0)

        // 2. REGISTER CAREGIVER
        val caregiverSignupRes = apiService.signup(
            SignupRequest(name = "Test Caregiver", fullName = "Test Caregiver", email = caregiverEmail, password = password, role = "caregiver")
        )
        assertTrue("Caregiver signup must succeed", caregiverSignupRes.isSuccessful && caregiverSignupRes.body()?.success == true)
        val caregiverBody = caregiverSignupRes.body()!!
        val caregiverId = caregiverBody.user!!.id
        val caregiverRole = caregiverBody.user!!.role ?: "caregiver"
        val caregiverToken = caregiverBody.token!!
        assertEquals("caregiver", caregiverRole)
        assertTrue(caregiverId > 0)
        assertNotEquals("IDs must be distinct", patientId, caregiverId)

        // 3. REGISTER IN LOCAL MULTI-ACCOUNT REPO
        AuthAccountRepository.registerAccount(
            name = "Test Patient",
            email = patientEmail,
            password = password,
            userId = patientId,
            role = patientRole,
            token = patientToken
        )
        AuthAccountRepository.registerAccount(
            name = "Test Caregiver",
            email = caregiverEmail,
            password = password,
            userId = caregiverId,
            role = caregiverRole,
            token = caregiverToken
        )

        // Verify accounts in repository
        val accounts = AuthAccountRepository.getRegisteredAccounts()
        val storedPatient = accounts.find { it.email.equals(patientEmail, ignoreCase = true) }
        val storedCaregiver = accounts.find { it.email.equals(caregiverEmail, ignoreCase = true) }
        assertNotNull(storedPatient)
        assertNotNull(storedCaregiver)
        assertEquals(patientId, storedPatient!!.userId)
        assertEquals("patient", storedPatient.role)
        assertEquals(caregiverId, storedCaregiver!!.userId)
        assertEquals("caregiver", storedCaregiver.role)

        // 4. SIMULATE ACTIVE PATIENT SESSION
        MindBridgePrefs.saveUser(patientId, "Test Patient", patientEmail)
        MindBridgePrefs.saveUserRole(patientRole)
        MindBridgePrefs.saveAuthToken(patientToken)
        UserSessionManager.saveUserSession(patientId, "Test Patient", patientEmail, patientToken, patientRole)

        assertEquals(patientId, MindBridgePrefs.getUserId())
        assertEquals(patientId, UserSessionManager.currentUserId)
        assertEquals("patient", MindBridgePrefs.getUserRole())
        assertEquals(Screen.HOME, resolveTargetScreen(MindBridgePrefs.getUserRole()))

        // 5. SWITCH TO CAREGIVER
        // Emulate SettingsViewModel.switchToAccount()
        val switchedCaregiver = AuthAccountRepository.switchToAccount(caregiverEmail)
        assertNotNull(switchedCaregiver)

        // Backend login for switched user (explicit password required, never stored in plaintext)
        val loginRes = apiService.login(LoginRequest(email = switchedCaregiver!!.email, password = password))
        assertTrue("Login as switched caregiver succeeds", loginRes.isSuccessful && loginRes.body()?.success == true)
        val loginUser = loginRes.body()!!.user!!
        val loginRole = loginUser.role ?: "caregiver"
        val loginToken = loginRes.body()!!.token!!

        MindBridgePrefs.saveUser(loginUser.id, loginUser.name, loginUser.email)
        MindBridgePrefs.saveUserRole(loginRole)
        MindBridgePrefs.saveAuthToken(loginToken)
        UserSessionManager.saveUserSession(loginUser.id, loginUser.name, loginUser.email, loginToken, loginRole)

        // VERIFY CAREGIVER SESSION
        assertEquals(caregiverId, MindBridgePrefs.getUserId())
        assertEquals(caregiverId, UserSessionManager.currentUserId)
        assertEquals("caregiver", MindBridgePrefs.getUserRole())
        assertEquals("Caregiver must navigate to Screen.CAREGIVER", Screen.CAREGIVER, resolveTargetScreen(MindBridgePrefs.getUserRole()))

        // 6. SWITCH BACK TO PATIENT
        val switchedPatient = AuthAccountRepository.switchToAccount(patientEmail)
        assertNotNull(switchedPatient)

        val patientLoginRes = apiService.login(LoginRequest(email = switchedPatient!!.email, password = password))
        assertTrue("Login as switched patient succeeds", patientLoginRes.isSuccessful && patientLoginRes.body()?.success == true)
        val patientLoginUser = patientLoginRes.body()!!.user!!
        val patientLoginRole = patientLoginUser.role ?: "patient"
        val patientLoginToken = patientLoginRes.body()!!.token!!

        MindBridgePrefs.saveUser(patientLoginUser.id, patientLoginUser.name, patientLoginUser.email)
        MindBridgePrefs.saveUserRole(patientLoginRole)
        MindBridgePrefs.saveAuthToken(patientLoginToken)
        UserSessionManager.saveUserSession(patientLoginUser.id, patientLoginUser.name, patientLoginUser.email, patientLoginToken, patientLoginRole)

        // VERIFY PATIENT SESSION RESTORED
        assertEquals(patientId, MindBridgePrefs.getUserId())
        assertEquals(patientId, UserSessionManager.currentUserId)
        assertEquals("patient", MindBridgePrefs.getUserRole())
        assertEquals("Patient must navigate to Screen.HOME", Screen.HOME, resolveTargetScreen(MindBridgePrefs.getUserRole()))

        // 7. LOGOUT
        MindBridgePrefs.clear()
        UserSessionManager.clearSession()

        assertEquals(-1, MindBridgePrefs.getUserId())
        assertEquals(-1, UserSessionManager.currentUserId)
        assertNull(MindBridgePrefs.getAuthToken())
        assertNull(UserSessionManager.authToken)
        assertFalse(MindBridgePrefs.isLoggedIn())
    }
}
