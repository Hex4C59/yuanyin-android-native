package com.yuanyin.children.auth.data

import com.yuanyin.children.core.network.AppError
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.UnknownHostException

class AuthRepositoryTest {
    @Test
    fun mapsSuccessfulAndRejectedCredentials() =
        runTest {
            val api = FakeAuthApi(SignInResponse(msg = "ok", userId = JsonPrimitive(1001)))
            val repository = DefaultAuthRepository(api)

            assertEquals(AuthResult.Success("1001"), repository.signIn("13800138000", "abc123"))

            api.response = SignInResponse(msg = "err_auth_failure")
            assertEquals(AuthResult.InvalidCredentials, repository.signIn("13800138000", "abc123"))
        }

    @Test
    fun mapsUnknownResponsesAndNetworkFailures() =
        runTest {
            val api = FakeAuthApi(SignInResponse(msg = "unexpected"))
            val repository = DefaultAuthRepository(api)

            assertEquals(AuthResult.InvalidResponse, repository.signIn("13800138000", "abc123"))

            api.failure = UnknownHostException()
            assertEquals(
                AuthResult.Failure(AppError.Offline),
                repository.signIn("13800138000", "abc123"),
            )
        }
}

private class FakeAuthApi(
    var response: SignInResponse,
) : AuthApi {
    var failure: Exception? = null

    override suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): SignInResponse {
        failure?.let { throw it }
        return response
    }
}
