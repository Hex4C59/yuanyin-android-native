package com.yuanyin.children.auth.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.auth.session.PersistedSession
import com.yuanyin.children.auth.session.SessionManager
import com.yuanyin.children.auth.session.SessionStorage
import com.yuanyin.children.core.network.AppError
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Response
import java.net.UnknownHostException

class AuthRepositoryTest {
    @Test
    fun requestsTheBackendDevelopmentCodeAndMapsBusinessFailures() =
        runTest {
            val api = FakeAuthApi(SignInResponse())
            val repository = DefaultAuthRepository(api, SessionManager(BASE_URL, FakeSessionStorage()))

            assertEquals(RegistrationCodeResult.Success, repository.requestRegistrationCode("13800138000"))

            api.registrationCodeResponse =
                Response.error(
                    400,
                    """{"result":"fail","msg":"err_verification_required"}""".toResponseBody(),
                )
            assertEquals(
                RegistrationCodeResult.VerificationUnavailable,
                repository.requestRegistrationCode("13800138000"),
            )

            api.registrationCodeResponse = Response.error(429, "".toResponseBody())
            assertEquals(RegistrationCodeResult.RateLimited, repository.requestRegistrationCode("13800138000"))
        }

    @Test
    fun registersThenUsesPasswordSignInToCreateTheRealSession() =
        runTest {
            val api =
                FakeAuthApi(
                    SignInResponse(msg = "ok", userId = JsonPrimitive(101), userType = "elder"),
                )
            api.registrationResponse = Response.success(UserSignUpResponse("success", "ok", 101))
            val storage = FakeSessionStorage()
            val manager = SessionManager(BASE_URL, storage)
            api.onSuccessfulSignIn = { manager.receiveSessionCookie("registered-session") }
            val repository = DefaultAuthRepository(api, manager)

            assertEquals(
                RegistrationResult.Success("101", UserMode.Elder),
                repository.register(
                    RegistrationRequest("13800138000", "123456", "abc123", UserMode.Elder),
                ),
            )
            assertEquals(1, api.registrationCallCount)
            assertEquals(1, api.signInCallCount)
            assertEquals("123456", api.verificationCode)
            assertEquals("elder", api.registrationUserType)
            assertEquals(PersistedSession("101", "registered-session", "elder"), storage.session)
        }

    @Test
    fun mapsRegistrationErrorsWithoutRetryingTheWrite() =
        runTest {
            val api = FakeAuthApi(SignInResponse())
            val repository = DefaultAuthRepository(api, SessionManager(BASE_URL, FakeSessionStorage()))
            val request = RegistrationRequest("13800138000", "000000", "abc123", UserMode.Child)

            api.registrationResponse =
                Response.error(
                    400,
                    """{"result":"fail","msg":"err_verification_required"}""".toResponseBody(),
                )
            assertEquals(RegistrationResult.VerificationRejected, repository.register(request))

            api.registrationResponse =
                Response.error(
                    400,
                    """{"result":"fail","msg":"err_registration_fail"}""".toResponseBody(),
                )
            assertEquals(RegistrationResult.AlreadyRegistered, repository.register(request))
            assertEquals(2, api.registrationCallCount)
            assertEquals(0, api.signInCallCount)
        }

    @Test
    fun reportsCreatedAccountWhenTheFollowUpSignInCannotBeConfirmed() =
        runTest {
            val api = FakeAuthApi(SignInResponse(msg = "err_auth_failure"))
            api.registrationResponse = Response.success(UserSignUpResponse("success", "ok", 101))
            val storage = FakeSessionStorage()
            val repository = DefaultAuthRepository(api, SessionManager(BASE_URL, storage))

            assertEquals(
                RegistrationResult.RegisteredButSignInFailed,
                repository.register(
                    RegistrationRequest("13800138000", "123456", "abc123", UserMode.Child),
                ),
            )
            assertNull(storage.session)
        }

    @Test
    fun mapsSuccessfulAndRejectedCredentials() =
        runTest {
            val api =
                FakeAuthApi(
                    SignInResponse(msg = "ok", userId = JsonPrimitive(1001), userType = "child"),
                )
            val storage = FakeSessionStorage()
            val sessionManager = SessionManager(BASE_URL, storage)
            api.onSuccessfulSignIn = { sessionManager.receiveSessionCookie("session-value") }
            val repository = DefaultAuthRepository(api, sessionManager)

            assertEquals(
                AuthResult.Success("1001", UserMode.Child),
                repository.signIn("13800138000", "abc123"),
            )
            assertEquals(PersistedSession("1001", "session-value", "child"), storage.session)

            api.response = SignInResponse(msg = "err_auth_failure")
            assertEquals(AuthResult.InvalidCredentials, repository.signIn("13800138000", "abc123"))
            assertNull(storage.session)

            api.response = SignInResponse(msg = "ok", userId = JsonPrimitive(1001), userType = "adult")
            assertEquals(AuthResult.InvalidResponse, repository.signIn("13800138000", "abc123"))
            assertNull(storage.session)
        }

    @Test
    fun mapsUnknownResponsesAndNetworkFailures() =
        runTest {
            val api = FakeAuthApi(SignInResponse(msg = "unexpected"))
            val repository = DefaultAuthRepository(api, SessionManager(BASE_URL, FakeSessionStorage()))

            assertEquals(AuthResult.InvalidResponse, repository.signIn("13800138000", "abc123"))

            api.failure = UnknownHostException()
            assertEquals(
                AuthResult.Failure(AppError.Offline),
                repository.signIn("13800138000", "abc123"),
            )
            assertEquals(2, api.signInCallCount)
        }

    @Test
    fun mapsRealBackendUnauthorizedContractToInvalidCredentials() =
        runTest {
            val api = FakeAuthApi(SignInResponse())
            api.queuedSignInFailures.add(httpException(401))
            val repository = DefaultAuthRepository(api, SessionManager(BASE_URL, FakeSessionStorage()))

            assertEquals(AuthResult.InvalidCredentials, repository.signIn("13800138000", "abc123"))
            assertEquals(1, api.signInCallCount)
        }

    @Test
    fun retriesOneServerFailureButNeverRetriesTimeout() =
        runTest {
            val retryApi =
                FakeAuthApi(
                    SignInResponse(msg = "ok", userId = JsonPrimitive(1001), userType = "child"),
                )
            val retryManager = SessionManager(BASE_URL, FakeSessionStorage())
            retryApi.queuedSignInFailures.add(httpException(500))
            retryApi.onSuccessfulSignIn = { retryManager.receiveSessionCookie("retry-session") }
            val retryRepository =
                DefaultAuthRepository(
                    authApi = retryApi,
                    sessionManager = retryManager,
                    retryDelayMillis = 800,
                )

            assertEquals(
                AuthResult.Success("1001", UserMode.Child),
                retryRepository.signIn("13800138000", "abc123"),
            )
            assertEquals(2, retryApi.signInCallCount)

            val exhaustedApi =
                FakeAuthApi(
                    SignInResponse(msg = "ok", userId = JsonPrimitive(1001), userType = "child"),
                )
            exhaustedApi.queuedSignInFailures.add(httpException(500))
            exhaustedApi.queuedSignInFailures.add(httpException(503))
            val exhaustedRepository =
                DefaultAuthRepository(
                    authApi = exhaustedApi,
                    sessionManager = SessionManager(BASE_URL, FakeSessionStorage()),
                    retryDelayMillis = 0,
                )

            assertEquals(
                AuthResult.Failure(AppError.Http(503)),
                exhaustedRepository.signIn("13800138000", "abc123"),
            )
            assertEquals(2, exhaustedApi.signInCallCount)

            val timeoutApi = FakeAuthApi(SignInResponse())
            timeoutApi.signInDelayMillis = 5_001
            val timeoutRepository =
                DefaultAuthRepository(
                    authApi = timeoutApi,
                    sessionManager = SessionManager(BASE_URL, FakeSessionStorage()),
                    signInTimeoutMillis = 5_000,
                )

            assertEquals(
                AuthResult.Failure(AppError.Timeout),
                timeoutRepository.signIn("13800138000", "abc123"),
            )
            assertEquals(1, timeoutApi.signInCallCount)
        }

    @Test
    fun restoresValidatedSessionAndRejectsMismatchedIdentity() =
        runTest {
            val storage = FakeSessionStorage(PersistedSession("1001", "session-value"))
            val manager = SessionManager(BASE_URL, storage)
            val api = FakeAuthApi(SignInResponse())
            api.userResponse = SessionUserResponse(JsonPrimitive(1001), userType = "elder")
            val repository = DefaultAuthRepository(api, manager)

            assertEquals(
                SessionRestoreResult.Authenticated("1001", UserMode.Elder),
                repository.restoreSession(),
            )
            assertEquals(PersistedSession("1001", "session-value", "elder"), storage.session)

            api.userResponse = SessionUserResponse(JsonPrimitive(2002), userType = "elder")
            assertEquals(SessionRestoreResult.SignedOut, repository.restoreSession())
            assertNull(storage.session)
        }

    @Test
    fun restoresTheBackendModeWhenThePersistedModeIsStale() =
        runTest {
            val storage = FakeSessionStorage(PersistedSession("1001", "session-value", "elder"))
            val manager = SessionManager(BASE_URL, storage)
            val api = FakeAuthApi(SignInResponse())
            api.userResponse = SessionUserResponse(JsonPrimitive(1001), userType = "child")
            val repository = DefaultAuthRepository(api, manager)

            assertEquals(
                SessionRestoreResult.Authenticated("1001", UserMode.Child),
                repository.restoreSession(),
            )
            assertEquals(PersistedSession("1001", "session-value", "child"), storage.session)
        }

    @Test
    fun persistsAUserModeOnlyAfterTheBackendConfirmsTheChange() =
        runTest {
            val storage = FakeSessionStorage(PersistedSession("1001", "session-value", "child"))
            val manager = SessionManager(BASE_URL, storage)
            val api = FakeAuthApi(SignInResponse())
            api.userResponse = SessionUserResponse(JsonPrimitive(1001), userType = "elder")
            val repository = DefaultAuthRepository(api, manager)

            assertEquals(UserModeSelectionResult.Success, repository.selectUserMode(UserMode.Elder))

            assertEquals(UserMode.Elder, manager.authenticatedUserMode.value)
            assertEquals(PersistedSession("1001", "session-value", "elder"), storage.session)
            assertEquals(1, api.userModeUpdateCallCount)
            assertEquals("1001", api.userModeUpdateUserId)
            assertEquals("elder", api.updatedUserType)
            assertEquals(1, api.getUserCallCount)
        }

    @Test
    fun keepsTheCurrentModeWhenTheBackendDoesNotApplyTheChange() =
        runTest {
            val storage = FakeSessionStorage(PersistedSession("1001", "session-value", "child"))
            val manager = SessionManager(BASE_URL, storage)
            val api = FakeAuthApi(SignInResponse())
            api.userResponse = SessionUserResponse(JsonPrimitive(1001), userType = "child")
            val repository = DefaultAuthRepository(api, manager)

            assertEquals(
                UserModeSelectionResult.InvalidResponse,
                repository.selectUserMode(UserMode.Elder),
            )

            assertEquals(UserMode.Child, manager.authenticatedUserMode.value)
            assertEquals(PersistedSession("1001", "session-value", "child"), storage.session)
            assertEquals(1, api.userModeUpdateCallCount)
            assertEquals(1, api.getUserCallCount)
        }

    @Test
    fun keepsSessionOnTemporaryRestoreFailureButClearsItOnUnauthorized() =
        runTest {
            val storage = FakeSessionStorage(PersistedSession("1001", "session-value"))
            val manager = SessionManager(BASE_URL, storage)
            val api = FakeAuthApi(SignInResponse())
            val repository = DefaultAuthRepository(api, manager)

            api.userFailure = UnknownHostException()
            assertEquals(
                SessionRestoreResult.Unavailable(AppError.Offline),
                repository.restoreSession(),
            )
            assertEquals("1001", manager.authenticatedUserId.value)

            api.userFailure = retrofit2.HttpException(retrofit2.Response.error<Any>(401, "".toResponseBody()))
            assertEquals(SessionRestoreResult.SignedOut, repository.restoreSession())
            assertNull(storage.session)
        }

    @Test
    fun logoutAlwaysClearsLocalSessionEvenWhenServerIsUnavailable() =
        runTest {
            val storage = FakeSessionStorage(PersistedSession("1001", "session-value"))
            val manager = SessionManager(BASE_URL, storage)
            val api = FakeAuthApi(SignInResponse())
            api.logoutFailure = UnknownHostException()
            val repository = DefaultAuthRepository(api, manager)

            assertEquals(LogoutResult.Failure(AppError.Offline), repository.logout())
            assertFalse(manager.hasCompleteSession())
            assertNull(storage.session)
        }

    private fun SessionManager.receiveSessionCookie(value: String) {
        saveFromResponse(
            "$BASE_URL/user/passSignIn".toHttpUrl(),
            listOf(
                Cookie
                    .Builder()
                    .name("JSESSIONID")
                    .value(value)
                    .hostOnlyDomain("emotionannotation.siat.ac.cn")
                    .path("/lansys")
                    .httpOnly()
                    .build(),
            ),
        )
    }

    private fun httpException(statusCode: Int): retrofit2.HttpException =
        retrofit2.HttpException(retrofit2.Response.error<Any>(statusCode, "".toResponseBody()))

    private companion object {
        const val BASE_URL = "https://emotionannotation.siat.ac.cn/lansys/"
    }
}

private class FakeAuthApi(
    var response: SignInResponse,
) : AuthApi {
    var failure: Exception? = null
    val queuedSignInFailures = ArrayDeque<Exception>()
    var signInDelayMillis = 0L
    var signInCallCount = 0
    var userResponse = SessionUserResponse()
    var userFailure: Exception? = null
    var getUserCallCount = 0
    var userModeUpdateResponse = SimpleResponse("ok")
    var userModeUpdateFailure: Exception? = null
    var userModeUpdateCallCount = 0
    var userModeUpdateUserId: String? = null
    var updatedUserType: String? = null
    var logoutResponse = SimpleResponse("ok")
    var logoutFailure: Exception? = null
    var onSuccessfulSignIn: (() -> Unit)? = null
    var registrationCodeResponse: Response<SimpleResponse> = Response.success(SimpleResponse("ok", "success"))
    var registrationResponse: Response<UserSignUpResponse> = Response.success(UserSignUpResponse())
    var registrationCallCount = 0
    var verificationCode: String? = null
    var registrationUserType: String? = null

    override suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): SignInResponse {
        signInCallCount += 1
        delay(signInDelayMillis)
        if (queuedSignInFailures.isNotEmpty()) throw queuedSignInFailures.removeFirst()
        failure?.let { throw it }
        if (response.msg == "ok") onSuccessfulSignIn?.invoke()
        return response
    }

    override suspend fun requestRegistrationCode(phoneNumber: String): Response<SimpleResponse> =
        registrationCodeResponse

    override suspend fun register(
        phoneNumber: String,
        verificationCode: String,
        password: String,
        userType: String,
    ): Response<UserSignUpResponse> {
        registrationCallCount += 1
        this.verificationCode = verificationCode
        registrationUserType = userType
        return registrationResponse
    }

    override suspend fun getUser(userId: String): SessionUserResponse {
        getUserCallCount += 1
        userFailure?.let { throw it }
        return userResponse
    }

    override suspend fun updateUserMode(
        userId: String,
        userType: String,
    ): SimpleResponse {
        userModeUpdateCallCount += 1
        userModeUpdateUserId = userId
        updatedUserType = userType
        userModeUpdateFailure?.let { throw it }
        return userModeUpdateResponse
    }

    override suspend fun logout(): SimpleResponse {
        logoutFailure?.let { throw it }
        return logoutResponse
    }
}

private class FakeSessionStorage(
    var session: PersistedSession? = null,
) : SessionStorage {
    override fun read(): PersistedSession? = session

    override fun write(session: PersistedSession) {
        this.session = session
    }

    override fun clear() {
        session = null
    }
}
