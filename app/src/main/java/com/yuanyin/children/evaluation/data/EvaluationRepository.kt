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
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationStageCatalog
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import kotlinx.coroutines.withTimeoutOrNull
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
        const val COURSE_EVALUATION_TEMPLATE_ID = 4
        val IMAGE_EXTENSIONS = listOf(".png", ".jpg", ".jpeg", ".gif", ".webp")
    }
}
