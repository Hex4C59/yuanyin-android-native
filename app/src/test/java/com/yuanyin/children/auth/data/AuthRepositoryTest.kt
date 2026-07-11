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
import java.net.UnknownHostException

class AuthRepositoryTest {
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
                    .hostOnlyDomain("10.10.16.135")
                    .path("/lansys")
                    .httpOnly()
                    .build(),
            ),
        )
    }

    private fun httpException(statusCode: Int): retrofit2.HttpException =
        retrofit2.HttpException(retrofit2.Response.error<Any>(statusCode, "".toResponseBody()))

    private companion object {
        const val BASE_URL = "http://10.10.16.135:5000/lansys/"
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
    var logoutResponse = SimpleResponse("ok")
    var logoutFailure: Exception? = null
    var onSuccessfulSignIn: (() -> Unit)? = null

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

    override suspend fun getUser(userId: String): SessionUserResponse {
        userFailure?.let { throw it }
        return userResponse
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
