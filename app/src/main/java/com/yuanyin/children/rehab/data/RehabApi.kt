package com.yuanyin.children.rehab.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface RehabApi {
    @Multipart
    @POST("ai/render/audio")
    suspend fun renderAudio(
        @Part file: MultipartBody.Part,
        @Part("vowel") vowel: RequestBody,
        @Part("outputFormat") outputFormat: RequestBody,
    ): Response<RehabResponse>
}

@Serializable
data class RehabResponse(
    val success: Boolean? = null,
    val status: String? = null,
    val error: String? = null,
    val message: String? = null,
    @SerialName("output_format") val outputFormat: String? = null,
    @SerialName("profile_trajectory_video_url") val profileTrajectoryVideoUrl: String? = null,
    @SerialName("output_url") val outputUrl: String? = null,
)
