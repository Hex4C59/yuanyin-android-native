package com.yuanyin.children.history.ui

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.history.data.EvaluationHistoryResult
import com.yuanyin.children.history.data.HistoryRepository
import com.yuanyin.children.history.data.LearningHistoryResult
import com.yuanyin.children.history.model.EvaluationHistoryItem
import com.yuanyin.children.history.model.LearningHistoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeHistoryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeHistoryRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsAndDeduplicatesBothHistories() =
        runTest(dispatcher) {
            val learning = listOf(LearningHistoryItem(1, "课程", 4, "2024", 2))
            val evaluation = listOf(EvaluationHistoryItem("e1", 4, "评估", "2024", 88.0))
            repository.learningResult = LearningHistoryResult.Success(learning)
            repository.evaluationResult = EvaluationHistoryResult.Success(evaluation)
            val viewModel = HistoryViewModel(repository)

            viewModel.loadLearning("1001")
            viewModel.loadLearning("1001")
            viewModel.loadEvaluation("1001")
            viewModel.loadEvaluation("1001")
            advanceUntilIdle()

            assertEquals(LearningHistoryUiState("1001", true, items = learning), viewModel.learningState.value)
            assertEquals(EvaluationHistoryUiState("1001", true, items = evaluation), viewModel.evaluationState.value)
            assertEquals(1, repository.learningCalls)
            assertEquals(1, repository.evaluationCalls)
        }

    @Test
    fun mapsEmptyAndFailureStates() =
        runTest(dispatcher) {
            repository.learningResult = LearningHistoryResult.Empty
            repository.evaluationResult = EvaluationHistoryResult.Failure(AppError.Offline)
            val viewModel = HistoryViewModel(repository)

            viewModel.loadLearning("1001")
            viewModel.loadEvaluation("1001")
            advanceUntilIdle()

            assertEquals(LearningHistoryUiState("1001", hasLoaded = true), viewModel.learningState.value)
            assertEquals(HistoryMessage.Offline, viewModel.evaluationState.value.message)
        }
}

private class FakeHistoryRepository : HistoryRepository {
    var learningResult: LearningHistoryResult = LearningHistoryResult.Empty
    var evaluationResult: EvaluationHistoryResult = EvaluationHistoryResult.Empty
    var learningCalls = 0
    var evaluationCalls = 0

    override suspend fun getLearningHistory(userId: String): LearningHistoryResult {
        learningCalls += 1
        return learningResult
    }

    override suspend fun getEvaluationHistory(userId: String): EvaluationHistoryResult {
        evaluationCalls += 1
        return evaluationResult
    }
}
