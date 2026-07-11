package com.yuanyin.children.profile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path

interface ProfileApi {
    @GET("user/{id}")
    suspend fun getProfile(
        @Path("id") userId: String,
    ): ProfileResponse
}

@Serializable
data class ProfileResponse(
    val result: String? = null,
    @SerialName("userID") val userId: Int? = null,
    val userName: String? = null,
    val phoneNum: String? = null,
    val avatar: String? = null,
    val sex: String? = null,
    val province: String? = null,
    val birthday: String? = null,
    val burdenType: String? = null,
    val userType: String? = null,
)
