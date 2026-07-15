package com.yuanyin.children.training.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface TrainingApi {
    @FormUrlEncoded
    @POST("user/getMycourses")
    suspend fun getOwnedCourses(
        @Field("userID") userId: String,
        @Field("roletype") roleType: String,
    ): OwnedCourseListResponse

    @FormUrlEncoded
    @POST("course/getCourseStage")
    suspend fun getStages(
        @Field("userID") userId: String,
        @Field("courseID") courseId: Int,
        @Field("templateID") templateId: Int,
    ): TrainingStageListResponse

    @FormUrlEncoded
    @POST("resource/getPartInfo")
    suspend fun getQuestion(
        @Field("userID") userId: String,
        @Field("courseID") courseId: Int,
        @Field("stageID") stageId: Int,
        @Field("curpage") page: Int,
    ): TrainingPartResponse

    @FormUrlEncoded
    @POST("training/recordTraining")
    suspend fun recordTraining(
        @Field("userID") userId: String,
        @Field("courseID") courseId: Int,
        @Field("partID") partId: Int,
        @Field("voiceURL") voiceUrl: String,
        @Field("turn") turn: String,
        @Field("status") status: Int,
    ): TrainingRecordResponse

    @Multipart
    @POST("training/uploadToneFeatures")
    suspend fun uploadToneFeatures(
        @Part("userID") userId: RequestBody,
        @Part("courseID") courseId: RequestBody,
        @Part("partID") partId: RequestBody,
        @Part("turn") turn: RequestBody,
        @Part pcm: MultipartBody.Part,
        @Part plp: MultipartBody.Part,
    ): ToneFeatureUploadResponse
}

@Serializable
data class OwnedCourseListResponse(
    val result: String? = null,
    val courses: List<OwnedCourseDto>? = null,
)

@Serializable
data class OwnedCourseDto(
    @SerialName("courseID") val id: Int? = null,
    @SerialName("tempateID") val templateId: Int? = null,
    @SerialName("courseTitle") val title: String? = null,
    @SerialName("coursePic") val imageUrl: String? = null,
    @SerialName("stageLeared") val learnedStageCount: Int? = null,
    @SerialName("stageTotal") val totalStageCount: Int? = null,
)

@Serializable
data class TrainingStageListResponse(
    val result: String? = null,
    val turn: String? = null,
    val courses: List<TrainingStageDto>? = null,
)

@Serializable
data class TrainingStageDto(
    @SerialName("stageID") val id: Int? = null,
    @SerialName("stageName") val title: String? = null,
    @SerialName("stageLearnedTimes") val learnedTimes: Int? = null,
    @SerialName("stageStatus") val status: Int? = null,
    @SerialName("partsTotal") val totalParts: Int? = null,
    @SerialName("stageEnName") val backendTemplateName: String? = null,
    @SerialName("endTime") val lastCompletedAt: String? = null,
)

@Serializable
data class TrainingPartResponse(
    val result: String? = null,
    val parts: List<TrainingPartDto>? = null,
)

@Serializable
data class TrainingPartDto(
    @SerialName("partsID") val id: Int? = null,
    val data: String? = null,
)

@Serializable
data class TrainingRecordResponse(
    val result: String? = null,
    val msg: String? = null,
)

@Serializable
data class ToneFeatureUploadResponse(
    val result: String? = null,
    val msg: String? = null,
    @SerialName("pcmURL") val pcmUrl: String? = null,
    @SerialName("plpURL") val plpUrl: String? = null,
)
