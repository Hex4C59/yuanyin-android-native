package com.yuanyin.children.profile.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.profile.model.UserProfile
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

interface ProfileRepository {
    suspend fun getProfile(userId: String): ProfileResult

    suspend fun updateNickname(
        userId: String,
        nickname: String,
    ): ProfileUpdateResult

    suspend fun updateSex(
        userId: String,
        sex: String,
    ): ProfileUpdateResult

    suspend fun updateBurdenType(
        userId: String,
        burdenType: String,
    ): ProfileUpdateResult

    suspend fun updateBirthday(
        userId: String,
        birthday: String,
    ): ProfileUpdateResult

    suspend fun updateProvince(
        userId: String,
        province: String,
    ): ProfileUpdateResult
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

sealed interface ProfileUpdateResult {
    data class Success(
        val profile: UserProfile,
    ) : ProfileUpdateResult

    data object InvalidInput : ProfileUpdateResult

    data object InvalidResponse : ProfileUpdateResult

    data class Failure(
        val error: AppError,
    ) : ProfileUpdateResult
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

    override suspend fun updateNickname(
        userId: String,
        nickname: String,
    ): ProfileUpdateResult {
        val normalized = nickname.trim()
        if (normalized.isEmpty() || normalized.codePointCount() > MAX_NICKNAME_CODE_POINTS) {
            return ProfileUpdateResult.InvalidInput
        }
        return updateAndVerify(userId, nickname = normalized) { it.name == normalized }
    }

    override suspend fun updateSex(
        userId: String,
        sex: String,
    ): ProfileUpdateResult {
        if (sex !in SEX_VALUES) return ProfileUpdateResult.InvalidInput
        val expectedLabel = if (sex == "m") "男" else "女"
        return updateAndVerify(userId, sex = sex) { it.sex == expectedLabel }
    }

    override suspend fun updateBurdenType(
        userId: String,
        burdenType: String,
    ): ProfileUpdateResult {
        if (burdenType !in BURDEN_TYPES) return ProfileUpdateResult.InvalidInput
        return updateAndVerify(userId, burdenType = burdenType) { it.burdenType == burdenType }
    }

    override suspend fun updateBirthday(
        userId: String,
        birthday: String,
    ): ProfileUpdateResult {
        val normalized = birthday.toBackendBirthday() ?: return ProfileUpdateResult.InvalidInput
        return updateAndVerify(userId, birthday = normalized) { it.birthday == normalized }
    }

    override suspend fun updateProvince(
        userId: String,
        province: String,
    ): ProfileUpdateResult {
        val normalized = province.trim()
        val parts = normalized.split('-')
        if (parts.size != 3 || parts.any { it.isBlank() || it != it.trim() }) {
            return ProfileUpdateResult.InvalidInput
        }
        return updateAndVerify(userId, province = normalized) { it.province == normalized }
    }

    private suspend fun updateAndVerify(
        userId: String,
        nickname: String? = null,
        sex: String? = null,
        burdenType: String? = null,
        birthday: String? = null,
        province: String? = null,
        matches: (UserProfile) -> Boolean,
    ): ProfileUpdateResult {
        if (userId.toIntOrNull() == null) return ProfileUpdateResult.InvalidInput
        val updateResult =
            withTimeoutOrNull(timeoutMillis) {
                networkCall {
                    profileApi.updateProfile(
                        userId = userId,
                        nickname = nickname,
                        sex = sex,
                        burdenType = burdenType,
                        birthday = birthday,
                        province = province,
                    )
                }
            } ?: return ProfileUpdateResult.Failure(AppError.Timeout)

        when (updateResult) {
            is NetworkResult.Failure -> return ProfileUpdateResult.Failure(updateResult.error)
            is NetworkResult.Success -> {
                if (updateResult.value.result != "success" || updateResult.value.msg != "ok") {
                    return ProfileUpdateResult.InvalidResponse
                }
            }
        }

        return when (val profileResult = getProfile(userId)) {
            is ProfileResult.Success -> {
                if (matches(profileResult.profile)) {
                    ProfileUpdateResult.Success(profileResult.profile)
                } else {
                    ProfileUpdateResult.InvalidResponse
                }
            }
            ProfileResult.InvalidResponse -> ProfileUpdateResult.InvalidResponse
            is ProfileResult.Failure -> ProfileUpdateResult.Failure(profileResult.error)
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

    private companion object {
        const val MAX_NICKNAME_CODE_POINTS = 50
        val SEX_VALUES = setOf("m", "f")
        val BURDEN_TYPES = setOf("自闭症", "听觉障碍", "功能性构音障碍", "言语发音迟缓", "无")
    }
}

private fun String.codePointCount(): Int = codePointCount(0, length)

private fun String.toBackendBirthday(): String? =
    try {
        val date =
            LocalDate.parse(
                trim(),
                DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT),
            )
        if (date.isAfter(LocalDate.now())) null else date.format(DateTimeFormatter.ofPattern("uuuu-M-d"))
    } catch (_: DateTimeParseException) {
        null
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
