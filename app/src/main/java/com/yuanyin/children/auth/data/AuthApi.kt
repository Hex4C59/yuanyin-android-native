package com.yuanyin.children.auth.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface AuthApi {
    @FormUrlEncoded
    @POST("user/passSignIn")
    suspend fun signIn(
        @Field("uid") phoneNumber: String,
        @Field("password") password: String,
    ): SignInResponse
}

@Serializable
data class SignInResponse(
    val msg: String? = null,
    @SerialName("userID") val userId: JsonElement? = null,
)
