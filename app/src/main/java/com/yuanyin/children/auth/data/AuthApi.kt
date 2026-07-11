package com.yuanyin.children.auth.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface AuthApi {
    @FormUrlEncoded
    @POST("user/passSignIn")
    suspend fun signIn(
        @Field("uid") phoneNumber: String,
        @Field("password") password: String,
    ): SignInResponse

    @GET("user/{id}")
    suspend fun getUser(
        @Path("id") userId: String,
    ): SessionUserResponse

    @POST("user/logout")
    suspend fun logout(): SimpleResponse
}

@Serializable
data class SignInResponse(
    val msg: String? = null,
    @SerialName("userID") val userId: JsonElement? = null,
    val userType: String? = null,
)

@Serializable
data class SessionUserResponse(
    @SerialName("userID") val userId: JsonElement? = null,
    val userType: String? = null,
)

@Serializable
data class SimpleResponse(
    val msg: String? = null,
)
