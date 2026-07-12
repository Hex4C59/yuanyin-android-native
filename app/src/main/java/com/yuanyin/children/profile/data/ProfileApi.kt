package com.yuanyin.children.profile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ProfileApi {
    @GET("user/{id}")
    suspend fun getProfile(
        @Path("id") userId: String,
    ): ProfileResponse

    @FormUrlEncoded
    @POST("user/{id}")
    suspend fun updateProfile(
        @Path("id") userId: String,
        @Field("nickname") nickname: String? = null,
        @Field("sex") sex: String? = null,
        @Field("burdenType") burdenType: String? = null,
        @Field("birthday") birthday: String? = null,
        @Field("province") province: String? = null,
    ): ProfileUpdateResponse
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

@Serializable
data class ProfileUpdateResponse(
    val result: String? = null,
    val msg: String? = null,
)
