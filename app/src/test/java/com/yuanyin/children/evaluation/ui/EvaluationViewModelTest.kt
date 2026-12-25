package com.yuanyin.children.evaluation.ui

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioCaptureConfiguration
import com.yuanyin.children.core.audio.AudioCaptureEvent
import com.yuanyin.children.core.audio.AudioCaptureState
import com.yuanyin.children.core.audio.AudioCleanupResult
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioError
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFileInfoResult
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioPlaybackEvent
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.AudioRecording
import com.yuanyin.children.core.audio.AudioSource
import com.yuanyin.children.core.audio.LeveledAudioCapture
import com.yuanyin.children.core.audio.PcmAudioFormat
import com.yuanyin.children.core.audio.WavUploadPreparer
import com.yuanyin.children.core.audio.analysis.PlpExtractionError
import com.yuanyin.children.core.audio.analysis.PlpExtractionResult
import com.yuanyin.children.core.audio.analysis.PlpExtractor
import com.yuanyin.children.core.audio.analysis.PlpFeatureFile
import com.yuanyin.children.core.audio.analysis.SilenceDetection
import com.yuanyin.children.core.audio.analysis.VoiceAnalysisError
import com.yuanyin.children.core.audio.analysis.VoiceAnalysisResult
import com.yuanyin.children.core.audio.analysis.VoiceAnalyzer
import com.yuanyin.children.core.audio.analysis.VoiceDurationSeconds
import com.yuanyin.children.core.audio.analysis.VoicePitchHz
import com.yuanyin.children.core.audio.analysis.VoiceStrength
import com.yuanyin.children.core.audio.analysis.VoiceTone
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.core.storage.TemporaryFileCleanupResult
import com.yuanyin.children.evaluation.data.CognitiveQuestionsResult
import com.yuanyin.children.evaluation.data.EvaluationCatalogResult
import com.yuanyin.children.evaluation.data.EvaluationExerciseResult
import com.yuanyin.children.evaluation.data.EvaluationRepository
import com.yuanyin.children.evaluation.data.EvaluationStagesResult
import com.yuanyin.children.evaluation.data.EvaluationSubmissionResult
import com.yuanyin.children.evaluation.data.EvaluationUploadFile
import com.yuanyin.children.evaluation.data.EvaluationUploadFormat
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationExercise
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EvaluationViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeEvaluationRepository
    private lateinit var playback: FakeEvaluationPlayback
    private lateinit var capture: FakeEvaluationCapture
    private lateinit var fileStore: FakeEvaluationFileStore
    private lateinit var wavPreparer: FakeWavPreparer
    private lateinit var analyzer: FakeVoiceAnalyzer
    private lateinit var viewModel: EvaluationViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeEvaluationRepository()
        playback = FakeEvaluationPlayback()
        capture = FakeEvaluationCapture()
        fileStore = FakeEvaluationFileStore()
        wavPreparer = FakeWavPreparer()
        analyzer = FakeVoiceAnalyzer()
        viewModel =
            EvaluationViewModel(
                repository,
                playback,
                capture,
                fileStore,
                wavPreparer,
                analyzer,
                FakePlpExtractor(),
            )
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
    fun `opens executable speech assessment directly and closes to catalog`() =
        runTest(dispatcher) {
            repository.exerciseResult = EvaluationExerciseResult.Success(EXERCISE)

            viewModel.openTemplate("2002", TEMPLATE)
            advanceUntilIdle()

            assertEquals(TEMPLATE, viewModel.stageState.value.template)
            assertEquals(EXERCISE, viewModel.stageState.value.exercise)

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

    @Test
    fun `records analyzes and submits sound assessment`() =
        runTest(dispatcher) {
            repository.exerciseResult = EvaluationExerciseResult.Success(EXERCISE)
            viewModel.openTemplate("2002", TEMPLATE)
            advanceUntilIdle()

            viewModel.startEvaluationRecording()
            advanceUntilIdle()
            assertEquals(true, viewModel.stageState.value.isRecording)

            capture.completeRecording()
            advanceUntilIdle()

            assertEquals(true, viewModel.stageState.value.isCompleted)
            assertEquals(10f, viewModel.stageState.value.score)
            assertEquals(EvaluationUploadFormat.Pcm, repository.submittedUpload?.format)
            assertEquals(10f, repository.submittedScore)
        }

    @Test
    fun `sound feedback uses unrounded strength and starts with the score before submission finishes`() =
        runTest(dispatcher) {
            analyzer.strengthDb = 54.6
            val submission = CompletableDeferred<Unit>()
            repository.submissionGate = submission

            completeGuidedRecording(StageTemplate.SoundEvaluation)

            val state = viewModel.stageState.value
            assertEquals(true, state.isSubmitting)
            assertEquals(8f, state.score)
            assertEquals(state.score, repository.submittedScore)
            assertEquals(2_655L, state.feedbackAnimationDurationMillis)
            assertEquals(0.3f, state.feedbackAnimationSpeed)
            assertEquals(1, state.feedbackAnimationSequence)

            submission.complete(Unit)
            advanceUntilIdle()
            assertEquals(1, viewModel.stageState.value.feedbackAnimationSequence)
        }

    @Test
    fun `quiet sound feedback meets minimum visible duration and restarts only for a new recording`() =
        runTest(dispatcher) {
            analyzer.strengthDb = 41.0
            repository.submissionResult = EvaluationSubmissionResult.InvalidResponse
            completeGuidedRecording(StageTemplate.SoundEvaluation)
            assertEquals(1_500L, viewModel.stageState.value.feedbackAnimationDurationMillis)

            viewModel.retryEvaluationSubmission("2002")
            advanceUntilIdle()
            assertEquals(1, viewModel.stageState.value.feedbackAnimationSequence)

            viewModel.startEvaluationRecording()
            advanceUntilIdle()
            val recording = viewModel.stageState.value
            assertEquals(true, recording.isRecording)
            assertNull(recording.feedbackAnimationDurationMillis)
            assertEquals(1f, recording.feedbackAnimationSpeed)

            capture.completeRecording()
            advanceUntilIdle()
            assertEquals(1_500L, viewModel.stageState.value.feedbackAnimationDurationMillis)
            assertEquals(2, viewModel.stageState.value.feedbackAnimationSequence)
        }

    @Test
    fun `duration feedback rounds measured seconds to milliseconds at normal speed`() =
        runTest(dispatcher) {
            analyzer.durationSeconds = 2.2346
            completeGuidedRecording(StageTemplate.DurationEvaluation)

            val state = viewModel.stageState.value
            assertEquals(2.2346f, state.score)
            assertEquals(2_235L, state.feedbackAnimationDurationMillis)
            assertEquals(1f, state.feedbackAnimationSpeed)
        }

    @Test
    fun `short duration feedback is clamped without changing the measured score`() =
        runTest(dispatcher) {
            analyzer.durationSeconds = 0.25
            completeGuidedRecording(StageTemplate.DurationEvaluation)

            assertEquals(0.25f, viewModel.stageState.value.score)
            assertEquals(1_500L, viewModel.stageState.value.feedbackAnimationDurationMillis)
        }

    @Test
    fun `pitch feedback uses unrounded hertz at normal speed`() =
        runTest(dispatcher) {
            analyzer.pitchHz = 246.6
            completeGuidedRecording(StageTemplate.PitchEvaluation)

            val state = viewModel.stageState.value
            assertEquals(9f, state.score)
            assertEquals(2_563L, state.feedbackAnimationDurationMillis)
            assertEquals(1f, state.feedbackAnimationSpeed)
        }

    @Test
    fun `low pitch feedback meets minimum visible duration without changing the measured score`() =
        runTest(dispatcher) {
            analyzer.pitchHz = 140.0
            completeGuidedRecording(StageTemplate.PitchEvaluation)

            assertEquals(1f, viewModel.stageState.value.score)
            assertEquals(1_500L, viewModel.stageState.value.feedbackAnimationDurationMillis)
        }

    private suspend fun TestScope.completeGuidedRecording(template: StageTemplate) {
        val exercise = EXERCISE.copy(stage = EXERCISE.stage.copy(template = template))
        repository.exerciseResult = EvaluationExerciseResult.Success(exercise)
        viewModel.openTemplate("2002", TEMPLATE)
        advanceUntilIdle()
        viewModel.startEvaluationRecording()
        advanceUntilIdle()
        capture.completeRecording()
        advanceUntilIdle()
    }

    @Test
    fun `ending the authenticated session cancels an in-flight assessment upload`() =
        runTest(dispatcher) {
            repository.exerciseResult = EvaluationExerciseResult.Success(EXERCISE)
            repository.submissionGate = CompletableDeferred()
            viewModel.openTemplate("user-a", TEMPLATE)
            advanceUntilIdle()
            viewModel.startEvaluationRecording()
            advanceUntilIdle()

            capture.completeRecording()
            runCurrent()
            assertEquals(true, viewModel.stageState.value.isSubmitting)

            viewModel.cancelSessionWork().join()
            runCurrent()

            assertEquals(true, repository.submissionCancelled)
            assertEquals(false, viewModel.stageState.value.isCompleted)
        }
}

private class FakeEvaluationRepository : EvaluationRepository {
    var catalogResult: EvaluationCatalogResult = EvaluationCatalogResult.Empty
    var stagesResult: EvaluationStagesResult = EvaluationStagesResult.Empty
    var questionsResult: CognitiveQuestionsResult = CognitiveQuestionsResult.Empty
    var exerciseResult: EvaluationExerciseResult = EvaluationExerciseResult.Empty
    var catalogCalls = 0
    var submittedUpload: EvaluationUploadFile? = null
    var submittedScore: Float? = null
    var submissionGate: CompletableDeferred<Unit>? = null
    var submissionResult: EvaluationSubmissionResult = EvaluationSubmissionResult.Success
    var submissionCancelled = false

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

    override suspend fun getExercise(
        userId: String,
        templateId: Int,
    ): EvaluationExerciseResult = exerciseResult

    override suspend fun submitRecording(
        userId: String,
        exercise: EvaluationExercise,
        upload: EvaluationUploadFile,
        score: Float,
    ): EvaluationSubmissionResult {
        submittedUpload = upload
        submittedScore = score
        try {
            submissionGate?.await()
        } catch (cancellation: CancellationException) {
            submissionCancelled = true
            throw cancellation
        }
        return submissionResult
    }

    override suspend fun getCognitiveQuestions(
        userId: String,
        groupId: Int,
    ): CognitiveQuestionsResult = questionsResult
}

private class FakeEvaluationCapture : LeveledAudioCapture {
    override val state = MutableStateFlow<AudioCaptureState>(AudioCaptureState.Idle)
    override val events = MutableSharedFlow<AudioCaptureEvent>()
    override val inputLevelPercent = MutableStateFlow(0)
    override val inputLevelSamples = MutableSharedFlow<Int>()
    private var target: AudioFile? = null

    override suspend fun start(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ): AudioOperationResult {
        this.target = target
        state.value = AudioCaptureState.Recording(target, 1L)
        return AudioOperationResult.Accepted
    }

    override suspend fun stop() = AudioOperationResult.Accepted

    override suspend fun cancel() = AudioOperationResult.Accepted

    override suspend fun interrupt(error: AudioError) = AudioOperationResult.Accepted

    suspend fun completeRecording() {
        val recording = AudioRecording.fromBytes(requireNotNull(target), PcmAudioFormat.SpeechAnalysis, 32_000)
        state.value = AudioCaptureState.Idle
        events.emit(AudioCaptureEvent.Completed(recording))
    }
}

private class FakeEvaluationFileStore : AudioFileStore {
    private var nextId = 0

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult {
        nextId += 1
        val extension = if (container == AudioContainer.Wav) "wav" else "pcm"
        return AudioFileResult.Success(
            AudioFile("file$nextId", "/managed/file$nextId.$extension", purpose, container),
        )
    }

    override suspend fun inspect(file: AudioFile) = AudioFileInfoResult.Failure(AudioError.FileIo)

    override suspend fun delete(file: AudioFile) = AudioOperationResult.Accepted

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ) = AudioCleanupResult(0, 0, 0)
}

private class FakeWavPreparer : WavUploadPreparer {
    override suspend fun prepare(recording: AudioRecording) =
        AudioFileResult.Success(
            AudioFile(
                "wav",
                "/managed/analysis.wav",
                AudioFilePurpose.AlgorithmIntermediate,
                AudioContainer.Wav,
            ),
        )
}

private class FakeVoiceAnalyzer : VoiceAnalyzer {
    var strengthDb = 70.0
    var durationSeconds = 1.0
    var pitchHz = 280.0

    override suspend fun detectSilence(wav: AudioFile): VoiceAnalysisResult<SilenceDetection> = failedAnalysis()

    override suspend fun detectPitch(wav: AudioFile): VoiceAnalysisResult<VoicePitchHz> =
        VoiceAnalysisResult.Success(VoicePitchHz(pitchHz))

    override suspend fun detectDuration(wav: AudioFile): VoiceAnalysisResult<VoiceDurationSeconds> =
        VoiceAnalysisResult.Success(VoiceDurationSeconds(durationSeconds))

    override suspend fun detectStrength(wav: AudioFile): VoiceAnalysisResult<VoiceStrength> =
        VoiceAnalysisResult.Success(VoiceStrength(strengthDb))

    override suspend fun detectTone(wav: AudioFile): VoiceAnalysisResult<VoiceTone> = failedAnalysis()

    private fun <T> failedAnalysis(): VoiceAnalysisResult<T> =
        VoiceAnalysisResult.Failure(VoiceAnalysisError.NativeFailure)
}

private class FakePlpExtractor : PlpExtractor {
    override suspend fun extract(wav: AudioFile): PlpExtractionResult =
        PlpExtractionResult.Failure(PlpExtractionError.ProcessingFailure)

    override suspend fun delete(file: PlpFeatureFile) = true

    override suspend fun clearTemporary() = TemporaryFileCleanupResult(0, 0)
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
private val EXERCISE =
    EvaluationExercise(
        templateId = TEMPLATE.id,
        turn = "turn-1",
        stage =
            EvaluationStage(
                id = 9401,
                name = "声强评估",
                imageUrl = TEMPLATE.imageUrl,
                totalParts = 1,
                template = StageTemplate.SoundEvaluation,
                evaluationCount = 0,
                lastEvaluatedAt = "",
            ),
        partId = 9401,
        instruction = "点击录音并持续发音bā",
        posterUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/sound.png",
        animationUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/sound.mp4",
        sampleAudioUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/ba.mp3",
    )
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
