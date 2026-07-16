package com.yuanyin.children.auth.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.auth.session.SessionManager
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.networkCall
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.Response

interface AuthRepository {
    val authenticatedUserId: StateFlow<String?>
    val authenticatedUserMode: StateFlow<UserMode?>

    suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): AuthResult

    suspend fun requestRegistrationCode(phoneNumber: String): RegistrationCodeResult

    suspend fun register(request: RegistrationRequest): RegistrationResult

    suspend fun restoreSession(): SessionRestoreResult

    suspend fun selectUserMode(userMode: UserMode): UserModeSelectionResult

    suspend fun logout(): LogoutResult
}

data class RegistrationRequest(
    val phoneNumber: String,
    val verificationCode: String,
    val password: String,
    val userMode: UserMode,
)

sealed interface RegistrationCodeResult {
    data object Success : RegistrationCodeResult

    data object InvalidPhoneNumber : RegistrationCodeResult

    data object VerificationUnavailable : RegistrationCodeResult

    data object RateLimited : RegistrationCodeResult

    data object InvalidResponse : RegistrationCodeResult

    data class Failure(
        val error: AppError,
    ) : RegistrationCodeResult
}

sealed interface RegistrationResult {
    data class Success(
        val userId: String,
        val userMode: UserMode,
    ) : RegistrationResult

    data object AlreadyRegistered : RegistrationResult

    data object VerificationRejected : RegistrationResult

    data object InvalidPhoneNumber : RegistrationResult

    data object InvalidPassword : RegistrationResult

    data object InvalidUserMode : RegistrationResult

    data object RateLimited : RegistrationResult

    data object RegisteredButSignInFailed : RegistrationResult

    data object InvalidResponse : RegistrationResult

    data class Failure(
        val error: AppError,
    ) : RegistrationResult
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

sealed interface UserModeSelectionResult {
    data object Success : UserModeSelectionResult

    data object InvalidResponse : UserModeSelectionResult

    data object PersistenceFailure : UserModeSelectionResult

    data class Failure(
        val error: AppError,
    ) : UserModeSelectionResult
}

class DefaultAuthRepository(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager,
    private val signInTimeoutMillis: Long = DEFAULT_SIGN_IN_TIMEOUT_MILLIS,
    private val retryDelayMillis: Long = DEFAULT_RETRY_DELAY_MILLIS,
    private val json: Json = Json { ignoreUnknownKeys = true },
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

    override suspend fun requestRegistrationCode(phoneNumber: String): RegistrationCodeResult {
        val result =
            withTimeoutOrNull(signInTimeoutMillis) {
                networkCall { authApi.requestRegistrationCode(phoneNumber) }
            } ?: return RegistrationCodeResult.Failure(AppError.Timeout)
        return when (result) {
            is NetworkResult.Failure -> RegistrationCodeResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toRegistrationCodeResult()
        }
    }

    override suspend fun register(request: RegistrationRequest): RegistrationResult {
        val result =
            withTimeoutOrNull(signInTimeoutMillis) {
                networkCall {
                    authApi.register(
                        phoneNumber = request.phoneNumber,
                        verificationCode = request.verificationCode,
                        password = request.password,
                        userType = request.userMode.apiValue,
                    )
                }
            } ?: return RegistrationResult.Failure(AppError.Timeout)
        val registration =
            when (result) {
                is NetworkResult.Failure -> return RegistrationResult.Failure(result.error)
                is NetworkResult.Success -> result.value.toRegistrationResult()
            }
        if (registration is RegistrationFailure) return registration.result
        check(registration is RegisteredUser)

        return when (val signInResult = signIn(request.phoneNumber, request.password)) {
            is AuthResult.Success -> {
                if (signInResult.userId == registration.userId.toString() &&
                    signInResult.userMode == request.userMode
                ) {
                    RegistrationResult.Success(signInResult.userId, signInResult.userMode)
                } else {
                    sessionManager.clear()
                    RegistrationResult.RegisteredButSignInFailed
                }
            }
            else -> {
                sessionManager.clear()
                RegistrationResult.RegisteredButSignInFailed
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
                val backendUserMode = UserMode.fromApiValue(result.value.userType)
                if (
                    responseUserId == userId &&
                    backendUserMode != null &&
                    sessionManager.markAuthenticated(
                        userId = userId,
                        userMode = backendUserMode,
                    )
                ) {
                    SessionRestoreResult.Authenticated(userId, backendUserMode)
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

    override suspend fun selectUserMode(userMode: UserMode): UserModeSelectionResult {
        val userId = authenticatedUserId.value ?: return UserModeSelectionResult.PersistenceFailure
        val updateResult =
            withTimeoutOrNull(signInTimeoutMillis) {
                networkCall { authApi.updateUserMode(userId, userMode.apiValue) }
            } ?: return UserModeSelectionResult.Failure(AppError.Timeout)
        when (updateResult) {
            is NetworkResult.Failure -> return UserModeSelectionResult.Failure(updateResult.error)
            is NetworkResult.Success ->
                if (updateResult.value.msg != "ok") {
                    return UserModeSelectionResult.InvalidResponse
                }
        }

        val verificationResult =
            withTimeoutOrNull(signInTimeoutMillis) {
                networkCall { authApi.getUser(userId) }
            } ?: return UserModeSelectionResult.Failure(AppError.Timeout)
        when (verificationResult) {
            is NetworkResult.Failure -> return UserModeSelectionResult.Failure(verificationResult.error)
            is NetworkResult.Success -> {
                val verifiedUserId =
                    verificationResult.value.userId
                        ?.jsonPrimitive
                        ?.contentOrNull
                val verifiedUserMode = UserMode.fromApiValue(verificationResult.value.userType)
                if (verifiedUserId != userId || verifiedUserMode != userMode) {
                    return UserModeSelectionResult.InvalidResponse
                }
            }
        }

        return if (sessionManager.updateUserMode(userMode)) {
            UserModeSelectionResult.Success
        } else {
            sessionManager.clear()
            UserModeSelectionResult.PersistenceFailure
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

    private fun Response<SimpleResponse>.toRegistrationCodeResult(): RegistrationCodeResult {
        if (isSuccessful && body()?.msg == "ok") return RegistrationCodeResult.Success
        if (code() >= 500) return RegistrationCodeResult.Failure(AppError.Http(code()))
        return when (businessMessage<SimpleResponse>()) {
            "err_invalid_phone_number" -> RegistrationCodeResult.InvalidPhoneNumber
            "err_verification_required" -> RegistrationCodeResult.VerificationUnavailable
            "err_rate_limited" -> RegistrationCodeResult.RateLimited
            null -> if (code() == 429) RegistrationCodeResult.RateLimited else RegistrationCodeResult.InvalidResponse
            else -> RegistrationCodeResult.InvalidResponse
        }
    }

    private fun Response<UserSignUpResponse>.toRegistrationResult(): RegistrationResponseMapping {
        val response = body()
        if (isSuccessful && response?.result == "success" && response.msg == "ok" && response.id != null) {
            return RegisteredUser(response.id)
        }
        if (code() >= 500) return RegistrationFailure(RegistrationResult.Failure(AppError.Http(code())))
        val result =
            when (businessMessage<UserSignUpResponse>()) {
                "err_registration_fail" -> RegistrationResult.AlreadyRegistered
                "err_verification_required" -> RegistrationResult.VerificationRejected
                "err_invalid_phone_number" -> RegistrationResult.InvalidPhoneNumber
                "err_invalid_password" -> RegistrationResult.InvalidPassword
                "err_invalid_user_type" -> RegistrationResult.InvalidUserMode
                "err_rate_limited" -> RegistrationResult.RateLimited
                null -> if (code() == 429) RegistrationResult.RateLimited else RegistrationResult.InvalidResponse
                else -> RegistrationResult.InvalidResponse
            }
        return RegistrationFailure(result)
    }

    private inline fun <reified T> Response<*>.businessMessage(): String? {
        val content = errorBody()?.string()?.takeIf(String::isNotBlank) ?: return null
        return try {
            when (val decoded = json.decodeFromString<T>(content)) {
                is SimpleResponse -> decoded.msg
                is UserSignUpResponse -> decoded.msg
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val DEFAULT_SIGN_IN_TIMEOUT_MILLIS = 5_000L
        const val DEFAULT_RETRY_DELAY_MILLIS = 800L
        const val MAX_SERVER_RETRIES = 1
    }
}

private sealed interface RegistrationResponseMapping

private data class RegisteredUser(
    val userId: Int,
) : RegistrationResponseMapping

private data class RegistrationFailure(
    val result: RegistrationResult,
) : RegistrationResponseMapping
