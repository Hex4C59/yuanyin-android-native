package com.yuanyin.children.auth.ui

import com.yuanyin.children.auth.credentials.InMemoryRememberedCredentialsStorage
import com.yuanyin.children.auth.credentials.RememberedCredentials
import com.yuanyin.children.auth.credentials.RememberedCredentialsStorage
import com.yuanyin.children.auth.data.AuthRepository
import com.yuanyin.children.auth.data.AuthResult
import com.yuanyin.children.auth.data.LogoutResult
import com.yuanyin.children.auth.data.RegistrationCodeResult
import com.yuanyin.children.auth.data.RegistrationRequest
import com.yuanyin.children.auth.data.RegistrationResult
import com.yuanyin.children.auth.data.SessionRestoreResult
import com.yuanyin.children.auth.data.UserModeSelectionResult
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
    private lateinit var rememberedCredentialsStorage: InMemoryRememberedCredentialsStorage
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeAuthRepository()
        rememberedCredentialsStorage = InMemoryRememberedCredentialsStorage()
        viewModel = LoginViewModel(repository, rememberedCredentialsStorage, dispatcher)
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
    fun acceptsBackendSupportedModernMobilePrefixesForSignInAndRegistration() =
        runTest(dispatcher) {
            repository.result = AuthResult.InvalidCredentials
            viewModel.updatePhoneNumber("19900000000")
            viewModel.updatePassword("abc123")
            viewModel.signIn()
            advanceUntilIdle()

            assertEquals(1, repository.callCount)
            assertEquals(LoginMessage.InvalidCredentials, viewModel.uiState.value.message)

            viewModel.showRegistration()
            viewModel.updateRegistrationPhoneNumber("16600000000")
            viewModel.requestRegistrationCode()
            advanceUntilIdle()

            assertEquals(1, repository.registrationCodeCallCount)
            assertEquals(RegistrationMessage.CodeReady, viewModel.uiState.value.registration.message)
        }

    @Test
    fun restoresRememberedCredentialsIntoTheSignedOutForm() =
        runTest(dispatcher) {
            val expected = RememberedCredentials("13800138000", "abc123")
            rememberedCredentialsStorage.write(expected)
            val restored = LoginViewModel(repository, rememberedCredentialsStorage, dispatcher)

            advanceUntilIdle()

            assertEquals(expected.phoneNumber, restored.uiState.value.phoneNumber)
            assertEquals(expected.password, restored.uiState.value.password)
            assertTrue(restored.uiState.value.rememberPassword)
        }

    @Test
    fun savesOnlyAfterSuccessfulPasswordLoginAndNeverOverwritesOnFailure() =
        runTest(dispatcher) {
            repository.result = AuthResult.Success("1001", UserMode.Child)
            viewModel.updatePhoneNumber("13800138000")
            viewModel.updatePassword("abc123")
            viewModel.updateRememberPassword(true)

            viewModel.signIn()
            advanceUntilIdle()

            assertEquals(
                RememberedCredentials("13800138000", "abc123"),
                rememberedCredentialsStorage.read(),
            )
            assertEquals("", viewModel.uiState.value.password)
            assertTrue(viewModel.uiState.value.rememberPassword)

            val failedRepository = FakeAuthRepository().apply { result = AuthResult.InvalidCredentials }
            val failedViewModel = LoginViewModel(failedRepository, rememberedCredentialsStorage, dispatcher)
            advanceUntilIdle()
            failedViewModel.updatePhoneNumber("13900139000")
            failedViewModel.updatePassword("wrong1")
            failedViewModel.signIn()
            advanceUntilIdle()

            assertEquals(LoginMessage.InvalidCredentials, failedViewModel.uiState.value.message)
            assertEquals(
                RememberedCredentials("13800138000", "abc123"),
                rememberedCredentialsStorage.read(),
            )
        }

    @Test
    fun uncheckingClearsImmediatelyAndLogoutRestoresAnOptedInCredential() =
        runTest(dispatcher) {
            rememberedCredentialsStorage.write(RememberedCredentials("13800138000", "abc123"))
            val restored = LoginViewModel(repository, rememberedCredentialsStorage, dispatcher)
            advanceUntilIdle()
            restored.updateRememberPassword(false)
            advanceUntilIdle()
            assertNull(rememberedCredentialsStorage.read())

            rememberedCredentialsStorage.write(RememberedCredentials("13800138000", "abc123"))
            repository.restoreResult = SessionRestoreResult.Authenticated("1001", UserMode.Child)
            repository.setAuthenticatedUser("1001", UserMode.Child)
            val authenticated = LoginViewModel(repository, rememberedCredentialsStorage, dispatcher)
            advanceUntilIdle()
            authenticated.logout()
            advanceUntilIdle()

            assertFalse(authenticated.uiState.value.isAuthenticated)
            assertEquals("13800138000", authenticated.uiState.value.phoneNumber)
            assertEquals("abc123", authenticated.uiState.value.password)
            assertTrue(authenticated.uiState.value.rememberPassword)
        }

    @Test
    fun degradesToNotRememberedWhenEncryptedStorageWriteFails() =
        runTest(dispatcher) {
            repository.result = AuthResult.Success("1001", UserMode.Child)
            val failingStorage = FailingRememberedCredentialsStorage()
            val failingViewModel = LoginViewModel(repository, failingStorage, dispatcher)
            failingViewModel.updatePhoneNumber("13800138000")
            failingViewModel.updatePassword("abc123")
            failingViewModel.updateRememberPassword(true)

            failingViewModel.signIn()
            advanceUntilIdle()

            assertTrue(failingViewModel.uiState.value.isAuthenticated)
            assertFalse(failingViewModel.uiState.value.rememberPassword)
            assertEquals("", failingViewModel.uiState.value.password)
            assertEquals(1, failingStorage.writeCount)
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
            assertNull(rememberedCredentialsStorage.read())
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
            val restoringViewModel =
                LoginViewModel(
                    restoringRepository,
                    InMemoryRememberedCredentialsStorage(),
                    dispatcher,
                )

            assertTrue(restoringViewModel.uiState.value.isRestoringSession)
            advanceUntilIdle()

            assertFalse(restoringViewModel.uiState.value.isRestoringSession)
            assertTrue(restoringViewModel.uiState.value.isAuthenticated)
            assertEquals("1001", restoringViewModel.uiState.value.userId)
            assertEquals(UserMode.Elder, restoringViewModel.uiState.value.userMode)
        }

    @Test
    fun switchesTheConfirmedUserModeOnceAndExposesSelectionFailure() =
        runTest(dispatcher) {
            repository.restoreResult = SessionRestoreResult.Authenticated("1001", UserMode.Child)
            repository.setAuthenticatedUser("1001", UserMode.Child)
            val authenticated =
                LoginViewModel(repository, InMemoryRememberedCredentialsStorage(), dispatcher)
            advanceUntilIdle()

            authenticated.selectUserMode(UserMode.Elder)
            authenticated.selectUserMode(UserMode.Elder)
            advanceUntilIdle()

            assertEquals(1, repository.modeSelectionCallCount)
            assertEquals(UserMode.Elder, authenticated.uiState.value.userMode)
            assertFalse(authenticated.uiState.value.isSelectingUserMode)
            assertFalse(authenticated.uiState.value.userModeSelectionFailed)

            repository.modeSelectionResult = UserModeSelectionResult.InvalidResponse
            authenticated.selectUserMode(UserMode.Child)
            advanceUntilIdle()

            assertEquals(UserMode.Elder, authenticated.uiState.value.userMode)
            assertTrue(authenticated.uiState.value.userModeSelectionFailed)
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
            val logoutViewModel =
                LoginViewModel(
                    logoutRepository,
                    InMemoryRememberedCredentialsStorage(),
                    dispatcher,
                )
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
                val caseViewModel =
                    LoginViewModel(
                        caseRepository,
                        InMemoryRememberedCredentialsStorage(),
                        dispatcher,
                    )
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

private class FailingRememberedCredentialsStorage : RememberedCredentialsStorage {
    var writeCount = 0

    override fun read(): RememberedCredentials? = null

    override fun write(credentials: RememberedCredentials): Boolean {
        writeCount += 1
        return false
    }

    override fun clear() = Unit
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
    var modeSelectionResult: UserModeSelectionResult = UserModeSelectionResult.Success
    var modeSelectionCallCount = 0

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

    override suspend fun selectUserMode(userMode: UserMode): UserModeSelectionResult {
        modeSelectionCallCount += 1
        return modeSelectionResult.also {
            if (it == UserModeSelectionResult.Success) {
                mutableAuthenticatedUserMode.value = userMode
            }
        }
    }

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
