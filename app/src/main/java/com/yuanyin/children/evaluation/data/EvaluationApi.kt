package com.yuanyin.children.evaluation.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface EvaluationApi {
    @FormUrlEncoded
    @POST("evaluation/getEvaluations")
    suspend fun getTemplates(
        @Field("userID") userId: String,
        @Field("roletype") roleType: String,
    ): EvaluationTemplatesResponse

    @FormUrlEncoded
    @POST("evaluation/getEvaLists")
    suspend fun getStages(
        @Field("userID") userId: String,
        @Field("templateID") templateId: Int,
    ): EvaluationStagesResponse

    @FormUrlEncoded
    @POST("evaluation/getPartInfo")
    suspend fun getPart(
        @Field("userID") userId: String,
        @Field("stageID") stageId: Int,
        @Field("curpage") page: Int,
    ): EvaluationPartResponse

    @Multipart
    @POST("evaluation/uploadVoice")
    suspend fun uploadVoice(
        @Part("userID") userId: RequestBody,
        @Part("partID") partId: RequestBody,
        @Part("turn") turn: RequestBody,
        @Part file: MultipartBody.Part,
    ): EvaluationVoiceUploadResponse

    @FormUrlEncoded
    @POST("evaluation/recordEval")
    suspend fun recordEvaluation(
        @Field("userID") userId: String,
        @Field("partID") partId: Int,
        @Field("voiceURL") voiceUrl: String,
        @Field("res") score: Float,
        @Field("turn") turn: String,
        @Field("status") status: Int,
    ): EvaluationRecordResponse

    @FormUrlEncoded
    @POST("cognitive/groups")
    suspend fun getCognitiveGroups(
        @Field("userID") userId: String,
    ): CognitiveGroupsResponse

    @FormUrlEncoded
    @POST("cognitive/questions")
    suspend fun getCognitiveQuestions(
        @Field("userID") userId: String,
        @Field("groupID") groupId: Int,
    ): CognitiveQuestionsResponse
}

@Serializable
data class EvaluationTemplatesResponse(
    val result: String? = null,
    val evaluations: List<EvaluationTemplateDto>? = null,
)

@Serializable
data class EvaluationTemplateDto(
    val status: Int? = null,
    @SerialName("tempateID") val templateId: Int? = null,
    @SerialName("templateName") val name: String? = null,
    @SerialName("templatePic") val imageUrl: String? = null,
)

@Serializable
data class EvaluationStagesResponse(
    val result: String? = null,
    val turn: String? = null,
    val stages: List<EvaluationStageDto>? = null,
)

@Serializable
data class EvaluationStageDto(
    @SerialName("stageID") val id: Int? = null,
    @SerialName("stageName") val name: String? = null,
    @SerialName("stagePic") val imageUrl: String? = null,
    @SerialName("partsTotal") val totalParts: Int? = null,
    @SerialName("stageEnName") val backendName: String? = null,
    @SerialName("evalTimes") val evaluationCount: Int? = null,
    @SerialName("endTime") val lastEvaluatedAt: String? = null,
)

@Serializable
data class EvaluationPartResponse(
    val result: String? = null,
    @SerialName("partsID") val partId: Int? = null,
    val data: String? = null,
)

@Serializable
data class EvaluationVoiceUploadResponse(
    val result: String? = null,
    @SerialName("voiceURL") val voiceUrl: String? = null,
    val msg: String? = null,
)

@Serializable
data class EvaluationRecordResponse(
    val result: String? = null,
    val msg: String? = null,
)

@Serializable
data class CognitiveGroupsResponse(
    val result: String? = null,
    val groups: List<CognitiveGroupDto>? = null,
)

@Serializable
data class CognitiveGroupDto(
    @SerialName("groupID") val id: Int? = null,
    @SerialName("groupName") val name: String? = null,
    val provider: String? = null,
    @SerialName("estimatedMinutes") val estimatedMinutes: Int? = null,
    @SerialName("questionCount") val questionCount: Int? = null,
    val description: String? = null,
)

@Serializable
data class CognitiveQuestionsResponse(
    val result: String? = null,
    @SerialName("groupID") val groupId: Int? = null,
    @SerialName("groupName") val groupName: String? = null,
    @SerialName("estimatedMinutes") val estimatedMinutes: Int? = null,
    val questions: List<CognitiveQuestionDto>? = null,
)

@Serializable
data class CognitiveQuestionDto(
    @SerialName("questionID") val id: Int? = null,
    @SerialName("groupID") val groupId: Int? = null,
    val title: String? = null,
    @SerialName("questionType") val type: String? = null,
    @SerialName("questionContent") val content: String? = null,
    @SerialName("questionSoundFile") val questionAudio: String? = null,
    @SerialName("titleSoundFile") val titleAudio: String? = null,
    @SerialName("testGoal") val goal: String? = null,
    val description: String? = null,
    @SerialName("questionRemark") val questionRemark: String? = null,
    @SerialName("titleRemark") val titleRemark: String? = null,
    @SerialName("answerTimes") val answerSeconds: Int? = null,
    @SerialName("showTimes") val showSeconds: Int? = null,
    val weight: Int? = null,
)
