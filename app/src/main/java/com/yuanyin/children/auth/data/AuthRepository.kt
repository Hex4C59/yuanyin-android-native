package com.yuanyin.children.auth.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.auth.session.SessionManager
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.networkCall
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

interface AuthRepository {
    val authenticatedUserId: StateFlow<String?>
    val authenticatedUserMode: StateFlow<UserMode?>

    suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): AuthResult

    suspend fun restoreSession(): SessionRestoreResult

    suspend fun logout(): LogoutResult
}

sealed interface AuthResult {
    data class Success(
        val userId: String,
        val userMode: UserMode,
    ) : AuthResult

    data object InvalidCredentials : AuthResult

    data class Failure(
        val error: AppError,
    ) : AuthResult

    data object InvalidResponse : AuthResult
}

sealed interface SessionRestoreResult {
    data class Authenticated(
        val userId: String,
        val userMode: UserMode,
    ) : SessionRestoreResult

    data object SignedOut : SessionRestoreResult

    data class Unavailable(
        val error: AppError,
    ) : SessionRestoreResult
}

sealed interface LogoutResult {
    data object Success : LogoutResult

    data class Failure(
        val error: AppError,
    ) : LogoutResult
}

class DefaultAuthRepository(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager,
    private val signInTimeoutMillis: Long = DEFAULT_SIGN_IN_TIMEOUT_MILLIS,
    private val retryDelayMillis: Long = DEFAULT_RETRY_DELAY_MILLIS,
) : AuthRepository {
    override val authenticatedUserId: StateFlow<String?> = sessionManager.authenticatedUserId
    override val authenticatedUserMode: StateFlow<UserMode?> = sessionManager.authenticatedUserMode

    override suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): AuthResult {
        var retryCount = 0
        while (true) {
            val result = signInOnce(phoneNumber, password)
            if (result.isRetryableServerFailure() && retryCount < MAX_SERVER_RETRIES) {
                retryCount += 1
                delay(retryDelayMillis)
            } else {
                return result
            }
        }
    }

    private suspend fun signInOnce(
        phoneNumber: String,
        password: String,
    ): AuthResult {
        sessionManager.beginSignIn()
        val result =
            withTimeoutOrNull(signInTimeoutMillis) {
                networkCall { authApi.signIn(phoneNumber, password) }
            } ?: return AuthResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure ->
                if (result.error == AppError.Http(401)) {
                    AuthResult.InvalidCredentials
                } else {
                    AuthResult.Failure(result.error)
                }
            is NetworkResult.Success -> result.value.toAuthResult()
        }
    }

    override suspend fun restoreSession(): SessionRestoreResult {
        val userId = authenticatedUserId.value
        if (userId == null || !sessionManager.hasCompleteSession()) {
            sessionManager.clear()
            return SessionRestoreResult.SignedOut
        }

        return when (val result = networkCall { authApi.getUser(userId) }) {
            is NetworkResult.Success -> {
                val responseUserId =
                    result.value.userId
                        ?.jsonPrimitive
                        ?.contentOrNull
                val userMode = UserMode.fromApiValue(result.value.userType)
                if (
                    responseUserId == userId &&
                    userMode != null &&
                    sessionManager.markAuthenticated(
                        userId = userId,
                        userMode = userMode,
                    )
                ) {
                    SessionRestoreResult.Authenticated(userId, userMode)
                } else {
                    sessionManager.clear()
                    SessionRestoreResult.SignedOut
                }
            }
            is NetworkResult.Failure -> {
                val error = result.error
                if (error is AppError.Http && (error.statusCode == 401 || error.statusCode == 403)) {
                    sessionManager.clear()
                    SessionRestoreResult.SignedOut
                } else {
                    SessionRestoreResult.Unavailable(error)
                }
            }
        }
    }

    override suspend fun logout(): LogoutResult =
        try {
            when (val result = networkCall { authApi.logout() }) {
                is NetworkResult.Success ->
                    if (result.value.msg == "ok") {
                        LogoutResult.Success
                    } else {
                        LogoutResult.Failure(AppError.InvalidResponse)
                    }
                is NetworkResult.Failure -> LogoutResult.Failure(result.error)
            }
        } finally {
            sessionManager.clear()
        }

    private fun SignInResponse.toAuthResult(): AuthResult =
        when (msg) {
            "ok" -> {
                val authenticatedUserId = userId?.jsonPrimitive?.contentOrNull
                val userMode = UserMode.fromApiValue(userType)
                if (
                    authenticatedUserId != null &&
                    userMode != null &&
                    sessionManager.markAuthenticated(authenticatedUserId, userMode)
                ) {
                    AuthResult.Success(authenticatedUserId, userMode)
                } else {
                    sessionManager.clear()
                    AuthResult.InvalidResponse
                }
            }
            "err_auth_failure" -> AuthResult.InvalidCredentials
            else -> {
                sessionManager.clear()
                AuthResult.InvalidResponse
            }
        }

    private fun AuthResult.isRetryableServerFailure(): Boolean =
        this is AuthResult.Failure && error is AppError.Http && error.statusCode >= 500

    private companion object {
        const val DEFAULT_SIGN_IN_TIMEOUT_MILLIS = 5_000L
        const val DEFAULT_RETRY_DELAY_MILLIS = 800L
        const val MAX_SERVER_RETRIES = 1
    }
}
