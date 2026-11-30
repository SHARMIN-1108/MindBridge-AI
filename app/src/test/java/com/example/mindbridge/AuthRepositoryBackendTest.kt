package com.example.mindbridge

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.repository.AuthRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AuthRepositoryBackendTest {

    private val authRepository = AuthRepository()

    @org.junit.Before
    fun setUp() {
        MindBridgePrefs.saveActiveBaseUrl("127.0.0.1")
    }

    @Test
    fun testLiveBackendAuthenticationFlow() = runBlocking {
        val uniquePatientEmail = "patient_${System.currentTimeMillis()}@mindbridge.test"
        val password = "Password123!"
        val fullName = "Margaret"

        // 1. Test signup with a Patient account against live PHP backend
        val signupResult = authRepository.signup(
            name = fullName,
            email = uniquePatientEmail,
            password = password,
            role = "patient"
        )

        assertTrue(
            "Patient signup should succeed: ${signupResult.exceptionOrNull()?.message}",
            signupResult.isSuccess
        )
        val signupData = signupResult.getOrThrow()
        assertTrue("Backend response success should be true", signupData.success)
        assertNotNull("Signup response should contain user info", signupData.user)
        assertEquals(uniquePatientEmail, signupData.user?.email)
        assertEquals(fullName, signupData.user?.name)
        assertEquals("patient", signupData.user?.role)
        assertTrue("New user should have positive ID", (signupData.user?.id ?: 0) > 0)

        // Confirm saved user details and session storage (without plain-text password)
        assertEquals("User ID should be saved in prefs", signupData.user?.id, MindBridgePrefs.getUserId())
        assertEquals("User ID in UserSessionManager", signupData.user?.id, UserSessionManager.currentUserId)
        assertEquals("User Name in UserSessionManager", fullName, UserSessionManager.currentUserFullName)
        assertEquals("User Email in UserSessionManager", uniquePatientEmail, UserSessionManager.currentUserEmail)
        assertEquals("User Role in UserSessionManager", "patient", UserSessionManager.currentUserRole)
        assertNotNull("Signup token expiration should be returned (30 days)", signupData.tokenExpires)
        assertEquals("Token expiration saved in prefs", signupData.tokenExpires, MindBridgePrefs.getAuthTokenExpires())
        assertTrue("User should be logged in and token not expired", MindBridgePrefs.isLoggedIn())

        // 2. Test Caregiver registration
        val uniqueCaregiverEmail = "caregiver_${System.currentTimeMillis()}@mindbridge.test"
        val caregiverResult = authRepository.signup(
            name = "Sarah Caregiver",
            email = uniqueCaregiverEmail,
            password = password,
            role = "caregiver"
        )
        assertTrue(
            "Caregiver signup should succeed: ${caregiverResult.exceptionOrNull()?.message}",
            caregiverResult.isSuccess
        )
        val caregiverData = caregiverResult.getOrThrow()
        assertEquals("caregiver", caregiverData.user?.role)
        assertEquals("caregiver", UserSessionManager.currentUserRole)

        // 3. Test duplicate email registration handling
        val duplicateResult = authRepository.signup(
            name = "Duplicate Person",
            email = uniquePatientEmail,
            password = password,
            role = "patient"
        )
        assertTrue("Duplicate signup should fail", duplicateResult.isFailure)
        val errorMsg = duplicateResult.exceptionOrNull()?.message ?: ""
        assertTrue(
            "Error message should mention duplicate/already registered: '$errorMsg'",
            errorMsg.contains("already registered", ignoreCase = true)
        )

        // 4. Test login with newly created patient account against live PHP backend
        val loginResult = authRepository.login(
            email = uniquePatientEmail,
            password = password
        )
        assertTrue(
            "Login should succeed: ${loginResult.exceptionOrNull()?.message}",
            loginResult.isSuccess
        )
        val loginData = loginResult.getOrThrow()
        assertTrue("Backend login response success should be true", loginData.success)
        assertNotNull("Backend token must not be null", loginData.token)
        assertTrue("Token must be non-empty", loginData.token!!.isNotBlank())
        assertNotNull("Login token expiration should be returned (30 days)", loginData.tokenExpires)
        assertEquals("Token saved in prefs", loginData.token, MindBridgePrefs.getAuthToken())
        assertEquals("Token expiration saved in prefs", loginData.tokenExpires, MindBridgePrefs.getAuthTokenExpires())
        assertEquals(signupData.user?.id, loginData.user?.id)
        assertEquals("patient", loginData.user?.role)
        assertEquals("patient", UserSessionManager.currentUserRole)

        // 5. Test login with wrong password
        val wrongPwResult = authRepository.login(
            email = uniquePatientEmail,
            password = "IncorrectPassword999!"
        )
        assertTrue("Wrong password login should fail", wrongPwResult.isFailure)
        val wrongPwMsg = wrongPwResult.exceptionOrNull()?.message ?: ""
        assertTrue(
            "Error message should indicate invalid credentials: '$wrongPwMsg'",
            wrongPwMsg.contains("Invalid email or password", ignoreCase = true)
        )
    }

    @Test
    fun testRoleBasedBackendAuthorization() = runBlocking {
        val timestamp = System.currentTimeMillis()
        val patientEmail = "auth_patient_${timestamp}@mindbridge.test"
        val caregiverEmail = "auth_caregiver_${timestamp}@mindbridge.test"
        val password = "Password123!"

        // 1. Create Patient
        val patientSignup = authRepository.signup("Patient Test", patientEmail, password, "patient")
        assertTrue("Patient signup succeeded", patientSignup.isSuccess)
        val patientToken = patientSignup.getOrThrow().token!!

        // 2. Create Caregiver
        val caregiverSignup = authRepository.signup("Caregiver Test", caregiverEmail, password, "caregiver")
        assertTrue("Caregiver signup succeeded", caregiverSignup.isSuccess)
        val caregiverToken = caregiverSignup.getOrThrow().token!!

        // 3. Verify Patient CANNOT access Caregiver Overview (HTTP 403)
        val client = okhttp3.OkHttpClient()
        val patientOverviewReq = okhttp3.Request.Builder()
            .url("http://127.0.0.1/MindBridge_backend/caregiver/get_overview.php")
            .header("Authorization", "Bearer $patientToken")
            .get()
            .build()
        val patientOverviewRes = client.newCall(patientOverviewReq).execute()
        assertEquals(
            "Patient accessing caregiver overview should receive 403 Forbidden",
            403,
            patientOverviewRes.code
        )

        // 4. Verify Caregiver WITHOUT approved link CANNOT view patient memories (HTTP 403)
        val unlinkedMemoriesReq = okhttp3.Request.Builder()
            .url("http://127.0.0.1/MindBridge_backend/memories/get_memories.php")
            .header("Authorization", "Bearer $caregiverToken")
            .get()
            .build()
        val unlinkedMemoriesRes = client.newCall(unlinkedMemoriesReq).execute()
        assertEquals(
            "Caregiver without approved connection should receive 403 Forbidden",
            403,
            unlinkedMemoriesRes.code
        )
    }
}
