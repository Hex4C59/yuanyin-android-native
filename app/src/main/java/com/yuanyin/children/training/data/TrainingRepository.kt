package com.yuanyin.children.training.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.core.stage.StageTemplateFamily
import com.yuanyin.children.core.stage.StageTemplateRegistry
import com.yuanyin.children.core.stage.StageTemplateResolution
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

interface TrainingRepository {
    suspend fun getOwnedCourses(
        userId: String,
        userMode: UserMode,
    ): TrainingCourseListResult

    suspend fun getStages(
        userId: String,
        course: TrainingCourse,
    ): TrainingStageListResult
}

sealed interface TrainingCourseListResult {
    data class Success(
        val courses: List<TrainingCourse>,
    ) : TrainingCourseListResult

    data object Empty : TrainingCourseListResult

    data object InvalidResponse : TrainingCourseListResult

    data class Failure(
        val error: AppError,
    ) : TrainingCourseListResult
}

sealed interface TrainingStageListResult {
    data class Success(
        val catalog: TrainingStageCatalog,
    ) : TrainingStageListResult

    data class UnsupportedTemplates(
        val backendNames: Set<String>,
    ) : TrainingStageListResult

    data object InvalidResponse : TrainingStageListResult

    data class Failure(
        val error: AppError,
    ) : TrainingStageListResult
}

class DefaultTrainingRepository(
    private val api: TrainingApi,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
) : TrainingRepository {
    override suspend fun getOwnedCourses(
        userId: String,
        userMode: UserMode,
    ): TrainingCourseListResult {
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { api.getOwnedCourses(userId, userMode.apiValue) }
            } ?: return TrainingCourseListResult.Failure(AppError.Timeout)
        return when (result) {
            is NetworkResult.Success -> result.value.toResult()
            is NetworkResult.Failure -> TrainingCourseListResult.Failure(result.error)
        }
    }

    override suspend fun getStages(
        userId: String,
        course: TrainingCourse,
    ): TrainingStageListResult {
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { api.getStages(userId, course.id, course.templateId) }
            } ?: return TrainingStageListResult.Failure(AppError.Timeout)
        return when (result) {
            is NetworkResult.Success -> result.value.toResult()
            is NetworkResult.Failure -> TrainingStageListResult.Failure(result.error)
        }
    }

    private fun OwnedCourseListResponse.toResult(): TrainingCourseListResult {
        if (result != "success" || courses == null) return TrainingCourseListResult.InvalidResponse
        if (courses.isEmpty()) return TrainingCourseListResult.Empty
        val mapped = courses.map { it.toModel() ?: return TrainingCourseListResult.InvalidResponse }
        if (mapped.distinctBy(TrainingCourse::id).size != mapped.size) {
            return TrainingCourseListResult.InvalidResponse
        }
        return TrainingCourseListResult.Success(mapped)
    }

    private fun OwnedCourseDto.toModel(): TrainingCourse? {
        val courseId = id ?: return null
        val courseTemplateId = templateId ?: return null
        val courseTitle = title?.takeIf(String::isNotBlank) ?: return null
        val learned = learnedStageCount ?: return null
        val total = totalStageCount ?: return null
        if (courseId <= 0 || courseTemplateId <= 0 || learned < 0 || total < 0) return null
        val approvedImage = imageUrl.orEmpty().approvedInternalMediaUrlOrNull() ?: return null
        return TrainingCourse(
            id = courseId,
            templateId = courseTemplateId,
            title = courseTitle,
            imageUrl = approvedImage,
            learnedStageCount = minOf(learned, total),
            totalStageCount = total,
        )
    }

    private fun TrainingStageListResponse.toResult(): TrainingStageListResult {
        if (result != "success" || courses == null || turn == null || !turn.isUuid()) {
            return TrainingStageListResult.InvalidResponse
        }
        val unsupported =
            courses
                .mapNotNull { dto ->
                    when (val resolution = StageTemplateRegistry.resolve(dto.backendTemplateName)) {
                        is StageTemplateResolution.Unsupported -> resolution.backendName
                        is StageTemplateResolution.Supported ->
                            dto.backendTemplateName.takeIf {
                                resolution.template.family != StageTemplateFamily.Training
                            }
                    }
                }.toSet()
        if (unsupported.isNotEmpty()) return TrainingStageListResult.UnsupportedTemplates(unsupported)

        val mapped =
            courses.mapIndexed { index, dto ->
                dto.toModel(firstStage = index == 0) ?: return TrainingStageListResult.InvalidResponse
            }
        if (mapped.distinctBy(TrainingStage::id).size != mapped.size) {
            return TrainingStageListResult.InvalidResponse
        }
        return TrainingStageListResult.Success(TrainingStageCatalog(turn, mapped))
    }

    private fun TrainingStageDto.toModel(firstStage: Boolean): TrainingStage? {
        val stageId = id ?: return null
        val stageTitle = title?.takeIf(String::isNotBlank) ?: return null
        val times = learnedTimes ?: return null
        val stageStatus = status ?: return null
        val parts = totalParts ?: return null
        if (stageId <= 0 || times < 0 || stageStatus !in 0..1 || parts < 0) return null
        val resolution =
            StageTemplateRegistry.resolve(backendTemplateName) as? StageTemplateResolution.Supported ?: return null
        if (resolution.template.family != StageTemplateFamily.Training) return null
        return TrainingStage(
            id = stageId,
            title = stageTitle,
            learnedTimes = times,
            isUnlocked = firstStage || stageStatus == 1,
            totalParts = parts,
            template = resolution.template,
            lastCompletedAt = lastCompletedAt.orEmpty(),
        )
    }

    private fun String.isUuid(): Boolean = runCatching { UUID.fromString(this) }.isSuccess

    private companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 5_000L
    }
}
