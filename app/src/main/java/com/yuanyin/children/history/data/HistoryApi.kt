package com.yuanyin.children.history.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface HistoryApi {
    @FormUrlEncoded
    @POST("user/trainingHistory")
    suspend fun getLearningHistory(
        @Field("userID") userId: String,
    ): LearningHistoryResponse

    @FormUrlEncoded
    @POST("eval/getAll")
    suspend fun getEvaluationHistory(
        @Field("userID") userId: String,
        @Field("templateID") templateId: Int = 4,
    ): Response<EvaluationHistoryResponse>
}

@Serializable
data class LearningHistoryResponse(
    val result: String? = null,
    val history: List<LearningHistoryDto>? = null,
)

@Serializable
data class LearningHistoryDto(
    @SerialName("courseID") val courseId: Int? = null,
    val courseName: String? = null,
    @SerialName("templateID") val templateId: Int? = null,
    val datetime: String? = null,
    val learnedTimes: Int? = null,
)

@Serializable
data class EvaluationHistoryResponse(
    val result: String? = null,
    val msg: String? = null,
    val results: List<EvaluationHistoryDto>? = null,
)

@Serializable
data class EvaluationHistoryDto(
    val id: String? = null,
    val score: Double? = null,
    val templateName: String? = null,
    val datetime: String? = null,
    @SerialName("templateID") val templateId: Int? = null,
)

@Serializable
data class HistoryErrorResponse(
    val result: String? = null,
    val msg: String? = null,
)
