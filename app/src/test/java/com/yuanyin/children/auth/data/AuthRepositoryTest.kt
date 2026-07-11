package com.yuanyin.children.auth.data

import com.yuanyin.children.auth.session.PersistedSession
import com.yuanyin.children.auth.session.SessionManager
import com.yuanyin.children.auth.session.SessionStorage
import com.yuanyin.children.core.network.AppError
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
            val api = FakeAuthApi(SignInResponse(msg = "ok", userId = JsonPrimitive(1001)))
            val storage = FakeSessionStorage()
            val sessionManager = SessionManager(BASE_URL, storage)
            api.onSuccessfulSignIn = { sessionManager.receiveSessionCookie("session-value") }
            val repository = DefaultAuthRepository(api, sessionManager)

            assertEquals(AuthResult.Success("1001"), repository.signIn("13800138000", "abc123"))
            assertEquals(PersistedSession("1001", "session-value"), storage.session)

            api.response = SignInResponse(msg = "err_auth_failure")
            assertEquals(AuthResult.InvalidCredentials, repository.signIn("13800138000", "abc123"))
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
        }

    @Test
    fun restoresValidatedSessionAndRejectsMismatchedIdentity() =
        runTest {
            val storage = FakeSessionStorage(PersistedSession("1001", "session-value"))
            val manager = SessionManager(BASE_URL, storage)
            val api = FakeAuthApi(SignInResponse())
            api.userResponse = SessionUserResponse(JsonPrimitive(1001))
            val repository = DefaultAuthRepository(api, manager)

            assertEquals(SessionRestoreResult.Authenticated("1001"), repository.restoreSession())

            api.userResponse = SessionUserResponse(JsonPrimitive(2002))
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

    private companion object {
        const val BASE_URL = "http://10.10.16.135:5000/lansys/"
    }
}

private class FakeAuthApi(
    var response: SignInResponse,
) : AuthApi {
    var failure: Exception? = null
    var userResponse = SessionUserResponse()
    var userFailure: Exception? = null
    var logoutResponse = SimpleResponse("ok")
    var logoutFailure: Exception? = null
    var onSuccessfulSignIn: (() -> Unit)? = null

    override suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): SignInResponse {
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
