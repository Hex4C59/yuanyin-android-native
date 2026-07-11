package com.yuanyin.children.profile.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.profile.model.UserProfile
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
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
    fun acceptsInternalAvatarAndRejectsMismatchedOrPublicProfile() =
        runTest {
            val api = FakeProfileApi()
            val repository = DefaultProfileRepository(api)

            api.response = ProfileResponse("success", 1001, "小元", avatar = "http://10.10.16.135/avatar.png")
            assertEquals(
                "http://10.10.16.135/avatar.png",
                (repository.getProfile("1001") as ProfileResult.Success).profile.avatarUrl,
            )

            api.response = ProfileResponse("success", 1002, "小元")
            assertEquals(ProfileResult.InvalidResponse, repository.getProfile("1001"))

            api.response = ProfileResponse("success", 1001, "小元", avatar = "https://public.example/avatar.png")
            assertEquals(ProfileResult.InvalidResponse, repository.getProfile("1001"))
            assertEquals(ProfileResult.InvalidResponse, repository.getProfile("not-an-id"))
        }

    @Test
    fun exposesTimeoutWithoutRetrying() =
        runTest {
            val api = FakeProfileApi(waitForever = true)
            val repository = DefaultProfileRepository(api, timeoutMillis = 10)

            assertEquals(ProfileResult.Failure(AppError.Timeout), repository.getProfile("1001"))
            assertEquals(1, api.callCount)
        }
}

private class FakeProfileApi(
    var waitForever: Boolean = false,
) : ProfileApi {
    var response = ProfileResponse()
    var userId: String? = null
    var callCount = 0

    override suspend fun getProfile(userId: String): ProfileResponse {
        callCount += 1
        this.userId = userId
        if (waitForever) awaitCancellation()
        return response
    }
}
