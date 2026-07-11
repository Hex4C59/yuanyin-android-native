package com.yuanyin.children.auth.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.networkCall
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

interface AuthRepository {
    suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): AuthResult
}

sealed interface AuthResult {
    data class Success(
        val userId: String?,
    ) : AuthResult

    data object InvalidCredentials : AuthResult

    data class Failure(
        val error: AppError,
    ) : AuthResult

    data object InvalidResponse : AuthResult
}

class DefaultAuthRepository(
    private val authApi: AuthApi,
) : AuthRepository {
    override suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): AuthResult =
        when (val result = networkCall { authApi.signIn(phoneNumber, password) }) {
            is NetworkResult.Failure -> AuthResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toAuthResult()
        }

    private fun SignInResponse.toAuthResult(): AuthResult =
        when (msg) {
            "ok" -> AuthResult.Success(userId?.jsonPrimitive?.contentOrNull)
            "err_auth_failure" -> AuthResult.InvalidCredentials
            else -> AuthResult.InvalidResponse
        }
}
