package com.yuanyin.children.history.data

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.history.model.EvaluationHistoryItem
import com.yuanyin.children.history.model.LearningHistoryItem
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

class HistoryRepositoryTest {
    @Test
    fun mapsCurrentLearningAndEvaluationFields() =
        runTest {
            val api = FakeHistoryApi()
            api.learningResponse =
                LearningHistoryResponse(
                    result = "success",
                    history = listOf(LearningHistoryDto(2001, "发音课程", 4, "2024-01-01", 3)),
                )
            api.evaluationResponse =
                Response.success(
                    EvaluationHistoryResponse(
                        result = "success",
                        msg = "ok",
                        results = listOf(EvaluationHistoryDto("eval-1", 92.5, "发音评估", "2024-01-02", 4)),
                    ),
                )
            val repository = DefaultHistoryRepository(api)

            assertEquals(
                LearningHistoryResult.Success(listOf(LearningHistoryItem(2001, "发音课程", 4, "2024-01-01", 3))),
                repository.getLearningHistory("1001"),
            )
            assertEquals(
                EvaluationHistoryResult.Success(
                    listOf(EvaluationHistoryItem("eval-1", 4, "发音评估", "2024-01-02", 92.5)),
                ),
                repository.getEvaluationHistory("1001"),
            )
            assertEquals("1001", api.userId)
            assertEquals(4, api.templateId)
        }

    @Test
    fun mapsBothRealBackendEmptyShapesToEmpty() =
        runTest {
            val api = FakeHistoryApi()
            val repository = DefaultHistoryRepository(api)
            api.learningResponse = LearningHistoryResponse("success", emptyList())
            api.evaluationResponse = errorResponse(400, "err_empty_eval_result")

            assertEquals(LearningHistoryResult.Empty, repository.getLearningHistory("1001"))
            assertEquals(EvaluationHistoryResult.Empty, repository.getEvaluationHistory("1001"))
        }

    @Test
    fun doesNotHideUnrelatedEvaluationErrors() =
        runTest {
            val api = FakeHistoryApi()
            val repository = DefaultHistoryRepository(api)
            api.evaluationResponse = errorResponse(400, "err_missing_user")
            assertEquals(
                EvaluationHistoryResult.Failure(AppError.Http(400)),
                repository.getEvaluationHistory("1001"),
            )

            api.evaluationResponse = errorResponse(500, "err_internal")
            assertEquals(
                EvaluationHistoryResult.Failure(AppError.Http(500)),
                repository.getEvaluationHistory("1001"),
            )
        }

    @Test
    fun rejectsInvalidRowsAndUserIds() =
        runTest {
            val api = FakeHistoryApi()
            val repository = DefaultHistoryRepository(api)
            api.learningResponse =
                LearningHistoryResponse("success", listOf(LearningHistoryDto(0, "课程", 4, "2024", 1)))
            assertEquals(LearningHistoryResult.InvalidResponse, repository.getLearningHistory("1001"))

            api.evaluationResponse =
                Response.success(
                    EvaluationHistoryResponse("success", "ok", listOf(EvaluationHistoryDto("", -1.0, "评估", "2024", 4))),
                )
            assertEquals(EvaluationHistoryResult.InvalidResponse, repository.getEvaluationHistory("1001"))
            assertEquals(LearningHistoryResult.InvalidResponse, repository.getLearningHistory("bad-id"))
            assertEquals(EvaluationHistoryResult.InvalidResponse, repository.getEvaluationHistory("bad-id"))
        }

    @Test
    fun exposesTimeoutWithoutRetrying() =
        runTest {
            val api = FakeHistoryApi(waitForever = true)
            val repository = DefaultHistoryRepository(api, timeoutMillis = 10)

            assertEquals(LearningHistoryResult.Failure(AppError.Timeout), repository.getLearningHistory("1001"))
            assertEquals(1, api.learningCalls)
        }
}

private class FakeHistoryApi(
    var waitForever: Boolean = false,
) : HistoryApi {
    var learningResponse = LearningHistoryResponse()
    var evaluationResponse: Response<EvaluationHistoryResponse> = Response.success(EvaluationHistoryResponse())
    var userId: String? = null
    var templateId: Int? = null
    var learningCalls = 0

    override suspend fun getLearningHistory(userId: String): LearningHistoryResponse {
        learningCalls += 1
        this.userId = userId
        if (waitForever) awaitCancellation()
        return learningResponse
    }

    override suspend fun getEvaluationHistory(
        userId: String,
        templateId: Int,
    ): Response<EvaluationHistoryResponse> {
        this.userId = userId
        this.templateId = templateId
        return evaluationResponse
    }
}

private fun errorResponse(
    statusCode: Int,
    message: String,
): Response<EvaluationHistoryResponse> =
    Response.error(
        statusCode,
        """{"result":"fail","msg":"$message"}""".toResponseBody("application/json".toMediaType()),
    )
