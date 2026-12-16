package com.example.mindbridge

import android.app.Application
import com.example.mindbridge.data.local.CompanionChatHistoryStore
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.OfflineReminderCompletionQueue
import com.example.mindbridge.data.local.SecureAccountVault
import com.example.mindbridge.data.local.UserSessionManager
import com.example.mindbridge.data.network.ApiService
import com.example.mindbridge.data.network.model.LoginRequest
import com.example.mindbridge.data.network.model.LoginResponse
import com.example.mindbridge.data.network.model.UserDto
import com.example.mindbridge.data.repository.AuthAccountRepository
import com.example.mindbridge.data.repository.AuthRepository
import com.example.mindbridge.ui.reminders.ReminderItem
import com.example.mindbridge.ui.settings.SettingsViewModel
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.lang.reflect.Proxy

class SecureMultiAccountSwitchingTest {

    private var nextLoginResult: Response<LoginResponse> = Response.error(
        401,
        """{"success":false,"message":"Invalid email or password"}""".toResponseBody("application/json".toMediaTypeOrNull())
    )

    private fun createMockApiService(): ApiService {
        return Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "login" -> nextLoginResult
                else -> Response.error<Any>(
                    503,
                    """{"success":false,"message":"Offline in test"}""".toResponseBody("application/json".toMediaTypeOrNull())
                )
            }
        } as ApiService
    }

    @Before
    fun setup() {
        UserSessionManager.clearSession()
        SecureAccountVault.clearAllForTesting()
        AuthAccountRepository.clearAllForTesting()
        CompanionChatHistoryStore.clear("patient_101")
        CompanionChatHistoryStore.clear("patient_102")
        CompanionChatHistoryStore.clear("caregiver_201")
    }

    @After
    fun tearDown() {
        UserSessionManager.clearSession()
        SecureAccountVault.clearAllForTesting()
        AuthAccountRepository.clearAllForTesting()
    }

    private fun seedActivePatientA() {
        UserSessionManager.saveUserSession(
            userId = 101,
            fullName = "Sharmin",
            email = "sharmin@test.com",
            token = "tok_sharmin_valid",
            role = "patient",
            tokenExpires = "2099-12-31 23:59:59"
        )
        AuthAccountRepository.registerAccount(
            name = "Sharmin",
            email = "sharmin@test.com",
            password = "plaintext_should_not_persist",
            userId = 101,
            role = "patient",
            token = "tok_sharmin_valid",
            tokenExpires = "2099-12-31 23:59:59"
        )
    }

    @Test
    fun switchRequiresAuthByDefaultAndNeverStoresPlaintextPassword() {
        seedActivePatientA()
        AuthAccountRepository.registerAccount(
            name = "Sanjana",
            email = "sanjana@test.com",
            password = "secret_password",
            userId = 201,
            role = "caregiver",
            token = "tok_sanjana_valid",
            tokenExpires = "2099-12-31 23:59:59"
        )

        // Plaintext password & token are never stored on RegisteredAccount metadata
        val saved = AuthAccountRepository.switchToAccount("sanjana@test.com")!!
        assertEquals("", saved.password)
        assertEquals("", saved.token)
        assertNotNull(SecureAccountVault.getAccountToken("sanjana@test.com"))
        assertEquals("sh***@test.com", AuthAccountRepository.maskEmail("sharmin@test.com"))

        // Requesting switch opens authentication dialog instead of switching automatically
        val vm = SettingsViewModel(Application(), AuthRepository(createMockApiService())).apply {
            sessionVerifier = { tok -> tok != "tok_revoked" }
        }
        vm.requestSwitchToAccount("sanjana@test.com")

        assertTrue(vm.uiState.value.showSwitchAuthDialog)
        assertFalse(vm.uiState.value.isSwitchSuccess)
        assertEquals(101, MindBridgePrefs.getUserId())
        assertEquals("sharmin@test.com", MindBridgePrefs.getUserEmail())
    }

    @Test
    fun passwordAuthSwitchPatientToCaregiverAndIncorrectPasswordFailsSafely() {
        seedActivePatientA()
        AuthAccountRepository.registerAccount(
            name = "Sanjana",
            email = "sanjana@test.com",
            userId = 201,
            role = "caregiver",
            token = "tok_sanjana_old",
            tokenExpires = "2099-12-31 23:59:59"
        )

        val vm = SettingsViewModel(Application(), AuthRepository(createMockApiService())).apply {
            sessionVerifier = { tok -> tok != "tok_revoked" }
        }
        vm.requestSwitchToAccount("sanjana@test.com")

        // 1. Incorrect password must NOT switch accounts and must preserve Patient A session
        nextLoginResult = Response.error(
            401,
            """{"success":false,"message":"Invalid email or password"}""".toResponseBody("application/json".toMediaTypeOrNull())
        )
        vm.onSwitchPasswordChanged("wrong_pass")
        runBlocking { vm.performSwitchPasswordAuth() }

        assertFalse(vm.uiState.value.isSwitchSuccess)
        assertNotNull(vm.uiState.value.switchAuthError)
        assertEquals(101, MindBridgePrefs.getUserId())
        assertEquals("tok_sharmin_valid", MindBridgePrefs.getAuthToken())

        // 2. Correct password switches cleanly to Caregiver
        nextLoginResult = Response.success(
            LoginResponse(
                success = true,
                message = "Login successful",
                token = "tok_sanjana_fresh",
                tokenExpires = "2099-12-31 23:59:59",
                user = UserDto(201, "Sanjana", "sanjana@test.com", "caregiver")
            )
        )
        vm.onSwitchPasswordChanged("correct_pass")
        runBlocking { vm.performSwitchPasswordAuth() }

        assertTrue(vm.uiState.value.isSwitchSuccess)
        assertEquals(201, MindBridgePrefs.getUserId())
        assertEquals("caregiver", MindBridgePrefs.getUserRole())
        assertEquals("tok_sanjana_fresh", MindBridgePrefs.getAuthToken())
    }

    @Test
    fun biometricSuccessCancellationAndExpiredTokenHandling() {
        seedActivePatientA()
        AuthAccountRepository.registerAccount(
            name = "Patient B",
            email = "patientb@test.com",
            userId = 102,
            role = "patient",
            token = "tok_patient_b",
            tokenExpires = "2099-12-31 23:59:59"
        )

        val vm = SettingsViewModel(Application(), AuthRepository(createMockApiService())).apply {
            sessionVerifier = { tok -> tok != "tok_revoked" }
        }
        vm.requestSwitchToAccount("patientb@test.com")
        assertTrue(vm.uiState.value.canUseBiometricForSwitch)

        // Biometric cancellation must NOT switch
        vm.onBiometricSwitchCancelled()
        assertFalse(vm.uiState.value.isSwitchSuccess)
        assertEquals(101, MindBridgePrefs.getUserId())

        // Biometric success with valid non-expired token switches to Patient B
        runBlocking { vm.performBiometricSwitch() }
        assertTrue(vm.uiState.value.isSwitchSuccess)
        assertEquals(102, MindBridgePrefs.getUserId())

        // Expired token blocks biometric switch and requires password
        AuthAccountRepository.registerAccount(
            name = "Expired User",
            email = "expired@test.com",
            userId = 103,
            role = "patient",
            token = "tok_expired",
            tokenExpires = "2020-01-01 00:00:00"
        )
        assertTrue(SecureAccountVault.isTokenExpired("2020-01-01 00:00:00"))
        vm.resetNavigation()
        vm.requestSwitchToAccount("expired@test.com")
        assertFalse(vm.uiState.value.canUseBiometricForSwitch)
        assertTrue(vm.uiState.value.showSwitchAuthDialog)
        assertTrue(vm.uiState.value.switchAuthError?.contains("expired", ignoreCase = true) == true)
    }

    @Test
    fun trustedDeviceOptInOptOutAndRemoveAccount() {
        seedActivePatientA()
        AuthAccountRepository.registerAccount(
            name = "Patient B",
            email = "patientb@test.com",
            userId = 102,
            role = "patient",
            token = "tok_patient_b",
            tokenExpires = "2099-12-31 23:59:59"
        )

        val vm = SettingsViewModel(Application(), AuthRepository(createMockApiService())).apply {
            sessionVerifier = { tok -> tok != "tok_revoked" }
        }

        // Opt-in to remembered device allows passwordless switch with valid token
        vm.toggleTrustedDevice("patientb@test.com", true)
        val trustedAcc = AuthAccountRepository.switchToAccount("patientb@test.com")!!
        assertTrue(trustedAcc.isTrustedDevice)
        val trustedToken = SecureAccountVault.getAccountToken("patientb@test.com")!!
        runBlocking { vm.performTrustedSwitch(trustedAcc, trustedToken) }
        assertTrue(vm.uiState.value.isSwitchSuccess)
        assertEquals(102, MindBridgePrefs.getUserId())

        // Opt-out revokes passwordless switching back to requiring auth
        vm.resetNavigation()
        vm.toggleTrustedDevice("sharmin@test.com", false)
        vm.requestSwitchToAccount("sharmin@test.com")
        assertTrue(vm.uiState.value.showSwitchAuthDialog)
        assertFalse(vm.uiState.value.isSwitchSuccess)

        // Remove non-active account removes its vault token and local metadata only
        val sharminAcc = AuthAccountRepository.switchToAccount("sharmin@test.com")!!
        vm.requestRemoveAccount(sharminAcc)
        assertTrue(vm.uiState.value.showRemoveAccountDialog)
        vm.confirmRemoveAccount()
        assertNull(AuthAccountRepository.switchToAccount("sharmin@test.com"))
        assertNull(SecureAccountVault.getAccountToken("sharmin@test.com"))
        assertFalse(vm.uiState.value.activeAccountClearedToWelcome)

        // Removing active account clears active session
        val activeB = AuthAccountRepository.switchToAccount("patientb@test.com")!!
        vm.requestRemoveAccount(activeB)
        vm.confirmRemoveAccount()
        assertTrue(vm.uiState.value.activeAccountClearedToWelcome)
        assertFalse(MindBridgePrefs.isLoggedIn())
    }

    @Test
    fun strictAccountIsolationForChatPreferencesAndOfflineQueues() {
        // Patient A saves offline chat + pending reminder completion + Things I Like
        MindBridgePrefs.saveUser(101, "Sharmin", "sharmin@test.com")
        OfflineReminderCompletionQueue.enqueue("80", desiredCompleted = true, patientId = null)
        CompanionChatHistoryStore.saveExchange("patient_101", "Hi A", "Hello Sharmin", synced = false)

        // Switch to Patient B
        MindBridgePrefs.saveUser(102, "Patient B", "patientb@test.com")
        assertEquals(0, OfflineReminderCompletionQueue.getAll().size)
        assertTrue(CompanionChatHistoryStore.loadMessages("patient_102").isEmpty())

        // Patient B's own offline queue is isolated
        OfflineReminderCompletionQueue.enqueue("90", desiredCompleted = true, patientId = null)
        assertEquals(listOf("90"), OfflineReminderCompletionQueue.getAll().map { it.reminderId })

        // Switch back to Patient A: Patient A's pending offline completion and chat remain intact
        MindBridgePrefs.saveUser(101, "Sharmin", "sharmin@test.com")
        assertEquals(listOf("80"), OfflineReminderCompletionQueue.getAll().map { it.reminderId })
        assertEquals(2, CompanionChatHistoryStore.loadMessages("patient_101").size)
    }
}
