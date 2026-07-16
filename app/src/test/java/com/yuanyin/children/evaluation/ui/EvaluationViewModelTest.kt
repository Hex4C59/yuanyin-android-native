package com.yuanyin.children.evaluation.ui

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioPlaybackEvent
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.AudioSource
import com.yuanyin.children.evaluation.data.CognitiveQuestionsResult
import com.yuanyin.children.evaluation.data.EvaluationCatalogResult
import com.yuanyin.children.evaluation.data.EvaluationRepository
import com.yuanyin.children.evaluation.data.EvaluationStagesResult
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationStageCatalog
import com.yuanyin.children.evaluation.model.EvaluationTemplate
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
class EvaluationViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeEvaluationRepository
    private lateinit var playback: FakeEvaluationPlayback
    private lateinit var viewModel: EvaluationViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeEvaluationRepository()
        playback = FakeEvaluationPlayback()
        viewModel = EvaluationViewModel(repository, playback)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads catalog once per user and mode and refreshes explicitly`() =
        runTest(dispatcher) {
            repository.catalogResult = EvaluationCatalogResult.Success(listOf(TEMPLATE), listOf(GROUP))

            viewModel.loadCatalog("2002", UserMode.Elder)
            viewModel.loadCatalog("2002", UserMode.Elder)
            advanceUntilIdle()
            viewModel.loadCatalog("2002", UserMode.Elder)
            advanceUntilIdle()

            assertEquals(1, repository.catalogCalls)
            assertEquals(
                EvaluationCatalogUiState(
                    hasLoaded = true,
                    templates = listOf(TEMPLATE),
                    cognitiveGroups = listOf(GROUP),
                ),
                viewModel.catalogState.value,
            )

            viewModel.loadCatalog("2002", UserMode.Elder, force = true)
            advanceUntilIdle()
            assertEquals(2, repository.catalogCalls)
        }

    @Test
    fun `opens and closes speech assessment stages`() =
        runTest(dispatcher) {
            repository.stagesResult =
                EvaluationStagesResult.Success(EvaluationStageCatalog(TEMPLATE.id, "turn-1", emptyList()))

            viewModel.openTemplate("2002", TEMPLATE)
            advanceUntilIdle()

            assertEquals(TEMPLATE, viewModel.stageState.value.template)
            assertEquals(
                "turn-1",
                viewModel.stageState.value.catalog
                    ?.turn,
            )

            viewModel.closeTemplate()
            assertEquals(EvaluationStageUiState(), viewModel.stageState.value)
        }

    @Test
    fun `browses cognitive questions plays selected audio and stops on close`() =
        runTest(dispatcher) {
            repository.questionsResult = CognitiveQuestionsResult.Success(QUESTION_SET)

            viewModel.openCognitiveGroup("2002", GROUP)
            advanceUntilIdle()
            assertEquals(QUESTION_SET.questions.first(), viewModel.cognitiveState.value.currentQuestion)

            viewModel.nextQuestion()
            assertEquals(1, viewModel.cognitiveState.value.currentIndex)
            viewModel.playQuestionAudio()
            advanceUntilIdle()
            assertEquals(
                AudioSource.Remote("https://emotionannotation.siat.ac.cn/lansys/local-media/q2.mp3"),
                playback.played,
            )

            viewModel.closeCognitiveGroup()
            advanceUntilIdle()
            assertEquals(CognitiveUiState(), viewModel.cognitiveState.value)
            assertEquals(3, playback.stopCalls)
        }
}

private class FakeEvaluationRepository : EvaluationRepository {
    var catalogResult: EvaluationCatalogResult = EvaluationCatalogResult.Empty
    var stagesResult: EvaluationStagesResult = EvaluationStagesResult.Empty
    var questionsResult: CognitiveQuestionsResult = CognitiveQuestionsResult.Empty
    var catalogCalls = 0

    override suspend fun getCatalog(
        userId: String,
        userMode: UserMode,
    ): EvaluationCatalogResult {
        catalogCalls += 1
        return catalogResult
    }

    override suspend fun getStages(
        userId: String,
        templateId: Int,
    ): EvaluationStagesResult = stagesResult

    override suspend fun getCognitiveQuestions(
        userId: String,
        groupId: Int,
    ): CognitiveQuestionsResult = questionsResult
}

private class FakeEvaluationPlayback : AudioPlayback {
    private val mutableState = MutableStateFlow<AudioPlaybackState>(AudioPlaybackState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioPlaybackEvent>()
    override val state: StateFlow<AudioPlaybackState> = mutableState
    override val events: Flow<AudioPlaybackEvent> = mutableEvents
    var played: AudioSource? = null
    var stopCalls = 0

    override suspend fun play(source: AudioSource): AudioOperationResult {
        played = source
        mutableState.value = AudioPlaybackState.Preparing(source)
        return AudioOperationResult.Accepted
    }

    override suspend fun pause() = AudioOperationResult.Accepted

    override suspend fun resume() = AudioOperationResult.Accepted

    override suspend fun seekTo(positionMillis: Long) = AudioOperationResult.Accepted

    override suspend fun stop(): AudioOperationResult {
        stopCalls += 1
        mutableState.value = AudioPlaybackState.Idle
        return AudioOperationResult.Accepted
    }

    override suspend fun clearCache() = AudioOperationResult.Accepted

    override fun release() = Unit
}

private val TEMPLATE =
    EvaluationTemplate(9401, "声强评估", "https://emotionannotation.siat.ac.cn/lansys/local-media/e.jpg", false)
private val GROUP = CognitiveGroup(4, "MoCA", 10, 2, "量表总分30分")
private val QUESTION_SET =
    CognitiveQuestionSet(
        groupId = 4,
        groupName = "MoCA",
        estimatedMinutes = 10,
        questions =
            listOf(
                CognitiveQuestion(1, 4, "题目一", "text", contentText = "内容一"),
                CognitiveQuestion(
                    2,
                    4,
                    "题目二",
                    "text",
                    contentText = "内容二",
                    questionAudioUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/q2.mp3",
                ),
            ),
    )
