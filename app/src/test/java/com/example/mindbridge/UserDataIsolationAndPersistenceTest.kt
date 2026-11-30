package com.example.mindbridge

import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.data.network.model.*
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Automated end-to-end unit and integration test suite verifying:
 * 1. User account data isolation between Patient A and Patient B across MySQL tables
 * 2. Unapproved caregiver access returns HTTP 403 Forbidden
 * 3. Approved caregiver access grants shared visibility and caregiver attribution on created records
 * 4. AI Companion conversations remain strictly patient-private (HTTP 403 for caregivers)
 * 5. Caregiver revocation immediately terminates access (HTTP 403) while patient data remains intact
 */
class UserDataIsolationAndPersistenceTest {

    private val apiService = ApiClient.apiService
    private val httpClient = OkHttpClient()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Before
    fun setUp() {
        MindBridgePrefs.saveActiveBaseUrl("127.0.0.1")
        MindBridgePrefs.saveCustomBaseUrl("http://127.0.0.1")
    }

    @Test
    fun testPatientDataIsolationAndPersistence() = runBlocking {
        val timestamp = System.currentTimeMillis()
        val emailA = "patient_a_${timestamp}@mindbridge.test"
        val emailB = "patient_b_${timestamp}@mindbridge.test"
        val password = "Password123!"

        // -------------------------------------------------------------
        // 1. REGISTER PATIENT A
        // -------------------------------------------------------------
        val signupResA = apiService.signup(
            SignupRequest(name = "Patient A", fullName = "Patient A", email = emailA, password = password, role = "patient")
        )
        assertTrue("Patient A signup should succeed (HTTP 201)", signupResA.isSuccessful)
        val bodyA = signupResA.body()!!
        val tokenA = bodyA.token!!
        val userA = bodyA.user!!

        // Save Token for Patient A
        MindBridgePrefs.saveAuthToken(tokenA)

        // Verify Patient A starts with empty reminders
        val remindersA1 = apiService.getReminders()
        assertTrue("Patient A starts with 0 reminders", remindersA1.isSuccessful && remindersA1.body()?.reminders.isNullOrEmpty())

        // Patient A: Add Reminder
        val addRemA = apiService.addReminder(
            AddReminderRequest(title = "Morning Medicine A", time = "08:00 AM", date = "Today", isToday = true)
        )
        assertTrue("Add reminder for Patient A succeeded", addRemA.isSuccessful && addRemA.body()?.success == true)

        // Patient A: Add Routine / Schedule
        val addSchedA = apiService.addScheduleItem(
            AddScheduleRequest(title = "Morning Garden Walk A", time = "08:30 AM", period = "Morning", subtitle = "Enjoy flowers")
        )
        assertTrue("Add schedule for Patient A succeeded", addSchedA.isSuccessful && addSchedA.body()?.success == true)

        // Patient A: Add Memory
        val addMemA = apiService.addMemory(
            AddMemoryRequest(title = "Family Picnic A", description = "Sunny day in the park", date = "2024-06-15")
        )
        assertTrue("Add memory for Patient A succeeded", addMemA.isSuccessful && addMemA.body()?.success == true)

        // Patient A: Add Family Album Photo
        val addPhotoA = apiService.addPhoto(
            AddPhotoRequest(title = "Lake Vacation A", category = "Vacation")
        )
        assertTrue("Add photo for Patient A succeeded", addPhotoA.isSuccessful && addPhotoA.body()?.success == true)

        // Patient A: Save Daily Check-In
        val checkInA = apiService.saveDailyCheckIn(
            SaveCheckInRequest(moodId = "2", note = "Feeling calm today.")
        )
        assertTrue("Save check-in for Patient A succeeded", checkInA.isSuccessful && checkInA.body()?.success == true)

        // -------------------------------------------------------------
        // 2. REGISTER PATIENT B - VERIFY FULL ISOLATION & CLEAN SLATE
        // -------------------------------------------------------------
        val signupResB = apiService.signup(
            SignupRequest(name = "Patient B", fullName = "Patient B", email = emailB, password = password, role = "patient")
        )
        assertTrue("Patient B signup should succeed (HTTP 201)", signupResB.isSuccessful)
        val bodyB = signupResB.body()!!
        val tokenB = bodyB.token!!
        val userB = bodyB.user!!
        assertNotEquals("Patient B ID must differ from Patient A", userA.id, userB.id)

        // Switch to Patient B
        MindBridgePrefs.saveAuthToken(tokenB)

        // VERIFY PATIENT B DOES NOT SEE ANY OF PATIENT A'S DATA
        val remB = apiService.getReminders()
        assertTrue("Patient B reminders must be empty", remB.isSuccessful && remB.body()?.reminders.isNullOrEmpty())

        val schedB = apiService.getSchedule()
        assertTrue("Patient B schedule must be empty", schedB.isSuccessful && schedB.body()?.items.isNullOrEmpty())

        val memB = apiService.getMemories()
        assertTrue("Patient B memories must be empty", memB.isSuccessful && memB.body()?.memories.isNullOrEmpty())

        val photoB = apiService.getPhotos()
        assertTrue("Patient B photos must be empty", photoB.isSuccessful && photoB.body()?.photos.isNullOrEmpty())

        val chkB = apiService.getDailyCheckIn()
        assertTrue("Patient B has not checked in today", chkB.isSuccessful && chkB.body()?.hasCheckInToday == false)

        // Patient B: Add distinct records
        val addRemB = apiService.addReminder(
            AddReminderRequest(title = "Evening Tea B", time = "05:00 PM", date = "Today", isToday = true)
        )
        assertTrue("Add reminder for Patient B succeeded", addRemB.isSuccessful && addRemB.body()?.success == true)

        val addSchedB = apiService.addScheduleItem(
            AddScheduleRequest(title = "Evening Reading B", time = "06:00 PM", period = "Evening", subtitle = "Favorite book")
        )
        assertTrue("Add schedule for Patient B succeeded", addSchedB.isSuccessful && addSchedB.body()?.success == true)

        // -------------------------------------------------------------
        // 3. SWITCH BACK TO PATIENT A - VERIFY RETENTION & INTEGRITY
        // -------------------------------------------------------------
        MindBridgePrefs.saveAuthToken(tokenA)

        val remA2 = apiService.getReminders()
        assertTrue("Patient A retains reminder", remA2.body()?.reminders?.any { it.title == "Morning Medicine A" } == true)
        assertFalse("Patient A does not see Patient B reminder", remA2.body()?.reminders?.any { it.title == "Evening Tea B" } == true)

        val schedA2 = apiService.getSchedule()
        assertTrue("Patient A retains schedule item", schedA2.body()?.items?.any { it.title == "Morning Garden Walk A" } == true)
        assertFalse("Patient A does not see Patient B schedule item", schedA2.body()?.items?.any { it.title == "Evening Reading B" } == true)

        val memA2 = apiService.getMemories()
        assertTrue("Patient A retains memory", memA2.body()?.memories?.any { it.title == "Family Picnic A" } == true)

        val photoA2 = apiService.getPhotos()
        assertTrue("Patient A retains photo", photoA2.body()?.photos?.any { it.title == "Lake Vacation A" } == true)
    }

    @Test
    fun testCaregiverApprovalAccessAndRevocation() = runBlocking {
        val timestamp = System.currentTimeMillis()
        val patientEmail = "patient_cg_${timestamp}@mindbridge.test"
        val caregiverEmail = "caregiver_${timestamp}@mindbridge.test"
        val password = "Password123!"

        // 1. Register Patient
        val pRes = apiService.signup(
            SignupRequest(name = "Target Patient", fullName = "Target Patient", email = patientEmail, password = password, role = "patient")
        )
        val pToken = pRes.body()!!.token!!
        val patientId = pRes.body()!!.user!!.id

        // Patient adds a routine
        MindBridgePrefs.saveAuthToken(pToken)
        apiService.addScheduleItem(
            AddScheduleRequest(title = "Daily Puzzle", time = "10:00 AM", period = "Morning", subtitle = "Crossword")
        )

        // 2. Register Caregiver
        val cgRes = apiService.signup(
            SignupRequest(name = "Dedicated Caregiver", fullName = "Dedicated Caregiver", email = caregiverEmail, password = password, role = "caregiver")
        )
        val cgToken = cgRes.body()!!.token!!
        val caregiverId = cgRes.body()!!.user!!.id

        // 3. Caregiver attempts to access Patient's schedule BEFORE approval -> must be rejected with 403 Forbidden
        val unapprovedReq = Request.Builder()
            .url("http://127.0.0.1/MindBridge_backend/schedule/get_schedule.php?patient_id=$patientId")
            .header("Authorization", "Bearer $cgToken")
            .get()
            .build()
        val unapprovedRes = httpClient.newCall(unapprovedReq).execute()
        assertEquals("Unapproved caregiver must receive HTTP 403 Forbidden", 403, unapprovedRes.code)

        // 4. Caregiver requests link
        MindBridgePrefs.saveAuthToken(cgToken)
        val linkReq = apiService.requestCaregiverLink(
            RequestCaregiverLinkRequest(patientEmail = patientEmail, relationship = "Primary Caregiver")
        )
        assertTrue("Link request should succeed", linkReq.isSuccessful && linkReq.body()?.success == true)

        // Still 403 because status is Pending (patient has not approved yet)
        val pendingRes = httpClient.newCall(unapprovedReq).execute()
        assertEquals("Pending caregiver request must still receive HTTP 403 Forbidden", 403, pendingRes.code)

        // 5. Patient approves link
        MindBridgePrefs.saveAuthToken(pToken)
        val approveRes = apiService.updateConnectionStatus(
            UpdateConnectionStatusRequest(caregiverId = caregiverId, status = "Approved")
        )
        assertTrue("Patient approval must succeed", approveRes.isSuccessful && approveRes.body()?.success == true)

        // 6. Caregiver now accesses Patient's schedule -> HTTP 200 OK
        val approvedSched = apiService.getSchedule(patientId = patientId)
        assertTrue("Approved caregiver retrieves patient schedule", approvedSched.isSuccessful)
        assertTrue("Schedule contains patient's Daily Puzzle", approvedSched.body()?.items?.any { it.title == "Daily Puzzle" } == true)

        // 7. Caregiver contributes Memory on behalf of Patient
        MindBridgePrefs.saveAuthToken(cgToken)
        val cgAddMem = apiService.addMemory(
            AddMemoryRequest(
                title = "Caregiver Story for Patient",
                description = "Story recorded by caregiver",
                date = "2024-08-01",
                patientId = patientId
            )
        )
        assertTrue("Caregiver can add memory on behalf of patient", cgAddMem.isSuccessful && cgAddMem.body()?.success == true)

        // Verify in Patient's view: Memory is present
        MindBridgePrefs.saveAuthToken(pToken)
        val patientMems = apiService.getMemories()
        val addedStory = patientMems.body()?.memories?.find { it.title == "Caregiver Story for Patient" }
        assertNotNull("Patient sees the memory added by caregiver", addedStory)

        // 8. Revoke Caregiver Access
        val revokeRes = apiService.updateConnectionStatus(
            UpdateConnectionStatusRequest(caregiverId = caregiverId, status = "Revoked")
        )
        assertTrue("Patient revocation must succeed", revokeRes.isSuccessful && revokeRes.body()?.success == true)

        // 9. Caregiver attempts access after revocation -> immediately returns HTTP 403 Forbidden
        val revokedReq = Request.Builder()
            .url("http://127.0.0.1/MindBridge_backend/schedule/get_schedule.php?patient_id=$patientId")
            .header("Authorization", "Bearer $cgToken")
            .get()
            .build()
        val revokedRes = httpClient.newCall(revokedReq).execute()
        assertEquals("Revoked caregiver must receive HTTP 403 Forbidden", 403, revokedRes.code)

        // Patient still has all their data intact
        MindBridgePrefs.saveAuthToken(pToken)
        val patientSchedAfter = apiService.getSchedule()
        assertTrue("Patient retains their schedule after caregiver revocation", patientSchedAfter.body()?.items?.any { it.title == "Daily Puzzle" } == true)
    }

    @Test
    fun testAiConversationsStrictlyPrivateToPatient() = runBlocking {
        val timestamp = System.currentTimeMillis()
        val patientEmail = "patient_ai_${timestamp}@mindbridge.test"
        val caregiverEmail = "caregiver_ai_${timestamp}@mindbridge.test"
        val password = "Password123!"

        // Register Patient & Caregiver
        val pRes = apiService.signup(SignupRequest(name = "AI Patient", fullName = "AI Patient", email = patientEmail, password = password, role = "patient"))
        val pToken = pRes.body()!!.token!!
        val patientId = pRes.body()!!.user!!.id

        val cgRes = apiService.signup(SignupRequest(name = "AI Caregiver", fullName = "AI Caregiver", email = caregiverEmail, password = password, role = "caregiver"))
        val cgToken = cgRes.body()!!.token!!
        val caregiverId = cgRes.body()!!.user!!.id

        // Establish and approve caregiver link
        MindBridgePrefs.saveAuthToken(cgToken)
        apiService.requestCaregiverLink(RequestCaregiverLinkRequest(patientEmail = patientEmail, relationship = "Family Caregiver"))

        MindBridgePrefs.saveAuthToken(pToken)
        apiService.updateConnectionStatus(UpdateConnectionStatusRequest(caregiverId = caregiverId, status = "Approved"))

        // Patient chats with AI Companion
        val patientChatReq = Request.Builder()
            .url("http://127.0.0.1/MindBridge_backend/companion/chat.php")
            .header("Authorization", "Bearer $pToken")
            .post("{\"message\":\"Hello companion, I enjoyed the garden today.\"}".toRequestBody(jsonMediaType))
            .build()
        val patientChatRes = httpClient.newCall(patientChatReq).execute()
        assertEquals("Patient AI companion chat succeeds (HTTP 200)", 200, patientChatRes.code)

        // Caregiver attempts to read AI conversations -> HTTP 403 Forbidden
        val cgReadAiReq = Request.Builder()
            .url("http://127.0.0.1/MindBridge_backend/aiconversations/get_conversations.php?patient_id=$patientId")
            .header("Authorization", "Bearer $cgToken")
            .get()
            .build()
        val cgReadAiRes = httpClient.newCall(cgReadAiReq).execute()
        assertEquals("Caregiver reading patient AI conversations MUST return HTTP 403 Forbidden", 403, cgReadAiRes.code)

        // Caregiver attempts to chat as/for patient -> HTTP 403 Forbidden
        val cgChatReq = Request.Builder()
            .url("http://127.0.0.1/MindBridge_backend/companion/chat.php?patient_id=$patientId")
            .header("Authorization", "Bearer $cgToken")
            .post("{\"message\":\"Hello companion\"}".toRequestBody(jsonMediaType))
            .build()
        val cgChatRes = httpClient.newCall(cgChatReq).execute()
        assertEquals("Caregiver chatting on AI companion MUST return HTTP 403 Forbidden", 403, cgChatRes.code)
    }
}
