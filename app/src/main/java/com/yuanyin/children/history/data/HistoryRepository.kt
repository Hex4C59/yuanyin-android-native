package com.yuanyin.children.history.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.history.model.EvaluationHistoryItem
import com.yuanyin.children.history.model.LearningHistoryItem
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface HistoryRepository {
    suspend fun getLearningHistory(userId: String): LearningHistoryResult

    suspend fun getEvaluationHistory(userId: String): EvaluationHistoryResult
}

sealed interface LearningHistoryResult {
    data class Success(
        val items: List<LearningHistoryItem>,
    ) : LearningHistoryResult

    data object Empty : LearningHistoryResult

    data object InvalidResponse : LearningHistoryResult

    data class Failure(
        val error: AppError,
    ) : LearningHistoryResult
}

sealed interface EvaluationHistoryResult {
    data class Success(
        val items: List<EvaluationHistoryItem>,
    ) : EvaluationHistoryResult

    data object Empty : EvaluationHistoryResult

    data object InvalidResponse : EvaluationHistoryResult

    data class Failure(
        val error: AppError,
    ) : EvaluationHistoryResult
}

class DefaultHistoryRepository(
    private val historyApi: HistoryApi,
    private val timeoutMillis: Long = 10_000L,
) : HistoryRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun getLearningHistory(userId: String): LearningHistoryResult {
        if (userId.toIntOrNull() == null) return LearningHistoryResult.InvalidResponse
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { historyApi.getLearningHistory(userId) }
            } ?: return LearningHistoryResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> LearningHistoryResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toLearningResult()
        }
    }

    override suspend fun getEvaluationHistory(userId: String): EvaluationHistoryResult {
        if (userId.toIntOrNull() == null) return EvaluationHistoryResult.InvalidResponse
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { historyApi.getEvaluationHistory(userId) }
            } ?: return EvaluationHistoryResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> EvaluationHistoryResult.Failure(result.error)
            is NetworkResult.Success -> {
                val response = result.value
                when {
                    response.isSuccessful ->
                        response.body()?.toEvaluationResult() ?: EvaluationHistoryResult.InvalidResponse
                    response.code() == 400 && response.hasEmptyEvaluationCode() -> EvaluationHistoryResult.Empty
                    else -> EvaluationHistoryResult.Failure(AppError.Http(response.code()))
                }
            }
        }
    }

    private fun LearningHistoryResponse.toLearningResult(): LearningHistoryResult {
        if (result != "success" || history == null) return LearningHistoryResult.InvalidResponse
        if (history.isEmpty()) return LearningHistoryResult.Empty
        val items = history.map { it.toItem() ?: return LearningHistoryResult.InvalidResponse }
        return LearningHistoryResult.Success(items)
    }

    private fun LearningHistoryDto.toItem(): LearningHistoryItem? {
        val id = courseId ?: return null
        val name = courseName?.takeIf(String::isNotBlank) ?: return null
        val template = templateId ?: return null
        val time = datetime?.takeIf(String::isNotBlank) ?: return null
        val count = learnedTimes ?: return null
        if (id <= 0 || template <= 0 || count < 0) return null
        return LearningHistoryItem(id, name, template, time, count)
    }

    private fun EvaluationHistoryResponse.toEvaluationResult(): EvaluationHistoryResult {
        if (result != "success" || msg != "ok" || results == null) return EvaluationHistoryResult.InvalidResponse
        if (results.isEmpty()) return EvaluationHistoryResult.Empty
        val items = results.map { it.toItem() ?: return EvaluationHistoryResult.InvalidResponse }
        return EvaluationHistoryResult.Success(items)
    }

    private fun EvaluationHistoryDto.toItem(): EvaluationHistoryItem? {
        val recordId = id?.takeIf(String::isNotBlank) ?: return null
        val template = templateId ?: return null
        val name = templateName?.takeIf(String::isNotBlank) ?: return null
        val time = datetime?.takeIf(String::isNotBlank) ?: return null
        val value = score ?: return null
        if (template <= 0 || !value.isFinite() || value < 0.0) return null
        return EvaluationHistoryItem(recordId, template, name, time, value)
    }

    private fun retrofit2.Response<*>.hasEmptyEvaluationCode(): Boolean {
        val body = errorBody()?.string() ?: return false
        return try {
            json.decodeFromString<HistoryErrorResponse>(body).msg == EMPTY_EVALUATION_CODE
        } catch (_: SerializationException) {
            false
        }
    }

    private companion object {
        const val EMPTY_EVALUATION_CODE = "err_empty_eval_result"
    }
}
