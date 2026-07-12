package com.yuanyin.children.profile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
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

    @Multipart
    @POST("user/avatar")
    suspend fun uploadAvatar(
        @Part("userID") userId: RequestBody,
        @Part file: MultipartBody.Part,
    ): AvatarUploadResponse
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

@Serializable
data class AvatarUploadResponse(
    val result: String? = null,
    val msg: String? = null,
    val avatar: String? = null,
)
