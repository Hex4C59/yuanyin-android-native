package com.yuanyin.children.auth.ui

import com.yuanyin.children.auth.data.AuthRepository
import com.yuanyin.children.auth.data.AuthResult
import com.yuanyin.children.auth.data.LogoutResult
import com.yuanyin.children.auth.data.RegistrationCodeResult
import com.yuanyin.children.auth.data.RegistrationRequest
import com.yuanyin.children.auth.data.RegistrationResult
import com.yuanyin.children.auth.data.SessionRestoreResult
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeAuthRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeAuthRepository()
        viewModel = LoginViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rejectsInvalidPhoneAndPasswordBeforeNetworkCall() {
        viewModel.updatePhoneNumber("123")
        viewModel.updatePassword("abc123")
        viewModel.signIn()
        assertEquals(LoginMessage.InvalidPhoneNumber, viewModel.uiState.value.message)

        viewModel.updatePhoneNumber("13800138000")
        viewModel.updatePassword("password")
        viewModel.signIn()
        assertEquals(LoginMessage.InvalidPassword, viewModel.uiState.value.message)
        assertEquals(0, repository.callCount)
    }

    @Test
    fun validatesRegistrationBeforeCreatingAnAccount() {
        viewModel.showRegistration()
        viewModel.register()
        assertEquals(RegistrationMessage.InvalidPhoneNumber, viewModel.uiState.value.registration.message)

        viewModel.updateRegistrationPhoneNumber("13800138000")
        viewModel.updateRegistrationCode("123456")
        viewModel.updateRegistrationPassword("abc123")
        viewModel.updateRegistrationConfirmation("abc124")
        viewModel.register()
        assertEquals(RegistrationMessage.PasswordMismatch, viewModel.uiState.value.registration.message)

        viewModel.updateRegistrationConfirmation("abc123")
        viewModel.register()
        assertEquals(RegistrationMessage.AgreementRequired, viewModel.uiState.value.registration.message)
        assertEquals(0, repository.registrationCallCount)
    }

    @Test
    fun requestsTheDevelopmentCodeAndAuthenticatesAfterRegistration() =
        runTest(dispatcher) {
            viewModel.showRegistration()
            viewModel.updateRegistrationPhoneNumber("13800138000")
            viewModel.requestRegistrationCode()
            viewModel.requestRegistrationCode()
            advanceUntilIdle()

            assertEquals(1, repository.registrationCodeCallCount)
            assertEquals(RegistrationMessage.CodeReady, viewModel.uiState.value.registration.message)

            repository.registrationResult = RegistrationResult.Success("1001", UserMode.Child)
            viewModel.updateRegistrationCode("123456")
            viewModel.updateRegistrationPassword("abc123")
            viewModel.updateRegistrationConfirmation("abc123")
            viewModel.updateRegistrationAgreement(true)
            viewModel.register()
            viewModel.register()
            advanceUntilIdle()

            assertEquals(1, repository.registrationCallCount)
            assertEquals("123456", repository.registrationRequest?.verificationCode)
            assertTrue(viewModel.uiState.value.isAuthenticated)
            assertEquals("1001", viewModel.uiState.value.userId)
        }

    @Test
    fun keepsARecoverableLoginPathWhenRegistrationSucceededButSignInFailed() =
        runTest(dispatcher) {
            repository.registrationResult = RegistrationResult.RegisteredButSignInFailed
            viewModel.showRegistration()
            viewModel.updateRegistrationPhoneNumber("13800138000")
            viewModel.updateRegistrationCode("123456")
            viewModel.updateRegistrationPassword("abc123")
            viewModel.updateRegistrationConfirmation("abc123")
            viewModel.updateRegistrationAgreement(true)

            viewModel.register()
            advanceUntilIdle()

            assertEquals(AuthPage.SignIn, viewModel.uiState.value.page)
            assertEquals(LoginMessage.RegistrationComplete, viewModel.uiState.value.message)
            assertEquals("", viewModel.uiState.value.password)
            assertFalse(viewModel.uiState.value.isAuthenticated)
        }

    @Test
    fun authenticatesOnceAndClearsPassword() =
        runTest(dispatcher) {
            repository.result = AuthResult.Success("1001", UserMode.Child)
            viewModel.updatePhoneNumber("13800138000")
            viewModel.updatePassword("abc123")

            viewModel.signIn()
            viewModel.signIn()
            advanceUntilIdle()

            assertEquals(1, repository.callCount)
            assertEquals("13800138000", repository.phoneNumber)
            assertEquals("abc123", repository.password)
            assertTrue(viewModel.uiState.value.isAuthenticated)
            assertFalse(viewModel.uiState.value.isSubmitting)
            assertEquals("", viewModel.uiState.value.password)
            assertEquals("1001", viewModel.uiState.value.userId)
            assertEquals(UserMode.Child, viewModel.uiState.value.userMode)
        }

    @Test
    fun exposesLegacyCredentialFailureMessage() =
        runTest(dispatcher) {
            repository.result = AuthResult.InvalidCredentials
            viewModel.updatePhoneNumber("13800138000")
            viewModel.updatePassword("abc123")

            viewModel.signIn()
            advanceUntilIdle()

            assertEquals(LoginMessage.InvalidCredentials, viewModel.uiState.value.message)
            assertFalse(viewModel.uiState.value.isAuthenticated)
            assertFalse(viewModel.uiState.value.isSubmitting)
        }

    @Test
    fun restoresPersistedSessionBeforeShowingAuthenticatedShell() =
        runTest(dispatcher) {
            val restoringRepository = FakeAuthRepository()
            restoringRepository.restoreResult =
                SessionRestoreResult.Authenticated("1001", UserMode.Elder)
            restoringRepository.setAuthenticatedUser("1001", UserMode.Elder)
            val restoringViewModel = LoginViewModel(restoringRepository)

            assertTrue(restoringViewModel.uiState.value.isRestoringSession)
            advanceUntilIdle()

            assertFalse(restoringViewModel.uiState.value.isRestoringSession)
            assertTrue(restoringViewModel.uiState.value.isAuthenticated)
            assertEquals("1001", restoringViewModel.uiState.value.userId)
            assertEquals(UserMode.Elder, restoringViewModel.uiState.value.userMode)
        }

    @Test
    fun logoutAndServerExpiryReturnToLoginWithoutRetainingIdentity() =
        runTest(dispatcher) {
            repository.result = AuthResult.Success("1001", UserMode.Child)
            viewModel.updatePhoneNumber("13800138000")
            viewModel.updatePassword("abc123")
            viewModel.signIn()
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isAuthenticated)

            repository.expireSession()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isAuthenticated)
            assertEquals(LoginMessage.SessionExpired, viewModel.uiState.value.message)

            val logoutRepository = FakeAuthRepository()
            logoutRepository.restoreResult =
                SessionRestoreResult.Authenticated("1001", UserMode.Child)
            logoutRepository.setAuthenticatedUser("1001", UserMode.Child)
            val logoutViewModel = LoginViewModel(logoutRepository)
            advanceUntilIdle()
            logoutViewModel.logout()
            logoutViewModel.logout()
            advanceUntilIdle()

            assertEquals(1, logoutRepository.logoutCallCount)
            assertFalse(logoutViewModel.uiState.value.isAuthenticated)
            assertNull(logoutViewModel.uiState.value.userId)
        }

    @Test
    fun mapsOfflineTimeoutInvalidAndServerFailuresToDistinctMessages() =
        runTest(dispatcher) {
            val cases =
                listOf(
                    AuthResult.Failure(AppError.Offline) to LoginMessage.Offline,
                    AuthResult.Failure(AppError.Timeout) to LoginMessage.Timeout,
                    AuthResult.InvalidResponse to LoginMessage.InvalidResponse,
                    AuthResult.Failure(AppError.Http(500)) to LoginMessage.Unexpected,
                )

            cases.forEach { (result, expectedMessage) ->
                val caseRepository = FakeAuthRepository().apply { this.result = result }
                val caseViewModel = LoginViewModel(caseRepository)
                caseViewModel.updatePhoneNumber("13800138000")
                caseViewModel.updatePassword("abc123")
                caseViewModel.signIn()
                advanceUntilIdle()

                assertEquals(expectedMessage, caseViewModel.uiState.value.message)
                assertFalse(caseViewModel.uiState.value.isSubmitting)
                assertFalse(caseViewModel.uiState.value.isAuthenticated)
            }
        }

    @Test
    fun allowsManualRetryAfterTemporaryFailureWithoutDuplicateSubmission() =
        runTest(dispatcher) {
            repository.result = AuthResult.Failure(AppError.Offline)
            viewModel.updatePhoneNumber("13800138000")
            viewModel.updatePassword("abc123")
            viewModel.signIn()
            advanceUntilIdle()
            assertEquals(LoginMessage.Offline, viewModel.uiState.value.message)

            repository.result = AuthResult.Success("1001", UserMode.Child)
            viewModel.signIn()
            viewModel.signIn()
            advanceUntilIdle()

            assertEquals(2, repository.callCount)
            assertTrue(viewModel.uiState.value.isAuthenticated)
            assertEquals("", viewModel.uiState.value.password)
        }
}

private class FakeAuthRepository : AuthRepository {
    private val mutableAuthenticatedUserId = MutableStateFlow<String?>(null)
    private val mutableAuthenticatedUserMode = MutableStateFlow<UserMode?>(null)
    override val authenticatedUserId: StateFlow<String?> = mutableAuthenticatedUserId
    override val authenticatedUserMode: StateFlow<UserMode?> = mutableAuthenticatedUserMode
    var result: AuthResult = AuthResult.InvalidResponse
    var restoreResult: SessionRestoreResult = SessionRestoreResult.SignedOut
    var logoutResult: LogoutResult = LogoutResult.Success
    var callCount = 0
    var logoutCallCount = 0
    var phoneNumber: String? = null
    var password: String? = null
    var registrationCodeResult: RegistrationCodeResult = RegistrationCodeResult.Success
    var registrationResult: RegistrationResult = RegistrationResult.InvalidResponse
    var registrationCodeCallCount = 0
    var registrationCallCount = 0
    var registrationRequest: RegistrationRequest? = null

    override suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): AuthResult {
        callCount += 1
        this.phoneNumber = phoneNumber
        this.password = password
        return result.also {
            if (it is AuthResult.Success) {
                mutableAuthenticatedUserId.value = it.userId
                mutableAuthenticatedUserMode.value = it.userMode
            }
        }
    }

    override suspend fun requestRegistrationCode(phoneNumber: String): RegistrationCodeResult {
        registrationCodeCallCount += 1
        return registrationCodeResult
    }

    override suspend fun register(request: RegistrationRequest): RegistrationResult {
        registrationCallCount += 1
        registrationRequest = request
        return registrationResult.also {
            if (it is RegistrationResult.Success) {
                mutableAuthenticatedUserId.value = it.userId
                mutableAuthenticatedUserMode.value = it.userMode
            }
        }
    }

    override suspend fun restoreSession(): SessionRestoreResult = restoreResult

    override suspend fun logout(): LogoutResult =
        logoutResult.also {
            logoutCallCount += 1
            mutableAuthenticatedUserId.value = null
            mutableAuthenticatedUserMode.value = null
        }

    fun expireSession() {
        mutableAuthenticatedUserId.value = null
        mutableAuthenticatedUserMode.value = null
    }

    fun setAuthenticatedUser(
        userId: String,
        userMode: UserMode,
    ) {
        mutableAuthenticatedUserId.value = userId
        mutableAuthenticatedUserMode.value = userMode
    }
}
