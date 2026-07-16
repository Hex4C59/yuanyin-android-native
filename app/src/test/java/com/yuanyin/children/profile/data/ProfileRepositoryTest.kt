package com.yuanyin.children.profile.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.profile.model.UserProfile
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileRepositoryTest {
    @Test
    fun mapsCurrentBackendProfileAndLegacyEncodedFields() =
        runTest {
            val api = FakeProfileApi()
            api.response =
                ProfileResponse(
                    result = "success",
                    userId = 1001,
                    userName = "%E5%B0%8F%E5%85%83",
                    phoneNum = "13000000000",
                    sex = "boy",
                    province = "%E5%B9%BF%E4%B8%9C-%E6%B7%B1%E5%9C%B3",
                    birthday = "2018-06-01",
                    burdenType = "%E5%8F%91%E9%9F%B3%E9%9A%9C%E7%A2%8D",
                )
            val repository = DefaultProfileRepository(api)

            assertEquals(
                ProfileResult.Success(
                    UserProfile(
                        id = 1001,
                        name = "小元",
                        phoneNumber = "13000000000",
                        avatarUrl = "",
                        sex = "男",
                        province = "广东-深圳",
                        birthday = "2018-06-01",
                        burdenType = "发音障碍",
                    ),
                ),
                repository.getProfile("1001"),
            )
            assertEquals("1001", api.userId)
        }

    @Test
    fun acceptsInternalAvatarAndFallsBackFromPublicAvatarWithoutRejectingProfile() =
        runTest {
            val api = FakeProfileApi()
            val repository = DefaultProfileRepository(api)

            api.response =
                ProfileResponse("success", 1001, "小元", avatar = "https://emotionannotation.siat.ac.cn/avatar.png")
            assertEquals(
                "https://emotionannotation.siat.ac.cn/avatar.png",
                (repository.getProfile("1001") as ProfileResult.Success).profile.avatarUrl,
            )

            api.response = ProfileResponse("success", 1002, "小元")
            assertEquals(ProfileResult.InvalidResponse, repository.getProfile("1001"))

            api.response = ProfileResponse("success", 1001, "小元", avatar = "https://public.example/avatar.png")
            assertEquals(
                "",
                (repository.getProfile("1001") as ProfileResult.Success).profile.avatarUrl,
            )
            api.response = ProfileResponse("error", 1001, "小元")
            assertEquals(ProfileResult.InvalidResponse, repository.getProfile("1001"))
            assertEquals(ProfileResult.InvalidResponse, repository.getProfile("not-an-id"))
        }

    @Test
    fun mapsMissingHistoricalOptionalFieldsToUnsetValues() =
        runTest {
            val api = FakeProfileApi()
            api.response = ProfileResponse(result = "success", userId = 1001)
            val repository = DefaultProfileRepository(api)

            assertEquals(
                ProfileResult.Success(
                    UserProfile(
                        id = 1001,
                        name = "",
                        phoneNumber = "",
                        avatarUrl = "",
                        sex = "",
                        province = "",
                        birthday = "",
                        burdenType = "",
                    ),
                ),
                repository.getProfile("1001"),
            )
        }

    @Test
    fun exposesTimeoutWithoutRetrying() =
        runTest {
            val api = FakeProfileApi(waitForever = true)
            val repository = DefaultProfileRepository(api, timeoutMillis = 10)

            assertEquals(ProfileResult.Failure(AppError.Timeout), repository.getProfile("1001"))
            assertEquals(1, api.callCount)
        }

    @Test
    fun updatesOneProfileFieldAndVerifiesServerReadBack() =
        runTest {
            val api = FakeProfileApi()
            api.response = ProfileResponse("success", 1001, "旧昵称", sex = "m", burdenType = "无")
            val repository = DefaultProfileRepository(api)

            val nicknameResult = repository.updateNickname("1001", "  新昵称  ")
            assertEquals("新昵称", (nicknameResult as ProfileUpdateResult.Success).profile.name)
            assertEquals("新昵称", api.nickname)
            assertEquals(null, api.sex)
            assertEquals(null, api.burdenType)

            val sexResult = repository.updateSex("1001", "f")
            assertEquals("女", (sexResult as ProfileUpdateResult.Success).profile.sex)
            assertEquals("f", api.sex)

            val burdenResult = repository.updateBurdenType("1001", "功能性构音障碍")
            assertEquals(
                "功能性构音障碍",
                (burdenResult as ProfileUpdateResult.Success).profile.burdenType,
            )
            assertEquals("功能性构音障碍", api.burdenType)

            val birthdayResult = repository.updateBirthday("1001", "2018-06-01")
            assertEquals("2018-6-1", (birthdayResult as ProfileUpdateResult.Success).profile.birthday)
            assertEquals("2018-6-1", api.birthday)

            val provinceResult = repository.updateProvince("1001", "广东省-深圳市-南山区")
            assertEquals("广东省-深圳市-南山区", (provinceResult as ProfileUpdateResult.Success).profile.province)
            assertEquals("广东省-深圳市-南山区", api.province)
            assertEquals(5, api.updateCalls)
            assertEquals(5, api.callCount)
        }

    @Test
    fun rejectsInvalidEditValuesBeforeNetwork() =
        runTest {
            val api = FakeProfileApi()
            val repository = DefaultProfileRepository(api)

            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateNickname("1001", "   "))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateNickname("1001", "名".repeat(51)))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateSex("1001", "boy"))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateBurdenType("1001", "未知"))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateBirthday("1001", "2024-02-30"))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateProvince("1001", "广东省-深圳市"))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateProvince("1001", "广东省- -南山区"))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateSex("bad-id", "m"))
            assertEquals(0, api.updateCalls)
        }

    @Test
    fun rejectsUnconfirmedOrMismatchedUpdate() =
        runTest {
            val api = FakeProfileApi()
            api.response = ProfileResponse("success", 1001, "旧昵称")
            val repository = DefaultProfileRepository(api)

            api.updateResponse = ProfileUpdateResponse("fail", "err_update")
            assertEquals(ProfileUpdateResult.InvalidResponse, repository.updateNickname("1001", "新昵称"))

            api.updateResponse = ProfileUpdateResponse("success", "ok")
            api.reflectUpdates = false
            assertEquals(ProfileUpdateResult.InvalidResponse, repository.updateNickname("1001", "新昵称"))
        }

    @Test
    fun exposesUpdateTimeoutWithoutRetrying() =
        runTest {
            val api = FakeProfileApi(updateWaitForever = true)
            val repository = DefaultProfileRepository(api, timeoutMillis = 10)

            assertEquals(
                ProfileUpdateResult.Failure(AppError.Timeout),
                repository.updateSex("1001", "m"),
            )
            assertEquals(1, api.updateCalls)
        }

    @Test
    fun uploadsJpegAndVerifiesNormalizedInternalAvatar() =
        runTest {
            val api = FakeProfileApi()
            api.response = ProfileResponse("success", 1001, "小元")
            api.avatarUploadResponse =
                AvatarUploadResponse(
                    "success",
                    "ok",
                    "/lansys/local-media/user-generated/avatar/1001/avatar-test.jpg",
                )
            val repository = DefaultProfileRepository(api)
            val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 0xFF.toByte(), 0xD9.toByte())

            val result = repository.updateAvatar("1001", jpeg) as ProfileUpdateResult.Success

            assertEquals(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/user-generated/avatar/1001/avatar-test.jpg",
                result.profile.avatarUrl,
            )
            assertEquals(1, api.avatarUploadCalls)
        }

    @Test
    fun rejectsInvalidAvatarBeforeUpload() =
        runTest {
            val api = FakeProfileApi()
            val repository = DefaultProfileRepository(api)

            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateAvatar("1001", byteArrayOf(1, 2, 3)))
            assertEquals(ProfileUpdateResult.InvalidInput, repository.updateAvatar("bad", validJpeg()))
            assertEquals(0, api.avatarUploadCalls)
        }

    private fun validJpeg() = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
}

private class FakeProfileApi(
    var waitForever: Boolean = false,
    var updateWaitForever: Boolean = false,
) : ProfileApi {
    var response = ProfileResponse()
    var updateResponse = ProfileUpdateResponse("success", "ok")
    var reflectUpdates = true
    var userId: String? = null
    var callCount = 0
    var updateCalls = 0
    var nickname: String? = null
    var sex: String? = null
    var burdenType: String? = null
    var birthday: String? = null
    var province: String? = null
    var avatarUploadResponse = AvatarUploadResponse("success", "ok", "/lansys/local-media/avatar.jpg")
    var avatarUploadCalls = 0

    override suspend fun getProfile(userId: String): ProfileResponse {
        callCount += 1
        this.userId = userId
        if (waitForever) awaitCancellation()
        return response
    }

    override suspend fun updateProfile(
        userId: String,
        nickname: String?,
        sex: String?,
        burdenType: String?,
        birthday: String?,
        province: String?,
    ): ProfileUpdateResponse {
        updateCalls += 1
        this.userId = userId
        this.nickname = nickname
        this.sex = sex
        this.burdenType = burdenType
        this.birthday = birthday
        this.province = province
        if (updateWaitForever) awaitCancellation()
        if (reflectUpdates && updateResponse.result == "success") {
            response =
                response.copy(
                    userName = nickname ?: response.userName,
                    sex = sex ?: response.sex,
                    burdenType = burdenType ?: response.burdenType,
                    birthday = birthday ?: response.birthday,
                    province = province ?: response.province,
                )
        }
        return updateResponse
    }

    override suspend fun uploadAvatar(
        userId: RequestBody,
        file: MultipartBody.Part,
    ): AvatarUploadResponse {
        avatarUploadCalls += 1
        if (reflectUpdates && avatarUploadResponse.result == "success") {
            response = response.copy(avatar = avatarUploadResponse.avatar)
        }
        return avatarUploadResponse
    }
}
