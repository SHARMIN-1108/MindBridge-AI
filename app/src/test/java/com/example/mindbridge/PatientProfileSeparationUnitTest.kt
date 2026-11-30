package com.example.mindbridge

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.LoginRequest
import com.example.mindbridge.data.network.model.RequestCaregiverLinkRequest
import com.example.mindbridge.data.network.model.SignupRequest
import com.example.mindbridge.data.network.model.UpdateConnectionStatusRequest
import com.example.mindbridge.data.repository.ProfileRepository
import com.example.mindbridge.ui.profile.ProfileUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * End-to-end unit and integration test suite verifying:
 * 1. Caregiver's own profile displays caregiver details and does not overwrite patient ID.
 * 2. Opening an approved patient's profile displays the patient's details and permitted info.
 * 3. Switching between multiple approved patients isolates profile data without mixing.
 * 4. Unauthorized patient profile access is strictly blocked by the backend with HTTP 403.
 * 5. Caregiver session credentials in MindBridgePrefs are never overwritten when viewing patient profiles.
 * 6. ProfileUiState properly maintains dual identities (Caregiver vs Patient Profile).
 */
class PatientProfileSeparationUnitTest {

    private val apiService = ApiClient.apiService
    private val profileRepository = ProfileRepository(apiService)

    @Before
    fun setUp() {
        MindBridgePrefs.saveActiveBaseUrl("127.0.0.1")
        MindBridgePrefs.saveCustomBaseUrl("http://127.0.0.1")
    }

    @Test
    fun testProfileUiStateIdentitySeparation() {
        // Test Caregiver's own profile state
        val caregiverState = ProfileUiState(
            isPatientProfile = false,
            patientId = null,
            screenTitle = "My Profile",
            fullName = "Sarah Jenkins",
            profileName = "Sarah",
            preferredName = "Sarah",
            email = "sarah.caregiver@mindbridge.test",
            relationshipTitle = "Family Caregiver"
        )
        assertFalse(caregiverState.isPatientProfile)
        assertNull(caregiverState.patientId)
        assertEquals("My Profile", caregiverState.screenTitle)
        assertEquals("Sarah Jenkins", caregiverState.fullName)
        assertEquals("sarah.caregiver@mindbridge.test", caregiverState.email)

        // Test Selected Patient profile state
        val patientState = ProfileUiState(
            isPatientProfile = true,
            patientId = 1000039,
            screenTitle = "Patient Profile",
            fullName = "Eleanor Vance",
            profileName = "Eleanor",
            preferredName = "Eleanor",
            email = "eleanor.patient@mindbridge.test",
            relationshipTitle = "Mother"
        )
        assertTrue(patientState.isPatientProfile)
        assertEquals(1000039, patientState.patientId)
        assertEquals("Patient Profile", patientState.screenTitle)
        assertEquals("Eleanor Vance", patientState.fullName)
        assertEquals("eleanor.patient@mindbridge.test", patientState.email)
        assertEquals("Mother", patientState.relationshipTitle)
    }

    @Test
    fun testCaregiverAndPatientProfileSeparationEndToEnd() = runBlocking {
        val timestamp = System.currentTimeMillis()
        val caregiverEmail = "caregiver_sep_${timestamp}@mindbridge.test"
        val patientEmail1 = "patient_one_${timestamp}@mindbridge.test"
        val patientEmail2 = "patient_two_${timestamp}@mindbridge.test"
        val unauthorizedPatientEmail = "patient_stranger_${timestamp}@mindbridge.test"
        val password = "Password123!"

        // 1. Create Caregiver Account
        val cgSignup = apiService.signup(
            SignupRequest(
                name = "Caregiver Alice",
                fullName = "Caregiver Alice",
                email = caregiverEmail,
                password = password,
                role = "caregiver"
            )
        )
        assertTrue("Caregiver signup succeeded", cgSignup.isSuccessful)
        val cgToken = cgSignup.body()!!.token!!
        val cgUser = cgSignup.body()!!.user!!
        val cgId = cgUser.id

        // 2. Create Patient 1 Account
        val p1Signup = apiService.signup(
            SignupRequest(
                name = "Patient Bob",
                fullName = "Patient Bob",
                email = patientEmail1,
                password = password,
                role = "patient"
            )
        )
        assertTrue("Patient 1 signup succeeded", p1Signup.isSuccessful)
        val p1Token = p1Signup.body()!!.token!!
        val p1User = p1Signup.body()!!.user!!
        val p1Id = p1User.id

        // 3. Create Patient 2 Account
        val p2Signup = apiService.signup(
            SignupRequest(
                name = "Patient Charlie",
                fullName = "Patient Charlie",
                email = patientEmail2,
                password = password,
                role = "patient"
            )
        )
        assertTrue("Patient 2 signup succeeded", p2Signup.isSuccessful)
        val p2Token = p2Signup.body()!!.token!!
        val p2User = p2Signup.body()!!.user!!
        val p2Id = p2User.id

        // 4. Create Stranger Patient Account (Unauthorized)
        val unauthSignup = apiService.signup(
            SignupRequest(
                name = "Stranger Dave",
                fullName = "Stranger Dave",
                email = unauthorizedPatientEmail,
                password = password,
                role = "patient"
            )
        )
        assertTrue("Stranger signup succeeded", unauthSignup.isSuccessful)
        val unauthId = unauthSignup.body()!!.user!!.id

        // 5. Connect Caregiver to Patient 1 and Approve
        MindBridgePrefs.saveAuthToken(cgToken)
        val connReq1 = apiService.requestCaregiverLink(
            RequestCaregiverLinkRequest(patientEmail = patientEmail1, relationship = "Family Caregiver")
        )
        assertTrue("Caregiver request to Patient 1 succeeded", connReq1.isSuccessful)

        // Patient 1 approves
        MindBridgePrefs.saveAuthToken(p1Token)
        val approve1 = apiService.updateConnectionStatus(
            UpdateConnectionStatusRequest(caregiverId = cgId, status = "Approved")
        )
        assertTrue("Patient 1 approve succeeded", approve1.isSuccessful)

        // 6. Connect Caregiver to Patient 2 and Approve
        MindBridgePrefs.saveAuthToken(cgToken)
        val connReq2 = apiService.requestCaregiverLink(
            RequestCaregiverLinkRequest(patientEmail = patientEmail2, relationship = "Primary Caregiver")
        )
        assertTrue("Caregiver request to Patient 2 succeeded", connReq2.isSuccessful)

        // Patient 2 approves
        MindBridgePrefs.saveAuthToken(p2Token)
        val approve2 = apiService.updateConnectionStatus(
            UpdateConnectionStatusRequest(caregiverId = cgId, status = "Approved")
        )
        assertTrue("Patient 2 approve succeeded", approve2.isSuccessful)

        // -------------------------------------------------------------
        // VERIFY CAREGIVER'S OWN PROFILE
        // -------------------------------------------------------------
        MindBridgePrefs.saveAuthToken(cgToken)
        MindBridgePrefs.saveUser(
            id = cgId,
            name = "Caregiver Alice",
            email = caregiverEmail
        )
        MindBridgePrefs.saveUserRole("caregiver")

        // Fetch own profile (patientId = null)
        val ownProfileRes = apiService.fetchProfile(authHeader = "Bearer $cgToken", patientId = null)
        assertTrue("Caregiver own profile fetch succeeded", ownProfileRes.isSuccessful)
        val ownBody = ownProfileRes.body()!!
        assertEquals(false, ownBody.isPatientProfile)
        assertNotNull("Own profile object present", ownBody.profile)
        assertEquals("Caregiver Alice", ownBody.profile!!.name)
        assertEquals(caregiverEmail, ownBody.profile!!.email)
        assertEquals(cgId, ownBody.profile!!.id)

        // -------------------------------------------------------------
        // VERIFY SELECTED PATIENT 1 PROFILE
        // -------------------------------------------------------------
        val p1ProfileRes = apiService.fetchProfile(authHeader = "Bearer $cgToken", patientId = p1Id)
        assertTrue("Approved Patient 1 profile fetch succeeded", p1ProfileRes.isSuccessful)
        val p1Body = p1ProfileRes.body()!!
        assertEquals(true, p1Body.isPatientProfile)
        assertNotNull("Patient 1 profile object present", p1Body.profile)
        assertEquals("Patient Bob", p1Body.profile!!.name)
        assertEquals(patientEmail1, p1Body.profile!!.email)
        assertEquals(p1Id, p1Body.profile!!.id)
        assertNotEquals("Caregiver name must NOT be used for Patient 1", "Caregiver Alice", p1Body.profile!!.name)

        // -------------------------------------------------------------
        // VERIFY SELECTED PATIENT 2 PROFILE (SWITCHING BETWEEN PATIENTS)
        // -------------------------------------------------------------
        val p2ProfileRes = apiService.fetchProfile(authHeader = "Bearer $cgToken", patientId = p2Id)
        assertTrue("Approved Patient 2 profile fetch succeeded", p2ProfileRes.isSuccessful)
        val p2Body = p2ProfileRes.body()!!
        assertEquals(true, p2Body.isPatientProfile)
        assertNotNull("Patient 2 profile object present", p2Body.profile)
        assertEquals("Patient Charlie", p2Body.profile!!.name)
        assertEquals(patientEmail2, p2Body.profile!!.email)
        assertEquals(p2Id, p2Body.profile!!.id)
        assertNotEquals("Patient 1 and Patient 2 names must not mix", p1Body.profile!!.name, p2Body.profile!!.name)

        // -------------------------------------------------------------
        // VERIFY UNAUTHORIZED PATIENT IS BLOCKED (HTTP 403 FORBIDDEN)
        // -------------------------------------------------------------
        val unauthRes = apiService.fetchProfile(authHeader = "Bearer $cgToken", patientId = unauthId)
        assertFalse("Unauthorized patient profile must fail", unauthRes.isSuccessful)
        assertEquals("Unauthorized patient access must return HTTP 403 Forbidden", 403, unauthRes.code())

        // Also test non-existent patient ID
        val nonexistentRes = apiService.fetchProfile(authHeader = "Bearer $cgToken", patientId = 999999)
        assertFalse("Non-existent patient profile must fail", nonexistentRes.isSuccessful)
        assertEquals("Non-existent patient must return HTTP 403 Forbidden", 403, nonexistentRes.code())

        // -------------------------------------------------------------
        // VERIFY CAREGIVER SESSION INTEGRITY IN ProfileRepository
        // -------------------------------------------------------------
        // Loading Patient 1 profile via ProfileRepository must NOT overwrite caregiver session in MindBridgePrefs
        val repoResult = profileRepository.fetchProfile(patientId = p1Id)
        assertTrue("Repo fetchProfile for patient succeeded", repoResult.isSuccess)
        val fetchedPatient = repoResult.getOrNull()!!
        assertEquals("Patient Bob", fetchedPatient.name)

        // Check local session in MindBridgePrefs - MUST STILL BE CAREGIVER
        assertEquals("Caregiver Alice", MindBridgePrefs.getUserName())
        assertEquals(caregiverEmail, MindBridgePrefs.getUserEmail())
        assertEquals(cgId, MindBridgePrefs.getUserId())
        assertEquals("caregiver", MindBridgePrefs.getUserRole().lowercase())

        // -------------------------------------------------------------
        // LOGOUT AND RE-LOGIN VERIFICATION
        // -------------------------------------------------------------
        MindBridgePrefs.clear()
        val cgReLogin = apiService.login(LoginRequest(email = caregiverEmail, password = password))
        assertTrue("Caregiver re-login succeeded", cgReLogin.isSuccessful)
        val reLoginToken = cgReLogin.body()!!.token!!
        MindBridgePrefs.saveAuthToken(reLoginToken)

        val reProfileRes = apiService.fetchProfile(authHeader = "Bearer $reLoginToken", patientId = p1Id)
        assertTrue("After re-login, patient profile fetch still works", reProfileRes.isSuccessful)
        assertEquals("Patient Bob", reProfileRes.body()!!.profile!!.name)
    }

    @Test
    fun testCaregiverOverviewPatientCardRoleAndIdentityMapping() = runBlocking {
        val timestamp = System.currentTimeMillis()
        val caregiverEmail = "caregiver_ov_${timestamp}@mindbridge.test"
        val patientEmail = "patient_ov_${timestamp}@mindbridge.test"
        val password = "Password123!"

        // 1. Register Caregiver
        val cgSignup = apiService.signup(
            SignupRequest(
                name = "Caregiver Evelyn",
                fullName = "Caregiver Evelyn",
                email = caregiverEmail,
                password = password,
                role = "caregiver"
            )
        )
        assertTrue("Caregiver signup succeeded", cgSignup.isSuccessful)
        val cgToken = cgSignup.body()!!.token!!
        val cgId = cgSignup.body()!!.user!!.id

        // 2. Register Patient
        val pSignup = apiService.signup(
            SignupRequest(
                name = "Patient Arthur",
                fullName = "Patient Arthur",
                email = patientEmail,
                password = password,
                role = "patient"
            )
        )
        assertTrue("Patient signup succeeded", pSignup.isSuccessful)
        val pToken = pSignup.body()!!.token!!
        val pId = pSignup.body()!!.user!!.id

        // 3. Connect as 'Family Caregiver' and Approve
        MindBridgePrefs.saveAuthToken(cgToken)
        val connReq = apiService.requestCaregiverLink(
            RequestCaregiverLinkRequest(patientEmail = patientEmail, relationship = "Family Caregiver")
        )
        assertTrue("Connection request succeeded", connReq.isSuccessful)

        MindBridgePrefs.saveAuthToken(pToken)
        val approve = apiService.updateConnectionStatus(
            UpdateConnectionStatusRequest(caregiverId = cgId, status = "Approved")
        )
        assertTrue("Patient approval succeeded", approve.isSuccessful)

        // 4. Fetch Caregiver Overview as Caregiver
        MindBridgePrefs.saveAuthToken(cgToken)
        val overviewRes = apiService.getCaregiverOverview()
        assertTrue("Caregiver overview should succeed", overviewRes.isSuccessful)
        val body = overviewRes.body()!!
        assertTrue("hasApprovedPatient should be true", body.hasApprovedPatient)
        assertEquals(pId, body.patientId)

        val overview = body.overview!!
        // MUST display patient's actual name
        assertEquals("Patient card must display selected patient name", "Patient Arthur", overview.memberName)
        // Subtitle MUST identify that person as 'Patient', not 'Family Caregiver'
        assertEquals("Patient card subtitle must be 'Patient'", "Patient", overview.memberRole)
        assertNotEquals("Subtitle must NOT be 'Family Caregiver'", "Family Caregiver", overview.memberRole)
        assertNotEquals("Subtitle must NOT be 'Caregiver'", "Caregiver", overview.memberRole)

        // Verify approvedPatients list has proper patient name and role
        val ap = body.approvedPatients.find { it.patientId == pId }
        assertNotNull("Approved patient in list", ap)
        assertEquals("Patient Arthur", ap!!.patientName)

        // 5. Verify opening Patient Profile returns Patient's details
        val pProfileRes = apiService.fetchProfile(authHeader = "Bearer $cgToken", patientId = pId)
        assertTrue("Patient profile fetch succeeded", pProfileRes.isSuccessful)
        val pProfile = pProfileRes.body()!!
        assertEquals(true, pProfile.isPatientProfile)
        assertEquals("Patient Arthur", pProfile.profile!!.name)
        assertEquals(patientEmail, pProfile.profile!!.email)

        // 6. Verify Caregiver's own profile returns Caregiver's details
        val cgProfileRes = apiService.fetchProfile(authHeader = "Bearer $cgToken", patientId = null)
        assertTrue("Caregiver own profile fetch succeeded", cgProfileRes.isSuccessful)
        val cgProfile = cgProfileRes.body()!!
        assertEquals(false, cgProfile.isPatientProfile)
        assertEquals("Caregiver Evelyn", cgProfile.profile!!.name)
        assertEquals(caregiverEmail, cgProfile.profile!!.email)
    }
}
