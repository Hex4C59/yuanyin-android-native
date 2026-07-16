package com.yuanyin.children.evaluation.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.core.stage.StageTemplateFamily
import com.yuanyin.children.core.stage.StageTemplateRegistry
import com.yuanyin.children.core.stage.StageTemplateResolution
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationExercise
import com.yuanyin.children.evaluation.model.EvaluationPromptOption
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationStageCatalog
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URI

interface EvaluationRepository {
    suspend fun getCatalog(
        userId: String,
        userMode: UserMode,
    ): EvaluationCatalogResult

    suspend fun getStages(
        userId: String,
        templateId: Int,
    ): EvaluationStagesResult

    suspend fun getExercise(
        userId: String,
        templateId: Int,
    ): EvaluationExerciseResult

    suspend fun submitRecording(
        userId: String,
        exercise: EvaluationExercise,
        upload: EvaluationUploadFile,
        score: Float,
    ): EvaluationSubmissionResult

    suspend fun getCognitiveQuestions(
        userId: String,
        groupId: Int,
    ): CognitiveQuestionsResult
}

sealed interface EvaluationCatalogResult {
    data class Success(
        val templates: List<EvaluationTemplate>,
        val cognitiveGroups: List<CognitiveGroup>,
    ) : EvaluationCatalogResult

    data object Empty : EvaluationCatalogResult

    data object InvalidResponse : EvaluationCatalogResult

    data class Failure(
        val error: AppError,
    ) : EvaluationCatalogResult
}

sealed interface EvaluationStagesResult {
    data class Success(
        val catalog: EvaluationStageCatalog,
    ) : EvaluationStagesResult

    data object Empty : EvaluationStagesResult

    data object InvalidResponse : EvaluationStagesResult

    data class Failure(
        val error: AppError,
    ) : EvaluationStagesResult
}

sealed interface EvaluationExerciseResult {
    data class Success(
        val exercise: EvaluationExercise,
    ) : EvaluationExerciseResult

    data object Empty : EvaluationExerciseResult

    data object InvalidResponse : EvaluationExerciseResult

    data class Failure(
        val error: AppError,
    ) : EvaluationExerciseResult
}

enum class EvaluationUploadFormat(
    val extension: String,
) {
    Pcm("pcm"),
    Plp("plp"),
}

data class EvaluationUploadFile(
    val absolutePath: String,
    val format: EvaluationUploadFormat,
) {
    init {
        require(
            (absolutePath.startsWith('/') || File(absolutePath).isAbsolute) &&
                ".." !in absolutePath.replace('\\', '/').split('/'),
        )
    }
}

sealed interface EvaluationSubmissionResult {
    data object Success : EvaluationSubmissionResult

    data object InvalidRequest : EvaluationSubmissionResult

    data object InvalidResponse : EvaluationSubmissionResult

    data class Failure(
        val error: AppError,
    ) : EvaluationSubmissionResult
}

sealed interface CognitiveQuestionsResult {
    data class Success(
        val questionSet: CognitiveQuestionSet,
    ) : CognitiveQuestionsResult

    data object Empty : CognitiveQuestionsResult

    data object InvalidResponse : CognitiveQuestionsResult

    data class Failure(
        val error: AppError,
    ) : CognitiveQuestionsResult
}

class DefaultEvaluationRepository(
    private val api: EvaluationApi,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : EvaluationRepository {
    override suspend fun getCatalog(
        userId: String,
        userMode: UserMode,
    ): EvaluationCatalogResult {
        if (userId.isBlank()) return EvaluationCatalogResult.InvalidResponse
        val templates = timedCall { api.getTemplates(userId, userMode.apiValue) }
        if (templates is NetworkResult.Failure) return EvaluationCatalogResult.Failure(templates.error)
        val templateResponse = (templates as NetworkResult.Success).value
        val mappedTemplates = templateResponse.toModels() ?: return EvaluationCatalogResult.InvalidResponse

        val groups =
            if (userMode == UserMode.Elder) {
                when (val response = timedCall { api.getCognitiveGroups(userId) }) {
                    is NetworkResult.Failure -> return EvaluationCatalogResult.Failure(response.error)
                    is NetworkResult.Success ->
                        response.value.toModels()
                            ?: return EvaluationCatalogResult.InvalidResponse
                }
            } else {
                emptyList()
            }
        return if (mappedTemplates.isEmpty() && groups.isEmpty()) {
            EvaluationCatalogResult.Empty
        } else {
            EvaluationCatalogResult.Success(mappedTemplates, groups)
        }
    }

    override suspend fun getStages(
        userId: String,
        templateId: Int,
    ): EvaluationStagesResult {
        if (userId.isBlank() || templateId <= 0) return EvaluationStagesResult.InvalidResponse
        return when (val result = timedCall { api.getStages(userId, templateId) }) {
            is NetworkResult.Failure -> EvaluationStagesResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toModel(templateId)
        }
    }

    override suspend fun getExercise(
        userId: String,
        templateId: Int,
    ): EvaluationExerciseResult {
        val catalog =
            when (val result = getStages(userId, templateId)) {
                is EvaluationStagesResult.Success -> result.catalog
                EvaluationStagesResult.Empty -> return EvaluationExerciseResult.Empty
                EvaluationStagesResult.InvalidResponse -> return EvaluationExerciseResult.InvalidResponse
                is EvaluationStagesResult.Failure -> return EvaluationExerciseResult.Failure(result.error)
            }
        val stage = catalog.stages.singleOrNull() ?: return EvaluationExerciseResult.InvalidResponse
        if (stage.totalParts != 1) return EvaluationExerciseResult.InvalidResponse
        return when (val result = timedCall { api.getPart(userId, stage.id, 1) }) {
            is NetworkResult.Failure -> EvaluationExerciseResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toExercise(catalog, stage)
        }
    }

    override suspend fun submitRecording(
        userId: String,
        exercise: EvaluationExercise,
        upload: EvaluationUploadFile,
        score: Float,
    ): EvaluationSubmissionResult {
        val policy = exercise.stage.template.submissionPolicy() ?: return EvaluationSubmissionResult.InvalidRequest
        if (
            userId.isBlank() ||
            exercise.partId <= 0 ||
            !score.isFinite() ||
            upload.format != policy.format ||
            !File(upload.absolutePath).isFile
        ) {
            return EvaluationSubmissionResult.InvalidRequest
        }
        val uploadResult =
            withTimeoutOrNull(SUBMISSION_TIMEOUT_MILLIS) {
                networkCall {
                    api.uploadVoice(
                        userId = userId.toRequestBody(TEXT_MEDIA_TYPE),
                        partId = exercise.partId.toString().toRequestBody(TEXT_MEDIA_TYPE),
                        turn = exercise.turn.toRequestBody(TEXT_MEDIA_TYPE),
                        file =
                            MultipartBody.Part.createFormData(
                                "file",
                                "evaluation.${upload.format.extension}",
                                File(upload.absolutePath).asRequestBody(BINARY_MEDIA_TYPE),
                            ),
                    )
                }
            } ?: return EvaluationSubmissionResult.Failure(AppError.Timeout)
        val uploadResponse =
            when (uploadResult) {
                is NetworkResult.Failure -> return EvaluationSubmissionResult.Failure(uploadResult.error)
                is NetworkResult.Success -> uploadResult.value
            }
        if (uploadResponse.result != "success") return EvaluationSubmissionResult.InvalidResponse
        val voiceUrl =
            uploadResponse.voiceUrl?.trim().approvedEvaluationVoiceUrl(userId, exercise)
                ?: return EvaluationSubmissionResult.InvalidResponse
        return when (
            val record =
                timedCall {
                    api.recordEvaluation(
                        userId = userId,
                        partId = exercise.partId,
                        voiceUrl = voiceUrl,
                        score = score,
                        turn = exercise.turn,
                        status = policy.status,
                    )
                }
        ) {
            is NetworkResult.Failure -> EvaluationSubmissionResult.Failure(record.error)
            is NetworkResult.Success ->
                if (record.value.result == "success") {
                    EvaluationSubmissionResult.Success
                } else {
                    EvaluationSubmissionResult.InvalidResponse
                }
        }
    }

    override suspend fun getCognitiveQuestions(
        userId: String,
        groupId: Int,
    ): CognitiveQuestionsResult {
        if (userId.isBlank() || groupId <= 0) return CognitiveQuestionsResult.InvalidResponse
        return when (val result = timedCall { api.getCognitiveQuestions(userId, groupId) }) {
            is NetworkResult.Failure -> CognitiveQuestionsResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toModel(groupId)
        }
    }

    private suspend fun <T> timedCall(block: suspend () -> T): NetworkResult<T> =
        withTimeoutOrNull(timeoutMillis) { networkCall(block) }
            ?: NetworkResult.Failure(AppError.Timeout)

    private fun EvaluationTemplatesResponse.toModels(): List<EvaluationTemplate>? {
        if (result != "success") return null
        return evaluations?.map { dto ->
            val id = dto.templateId?.takeIf { it > 0 } ?: return null
            val name = dto.name?.trim()?.takeIf(String::isNotBlank) ?: return null
            val image =
                dto.imageUrl
                    .orEmpty()
                    .trim()
                    .approvedInternalMediaUrlOrNull()
                    ?.takeIf(String::isNotBlank)
                    ?: return null
            val completed =
                when (dto.status) {
                    0 -> false
                    1 -> true
                    else -> return null
                }
            EvaluationTemplate(
                id = id,
                name = name,
                imageUrl = image,
                isCompleted = completed,
                isCollection = id == COURSE_EVALUATION_TEMPLATE_ID,
            )
        } ?: return null
    }

    private fun CognitiveGroupsResponse.toModels(): List<CognitiveGroup>? {
        if (result != "success") return null
        return groups?.map { dto ->
            CognitiveGroup(
                id = dto.id?.takeIf { it > 0 } ?: return null,
                name = dto.name?.trim()?.takeIf(String::isNotBlank) ?: return null,
                estimatedMinutes = dto.estimatedMinutes?.takeIf { it >= 0 } ?: return null,
                questionCount = dto.questionCount?.takeIf { it > 0 } ?: return null,
                description = dto.description.orEmpty().trim(),
            )
        } ?: return null
    }

    private fun EvaluationStagesResponse.toModel(templateId: Int): EvaluationStagesResult {
        if (result != "success") return EvaluationStagesResult.InvalidResponse
        val rawStages = stages ?: return EvaluationStagesResult.InvalidResponse
        if (rawStages.isEmpty()) return EvaluationStagesResult.Empty
        val mapped =
            rawStages.map { dto ->
                val resolved = StageTemplateRegistry.resolve(dto.backendName)
                val stageTemplate =
                    (resolved as? StageTemplateResolution.Supported)
                        ?.template
                        ?.takeIf { it.family == StageTemplateFamily.Evaluation }
                        ?: return EvaluationStagesResult.InvalidResponse
                val image =
                    dto.imageUrl
                        .orEmpty()
                        .trim()
                        .approvedInternalMediaUrlOrNull()
                        ?.takeIf(String::isNotBlank)
                        ?: return EvaluationStagesResult.InvalidResponse
                runCatching {
                    EvaluationStage(
                        id = dto.id ?: return EvaluationStagesResult.InvalidResponse,
                        name = dto.name.orEmpty().trim(),
                        imageUrl = image,
                        totalParts = dto.totalParts ?: return EvaluationStagesResult.InvalidResponse,
                        template = stageTemplate,
                        evaluationCount = dto.evaluationCount ?: 0,
                        lastEvaluatedAt = dto.lastEvaluatedAt.orEmpty().trim(),
                    )
                }.getOrNull() ?: return EvaluationStagesResult.InvalidResponse
            }
        val catalog =
            runCatching {
                EvaluationStageCatalog(templateId, turn.orEmpty().trim(), mapped)
            }.getOrNull() ?: return EvaluationStagesResult.InvalidResponse
        return EvaluationStagesResult.Success(catalog)
    }

    private fun EvaluationPartResponse.toExercise(
        catalog: EvaluationStageCatalog,
        stage: EvaluationStage,
    ): EvaluationExerciseResult {
        if (result != "success") return EvaluationExerciseResult.InvalidResponse
        val id = partId?.takeIf { it > 0 } ?: return EvaluationExerciseResult.InvalidResponse
        val root =
            runCatching { json.parseToJsonElement(data.orEmpty()).jsonObject }.getOrNull()
                ?: return EvaluationExerciseResult.InvalidResponse
        val instruction =
            root.text("text").takeIf(String::isNotBlank)
                ?: return EvaluationExerciseResult.InvalidResponse
        val pictures = root["pictures"] as? JsonObject
        val nestedOptions =
            ((pictures?.get("picture_url") as? JsonArray).orEmpty()).mapNotNull { element ->
                val option = element as? JsonObject ?: return@mapNotNull null
                val image = option.media("picture_url") ?: return@mapNotNull null
                EvaluationPromptOption(option.text("text"), image)
            }
        val singlePicture = pictures?.media("picture_url").orEmpty()
        val promptText = pictures?.text("text").orEmpty().replace("<br>", "\n", ignoreCase = true)
        val sampleAudio =
            root.media("sound_url")
                ?: root.media("sound_Url")
                ?: pictures?.media("sound_Url")
                ?: ""
        val poster = root.media("poster_url") ?: singlePicture
        val options =
            if (nestedOptions.isNotEmpty()) {
                nestedOptions
            } else {
                pictures
                    ?.filterValues { it is kotlinx.serialization.json.JsonPrimitive }
                    ?.mapNotNull { (label, value) ->
                        val image =
                            value.jsonPrimitive.content.approvedInternalMediaUrlOrNull() ?: return@mapNotNull null
                        EvaluationPromptOption(label, image)
                    }.orEmpty()
            }
        return runCatching {
            EvaluationExercise(
                templateId = catalog.templateId,
                turn = catalog.turn,
                stage = stage,
                partId = id,
                instruction = instruction,
                promptText = promptText,
                posterUrl = poster,
                animationUrl = root.media("animation_url").orEmpty(),
                sampleAudioUrl = sampleAudio,
                options = options,
            )
        }.fold(
            onSuccess = { EvaluationExerciseResult.Success(it) },
            onFailure = { EvaluationExerciseResult.InvalidResponse },
        )
    }

    private fun CognitiveQuestionsResponse.toModel(expectedGroupId: Int): CognitiveQuestionsResult {
        if (result != "success" || (groupId != null && groupId != expectedGroupId)) {
            return CognitiveQuestionsResult.InvalidResponse
        }
        val rawQuestions = questions ?: return CognitiveQuestionsResult.InvalidResponse
        if (rawQuestions.isEmpty()) return CognitiveQuestionsResult.Empty
        val mapped =
            rawQuestions.map { dto ->
                if (dto.groupId != null &&
                    dto.groupId != expectedGroupId
                ) {
                    return CognitiveQuestionsResult.InvalidResponse
                }
                val content = dto.content.orEmpty().trim()
                val isImage = content.isImageReference()
                val image = if (isImage) content.approvedInternalMediaUrlOrNull()?.takeIf(String::isNotBlank) else ""
                if (isImage && image == null) return CognitiveQuestionsResult.InvalidResponse
                val questionAudio =
                    dto.questionAudio.approvedOptionalMedia() ?: return CognitiveQuestionsResult.InvalidResponse
                val titleAudio =
                    dto.titleAudio.approvedOptionalMedia() ?: return CognitiveQuestionsResult.InvalidResponse
                runCatching {
                    CognitiveQuestion(
                        id = dto.id ?: return CognitiveQuestionsResult.InvalidResponse,
                        groupId = expectedGroupId,
                        title = dto.title.orEmpty().trim(),
                        type = dto.type.orEmpty().trim(),
                        contentText = if (isImage) "" else content,
                        imageUrl = image.orEmpty(),
                        questionAudioUrl = questionAudio,
                        titleAudioUrl = titleAudio,
                        goal = dto.goal.orEmpty().trim(),
                        description = dto.description.orEmpty().trim(),
                        questionRemark = dto.questionRemark.orEmpty().trim(),
                        titleRemark = dto.titleRemark.orEmpty().trim(),
                        answerSeconds = dto.answerSeconds,
                        showSeconds = dto.showSeconds,
                        weight = dto.weight,
                    )
                }.getOrNull() ?: return CognitiveQuestionsResult.InvalidResponse
            }
        val set =
            runCatching {
                CognitiveQuestionSet(
                    groupId = expectedGroupId,
                    groupName = groupName?.trim()?.takeIf(String::isNotBlank) ?: knownGroupName(expectedGroupId),
                    estimatedMinutes = estimatedMinutes ?: knownEstimatedMinutes(expectedGroupId),
                    questions = mapped,
                )
            }.getOrNull() ?: return CognitiveQuestionsResult.InvalidResponse
        return CognitiveQuestionsResult.Success(set)
    }

    private fun String?.approvedOptionalMedia(): String? {
        if (isNullOrBlank()) return ""
        return trim().approvedInternalMediaUrlOrNull()
    }

    private fun JsonObject.text(key: String): String = (this[key] as? JsonPrimitive)?.content.orEmpty().trim()

    private fun JsonObject.media(key: String): String? =
        text(key).takeIf(String::isNotBlank)?.approvedInternalMediaUrlOrNull()

    private fun String?.approvedEvaluationVoiceUrl(
        userId: String,
        exercise: EvaluationExercise,
    ): String? {
        val raw = this?.takeIf(String::isNotBlank) ?: return null
        val approved = raw.approvedInternalMediaUrlOrNull() ?: return null
        val path = runCatching { URI(approved).path }.getOrNull() ?: return null
        val prefix = "/lansys/local-media/user-generated/evaluation/$userId/${exercise.turn}/${exercise.partId}/"
        return raw.takeIf { path.startsWith(prefix) }
    }

    private data class SubmissionPolicy(
        val format: EvaluationUploadFormat,
        val status: Int,
    )

    private fun com.yuanyin.children.core.stage.StageTemplate.submissionPolicy(): SubmissionPolicy? =
        when (this) {
            com.yuanyin.children.core.stage.StageTemplate.SoundEvaluation,
            com.yuanyin.children.core.stage.StageTemplate.DurationEvaluation,
            com.yuanyin.children.core.stage.StageTemplate.PitchEvaluation,
            -> SubmissionPolicy(EvaluationUploadFormat.Pcm, 2)
            com.yuanyin.children.core.stage.StageTemplate.QualityEvaluationUp,
            com.yuanyin.children.core.stage.StageTemplate.QualityEvaluationDown,
            -> SubmissionPolicy(EvaluationUploadFormat.Plp, 0)
            com.yuanyin.children.core.stage.StageTemplate.ClearEvaluation,
            com.yuanyin.children.core.stage.StageTemplate.FluencyEvaluation,
            -> SubmissionPolicy(EvaluationUploadFormat.Pcm, 0)
            else -> null
        }

    private fun String.isImageReference(): Boolean {
        val path = runCatching { URI(this).path }.getOrNull() ?: return false
        return IMAGE_EXTENSIONS.any { path.endsWith(it, ignoreCase = true) }
    }

    private fun knownGroupName(groupId: Int): String =
        when (groupId) {
            4 -> "MoCA"
            5 -> "MMSE"
            6 -> "额叶功能量表"
            else -> "认知评估"
        }

    private fun knownEstimatedMinutes(groupId: Int): Int =
        when (groupId) {
            4 -> 10
            5 -> 15
            6 -> 5
            else -> 0
        }

    private companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 5_000L
        const val SUBMISSION_TIMEOUT_MILLIS = 65_000L
        const val COURSE_EVALUATION_TEMPLATE_ID = 4
        val IMAGE_EXTENSIONS = listOf(".png", ".jpg", ".jpeg", ".gif", ".webp")
        val TEXT_MEDIA_TYPE = "text/plain".toMediaType()
        val BINARY_MEDIA_TYPE = "application/octet-stream".toMediaType()
    }
}
