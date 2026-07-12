package com.yuanyin.children.training.ui

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioPlaybackEvent
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.AudioSource
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.data.TrainingCompletionResult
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private lateinit var playback: FakeTrainingAudioPlayback
    private lateinit var viewModel: TrainingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeTrainingRepository()
        playback = FakeTrainingAudioPlayback()
        viewModel = TrainingViewModel(repository, playback)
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

    @Test
    fun `auditory discrimination plays choices and a deterministic two item sequence`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = auditoryQuestion(page = 1)
            viewModel.openStage("1001", CATALOG.stages.single())
            advanceUntilIdle()

            viewModel.playAuditoryChoice("http://10.10.16.135/one.mp3")
            advanceUntilIdle()
            assertEquals(
                AudioSource.Remote("http://10.10.16.135/one.mp3"),
                playback.played.last(),
            )
            assertEquals("http://10.10.16.135/one.mp3", viewModel.playbackState.value.activeUrl)

            viewModel.playAuditoryChoice("http://10.10.16.135/not-in-question.mp3")
            advanceUntilIdle()
            assertEquals(1, playback.played.size)

            viewModel.toggleAuditorySequence()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote("http://10.10.16.135/one.mp3"), playback.played.last())
            assertEquals(true, viewModel.playbackState.value.isSequence)

            playback.complete()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote("http://10.10.16.135/two.mp3"), playback.played.last())
            playback.complete()
            advanceUntilIdle()
            assertEquals(TrainingPlaybackUiState(), viewModel.playbackState.value)
        }

    @Test
    fun `auditory completion stays retryable and refreshes stages exactly once after success`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = auditoryQuestion(page = 1)
            viewModel.openStage("1001", CATALOG.stages.single())
            advanceUntilIdle()
            repository.questionResult = auditoryQuestion(page = 2)
            viewModel.nextQuestion("1001")
            advanceUntilIdle()

            repository.completionResult = TrainingCompletionResult.Failure(AppError.Offline)
            viewModel.completeAuditoryDiscrimination("1001")
            advanceUntilIdle()
            assertEquals(TrainingMessage.Offline, viewModel.questionState.value.message)
            assertEquals(1, repository.completionCalls)

            repository.completionResult = TrainingCompletionResult.Success
            viewModel.completeAuditoryDiscrimination("1001")
            advanceUntilIdle()
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(2, repository.completionCalls)
            assertEquals(2, repository.stageCalls)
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

    private fun auditoryQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 190 + page,
                page = page,
                totalPages = 2,
                template = StageTemplate.AuditoryDiscrimination,
                content =
                    TrainingQuestionContent.Choice(
                        promptAudioUrl = "",
                        options =
                            listOf(
                                com.yuanyin.children.training.model.TrainingChoiceOption(
                                    0,
                                    "一",
                                    "http://10.10.16.135/one.png",
                                    "http://10.10.16.135/one.mp3",
                                    null,
                                ),
                                com.yuanyin.children.training.model.TrainingChoiceOption(
                                    1,
                                    "二",
                                    "http://10.10.16.135/two.png",
                                    "http://10.10.16.135/two.mp3",
                                    null,
                                ),
                            ),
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
    var completionResult: TrainingCompletionResult = TrainingCompletionResult.InvalidResponse
    var courseCalls = 0
    var stageCalls = 0
    var questionCalls = 0
    var completionCalls = 0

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

    override suspend fun completeAuditoryDiscrimination(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        completionCalls += 1
        return completionResult
    }
}

private class FakeTrainingAudioPlayback : AudioPlayback {
    private val mutableState = MutableStateFlow<AudioPlaybackState>(AudioPlaybackState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioPlaybackEvent>(extraBufferCapacity = 4)
    val played = mutableListOf<AudioSource>()
    var stopCalls = 0

    override val state: StateFlow<AudioPlaybackState> = mutableState
    override val events: Flow<AudioPlaybackEvent> = mutableEvents

    override suspend fun play(source: AudioSource): AudioOperationResult {
        played += source
        mutableState.value = AudioPlaybackState.Playing(source, 0, null)
        return AudioOperationResult.Accepted
    }

    override suspend fun pause(): AudioOperationResult = AudioOperationResult.Accepted

    override suspend fun resume(): AudioOperationResult = AudioOperationResult.Accepted

    override suspend fun seekTo(positionMillis: Long): AudioOperationResult = AudioOperationResult.Accepted

    override suspend fun stop(): AudioOperationResult {
        stopCalls += 1
        mutableState.value = AudioPlaybackState.Idle
        return AudioOperationResult.Accepted
    }

    override suspend fun clearCache(): AudioOperationResult = AudioOperationResult.Accepted

    override fun release() = Unit

    suspend fun complete() {
        val source = (mutableState.value as? AudioPlaybackState.Playing)?.source ?: return
        mutableState.value = AudioPlaybackState.Idle
        mutableEvents.emit(AudioPlaybackEvent.Completed(source))
    }
}
