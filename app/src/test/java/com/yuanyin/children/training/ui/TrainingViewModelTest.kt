package com.yuanyin.children.training.ui

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.data.TrainingCourseListResult
import com.yuanyin.children.training.data.TrainingQuestionResult
import com.yuanyin.children.training.data.TrainingRepository
import com.yuanyin.children.training.data.TrainingStageListResult
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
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
class TrainingViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeTrainingRepository
    private lateinit var viewModel: TrainingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeTrainingRepository()
        viewModel = TrainingViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads catalog once and supports explicit refresh`() =
        runTest(dispatcher) {
            repository.courseResult = TrainingCourseListResult.Success(listOf(COURSE))

            viewModel.loadCourses("1001", UserMode.Child)
            viewModel.loadCourses("1001", UserMode.Child)
            advanceUntilIdle()
            viewModel.loadCourses("1001", UserMode.Child)
            advanceUntilIdle()

            assertEquals(
                TrainingCourseUiState(hasLoaded = true, courses = listOf(COURSE)),
                viewModel.courseState.value,
            )
            assertEquals(1, repository.courseCalls)

            viewModel.loadCourses("1001", UserMode.Child, force = true)
            advanceUntilIdle()
            assertEquals(2, repository.courseCalls)
        }

    @Test
    fun `loads stages maps unsupported template and clears selection`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()

            assertEquals(TrainingStageUiState(course = COURSE, catalog = CATALOG), viewModel.stageState.value)
            assertEquals(1, repository.stageCalls)

            repository.stageResult = TrainingStageListResult.UnsupportedTemplates(setOf("Unknown_training"))
            viewModel.loadStages("1001", COURSE, force = true)
            advanceUntilIdle()
            assertEquals(TrainingMessage.UnsupportedTemplate, viewModel.stageState.value.message)

            viewModel.clearSelectedCourse()
            assertEquals(TrainingStageUiState(), viewModel.stageState.value)
        }

    @Test
    fun `maps empty offline and invalid states without stale data`() =
        runTest(dispatcher) {
            repository.courseResult = TrainingCourseListResult.Empty
            viewModel.loadCourses("1001", UserMode.Elder)
            advanceUntilIdle()
            assertEquals(TrainingCourseUiState(hasLoaded = true), viewModel.courseState.value)

            repository.courseResult = TrainingCourseListResult.Failure(AppError.Offline)
            viewModel.loadCourses("1001", UserMode.Elder, force = true)
            advanceUntilIdle()
            assertEquals(TrainingMessage.Offline, viewModel.courseState.value.message)

            repository.stageResult = TrainingStageListResult.InvalidResponse
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            assertEquals(TrainingMessage.InvalidResponse, viewModel.stageState.value.message)
        }

    @Test
    fun `loads bounded question pages retries failures and restores last successful page`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            val stage = CATALOG.stages.single()
            repository.questionResult = successQuestion(page = 1)

            viewModel.openStage("1001", stage)
            advanceUntilIdle()
            assertEquals(
                1,
                viewModel.questionState.value.question
                    ?.page,
            )

            repository.questionResult = TrainingQuestionResult.Failure(AppError.Offline)
            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            assertEquals(2, viewModel.questionState.value.requestedPage)
            assertEquals(TrainingMessage.Offline, viewModel.questionState.value.message)

            repository.questionResult = successQuestion(page = 2)
            viewModel.retryQuestion("1001")
            advanceUntilIdle()
            assertEquals(
                2,
                viewModel.questionState.value.question
                    ?.page,
            )

            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            assertEquals(3, repository.questionCalls)

            viewModel.clearQuestion()
            viewModel.openStage("1001", stage)
            advanceUntilIdle()
            assertEquals(2, viewModel.questionState.value.requestedPage)
            assertEquals(4, repository.questionCalls)
        }

    private fun successQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 90 + page,
                page = page,
                totalPages = 2,
                template = StageTemplate.BreathTraining,
                content =
                    TrainingQuestionContent.Guided(
                        title = "呼吸训练",
                        instruction = "",
                        imageUrl = "",
                        posterUrl = "http://10.10.16.135/poster.png",
                        animationUrl = "http://10.10.16.135/action.webm",
                        exampleAudioUrl = "",
                        successAudioUrl = "",
                        failedAudioUrl = "",
                    ),
            ),
        )

    private companion object {
        val COURSE =
            TrainingCourse(
                id = 101,
                templateId = 8,
                title = "元音基础训练",
                imageUrl = "http://10.10.16.135/course.png",
                learnedStageCount = 1,
                totalStageCount = 2,
            )
        val CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages =
                    listOf(
                        TrainingStage(
                            id = 17,
                            title = "听觉分辨",
                            learnedTimes = 1,
                            isUnlocked = true,
                            totalParts = 2,
                            template = StageTemplate.AuditoryDiscrimination,
                            lastCompletedAt = "",
                        ),
                    ),
            )
    }
}

private class FakeTrainingRepository : TrainingRepository {
    var courseResult: TrainingCourseListResult = TrainingCourseListResult.Empty
    var stageResult: TrainingStageListResult = TrainingStageListResult.InvalidResponse
    var questionResult: TrainingQuestionResult = TrainingQuestionResult.InvalidResponse
    var courseCalls = 0
    var stageCalls = 0
    var questionCalls = 0

    override suspend fun getOwnedCourses(
        userId: String,
        userMode: UserMode,
    ): TrainingCourseListResult {
        courseCalls += 1
        return courseResult
    }

    override suspend fun getStages(
        userId: String,
        course: TrainingCourse,
    ): TrainingStageListResult {
        stageCalls += 1
        return stageResult
    }

    override suspend fun getQuestion(
        userId: String,
        course: TrainingCourse,
        stage: TrainingStage,
        page: Int,
    ): TrainingQuestionResult {
        questionCalls += 1
        return questionResult
    }
}
