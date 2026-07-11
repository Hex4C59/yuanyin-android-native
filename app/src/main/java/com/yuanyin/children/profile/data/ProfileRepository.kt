package com.yuanyin.children.profile.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.profile.model.UserProfile
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

interface ProfileRepository {
    suspend fun getProfile(userId: String): ProfileResult
}

sealed interface ProfileResult {
    data class Success(
        val profile: UserProfile,
    ) : ProfileResult

    data object InvalidResponse : ProfileResult

    data class Failure(
        val error: AppError,
    ) : ProfileResult
}

class DefaultProfileRepository(
    private val profileApi: ProfileApi,
    private val timeoutMillis: Long = 5_000L,
) : ProfileRepository {
    override suspend fun getProfile(userId: String): ProfileResult {
        val expectedId = userId.toIntOrNull() ?: return ProfileResult.InvalidResponse
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { profileApi.getProfile(userId) }
            } ?: return ProfileResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> ProfileResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toProfileResult(expectedId)
        }
    }

    private fun ProfileResponse.toProfileResult(expectedId: Int): ProfileResult {
        if (result != "success" || userId != expectedId) return ProfileResult.InvalidResponse
        val displayName = userName.decodeStoredText().takeIf(String::isNotBlank) ?: return ProfileResult.InvalidResponse
        val approvedAvatar =
            avatar
                ?.takeIf(String::isNotBlank)
                ?.approvedInternalMediaUrlOrNull()
                ?: ""
        if (!avatar.isNullOrBlank() && approvedAvatar.isBlank()) return ProfileResult.InvalidResponse
        return ProfileResult.Success(
            UserProfile(
                id = expectedId,
                name = displayName,
                phoneNumber = phoneNum.orEmpty(),
                avatarUrl = approvedAvatar,
                sex = sex.toSexLabel(),
                province = province.decodeStoredText(),
                birthday = birthday.orEmpty(),
                burdenType = burdenType.decodeStoredText(),
            ),
        )
    }
}

private fun String?.decodeStoredText(): String {
    if (this.isNullOrBlank()) return ""
    return runCatching {
        URLDecoder.decode(replace("+", "%2B"), StandardCharsets.UTF_8.name())
    }.getOrDefault(this)
}

private fun String?.toSexLabel(): String =
    when (this?.lowercase()) {
        "m", "boy", "男" -> "男"
        "f", "girl", "女" -> "女"
        else -> ""
    }
