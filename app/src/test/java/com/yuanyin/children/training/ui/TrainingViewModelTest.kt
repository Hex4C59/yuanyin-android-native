package com.yuanyin.children.training.ui

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioCaptureConfiguration
import com.yuanyin.children.core.audio.AudioCaptureEvent
import com.yuanyin.children.core.audio.AudioCaptureState
import com.yuanyin.children.core.audio.AudioCleanupResult
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioError
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFileInfo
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
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.core.storage.TemporaryFileCleanupResult
import com.yuanyin.children.training.data.TrainingCompletionResult
import com.yuanyin.children.training.data.TrainingCourseListResult
import com.yuanyin.children.training.data.TrainingQuestionResult
import com.yuanyin.children.training.data.TrainingRepository
import com.yuanyin.children.training.data.TrainingStageListResult
import com.yuanyin.children.training.model.SpokenExercise
import com.yuanyin.children.training.model.TrainingChoiceFeedback
import com.yuanyin.children.training.model.TrainingChoiceOption
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingFeedbackMedia
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrainingViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeTrainingRepository
    private lateinit var playback: FakeTrainingAudioPlayback
    private lateinit var capture: FakeTrainingAudioCapture
    private lateinit var fileStore: FakeTrainingAudioFileStore
    private lateinit var wavPreparer: FakeTrainingWavPreparer
    private lateinit var voiceAnalyzer: FakeTrainingVoiceAnalyzer
    private lateinit var plpExtractor: FakeTrainingPlpExtractor
    private lateinit var viewModel: TrainingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeTrainingRepository()
        playback = FakeTrainingAudioPlayback()
        capture = FakeTrainingAudioCapture()
        fileStore = FakeTrainingAudioFileStore()
        wavPreparer = FakeTrainingWavPreparer(fileStore.wavFile)
        voiceAnalyzer = FakeTrainingVoiceAnalyzer()
        plpExtractor = FakeTrainingPlpExtractor()
        viewModel =
            TrainingViewModel(repository, playback, capture, fileStore, wavPreparer, voiceAnalyzer, plpExtractor)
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
    fun `courses sharing a stage have independent resume and completion pages`() =
        runTest(dispatcher) {
            val other = COURSE.copy(id = 102)
            val stage = CATALOG.stages.single()
            repository.stageResult = TrainingStageListResult.Success(CATALOG)

            fun enter(
                course: TrainingCourse,
                expectedPage: Int,
            ) {
                viewModel.clearSelectedCourse()
                viewModel.loadStages("1001", course)
                advanceUntilIdle()
                repository.questionResult = auditoryQuestion(expectedPage)
                viewModel.openStage("1001", stage)
                advanceUntilIdle()
                assertEquals(expectedPage, repository.requestedPage)
            }

            fun next() {
                repository.questionResult = auditoryQuestion(2)
                viewModel.nextQuestion("1001")
                advanceUntilIdle()
                assertEquals(2, repository.requestedPage)
            }

            enter(COURSE, 1)
            next()
            enter(other, 1)
            next()
            enter(COURSE, 2)
            repository.completionResult = TrainingCompletionResult.Success
            viewModel.completeAuditoryChoice("1001")
            advanceUntilIdle()
            enter(other, 2)
            enter(COURSE, 1)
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

            assertEquals(listOf(AudioSource.Remote("https://emotionannotation.siat.ac.cn/one.mp3")), playback.preloaded)
            assertTrue(playback.played.isEmpty())
            assertEquals(TrainingPlaybackUiState(), viewModel.playbackState.value)
            viewModel.playAuditoryChoice("https://emotionannotation.siat.ac.cn/one.mp3")
            advanceUntilIdle()
            assertEquals(
                AudioSource.Remote("https://emotionannotation.siat.ac.cn/one.mp3"),
                playback.played.last(),
            )
            assertEquals("https://emotionannotation.siat.ac.cn/one.mp3", viewModel.playbackState.value.activeUrl)

            viewModel.playAuditoryChoice("https://emotionannotation.siat.ac.cn/not-in-question.mp3")
            advanceUntilIdle()
            assertEquals(1, playback.played.size)

            viewModel.toggleAuditorySequence()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote("https://emotionannotation.siat.ac.cn/one.mp3"), playback.played.last())
            assertEquals(true, viewModel.playbackState.value.isSequence)

            playback.complete()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote("https://emotionannotation.siat.ac.cn/two.mp3"), playback.played.last())
            playback.complete()
            advanceUntilIdle()
            assertEquals(TrainingPlaybackUiState(), viewModel.playbackState.value)
        }

    @Test
    fun `a second tap cancels a pending sequence and paging discards its remaining choices`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = auditoryQuestion(1)
            viewModel.openStage("1001", CATALOG.stages.single())
            advanceUntilIdle()
            playback.waitToPlay = true
            viewModel.toggleAuditorySequence()
            runCurrent()
            assertTrue(viewModel.playbackState.value.isPreparing)
            assertTrue(viewModel.playbackState.value.isSequence)
            viewModel.toggleAuditorySequence()
            runCurrent()
            assertTrue(playback.pendingCancelled)
            assertEquals(TrainingPlaybackUiState(), viewModel.playbackState.value)

            playback.waitToPlay = false
            viewModel.toggleAuditorySequence()
            advanceUntilIdle()
            repository.questionResult = auditoryQuestion(2)
            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            assertEquals(2, playback.preloaded.size)
            assertEquals(1, playback.played.size)
            assertEquals(TrainingPlaybackUiState(), viewModel.playbackState.value)
            viewModel.clearQuestion()
            advanceUntilIdle()
            assertEquals(AudioPlaybackState.Idle, playback.state.value)
        }

    @Test
    fun `auditory identification plays option audio before matching feedback audio`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(IDENTIFICATION_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = identificationQuestion(page = 1)
            viewModel.openStage("1001", IDENTIFICATION_STAGE)
            advanceUntilIdle()

            viewModel.chooseAuditoryIdentification(1)
            advanceUntilIdle()
            assertEquals(0, playback.played.size)

            viewModel.toggleAuditoryIdentificationPrompt()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(PROMPT_AUDIO), playback.played.single())
            assertEquals(true, viewModel.questionState.value.identification.isPromptPlaying)
            assertEquals(false, viewModel.questionState.value.identification.isSelectionEnabled)

            playback.fail()
            advanceUntilIdle()
            assertEquals(TrainingIdentificationUiState(), viewModel.questionState.value.identification)
            assertEquals(true, viewModel.playbackState.value.hasError)

            viewModel.toggleAuditoryIdentificationPrompt()
            advanceUntilIdle()
            playback.complete()
            advanceUntilIdle()
            assertEquals(
                TrainingIdentificationUiState(isSelectionEnabled = true),
                viewModel.questionState.value.identification,
            )

            viewModel.chooseAuditoryIdentification(0)
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(WRONG_OPTION_AUDIO), playback.played.last())
            assertEquals(0, viewModel.questionState.value.identification.selectedOptionId)
            assertEquals(null, viewModel.questionState.value.identification.successFeedbackVideoUrl)
            playback.complete()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(FAILED_AUDIO), playback.played.last())
            assertEquals(false, viewModel.questionState.value.identification.isSelectionEnabled)
            playback.complete()
            advanceUntilIdle()
            assertEquals(true, viewModel.questionState.value.identification.isSelectionEnabled)

            viewModel.chooseAuditoryIdentification(1)
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(CORRECT_OPTION_AUDIO), playback.played.last())
            assertEquals(
                SUCCESS_VIDEO,
                viewModel.questionState.value.identification.successFeedbackVideoUrl,
            )
            assertEquals(
                SUCCESS_POSTER,
                viewModel.questionState.value.identification.successFeedbackPosterUrl,
            )
            playback.complete()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(SUCCESS_AUDIO), playback.played.last())
            assertEquals(false, viewModel.questionState.value.identification.isSelectionEnabled)
            playback.complete()
            advanceUntilIdle()
            assertEquals(true, viewModel.questionState.value.identification.isSelectionEnabled)
            assertEquals(
                listOf(
                    AudioSource.Remote(PROMPT_AUDIO),
                    AudioSource.Remote(PROMPT_AUDIO),
                    AudioSource.Remote(WRONG_OPTION_AUDIO),
                    AudioSource.Remote(FAILED_AUDIO),
                    AudioSource.Remote(CORRECT_OPTION_AUDIO),
                    AudioSource.Remote(SUCCESS_AUDIO),
                ),
                playback.played,
            )
        }

    @Test
    fun `auditory identification completion clears question and refreshes stages`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(IDENTIFICATION_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = identificationQuestion(page = 1)
            viewModel.openStage("1001", IDENTIFICATION_STAGE)
            advanceUntilIdle()
            for (page in 2..4) {
                repository.questionResult = identificationQuestion(page)
                viewModel.nextQuestion("1001")
                advanceUntilIdle()
            }

            repository.completionResult = TrainingCompletionResult.Success
            viewModel.completeAuditoryChoice("1001")
            advanceUntilIdle()

            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(1, repository.completionCalls)
            assertEquals(2, repository.stageCalls)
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
            viewModel.completeAuditoryChoice("1001")
            advanceUntilIdle()
            assertEquals(TrainingMessage.Offline, viewModel.questionState.value.message)
            assertEquals(1, repository.completionCalls)

            repository.completionResult = TrainingCompletionResult.Success
            viewModel.completeAuditoryChoice("1001")
            advanceUntilIdle()
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(2, repository.completionCalls)
            assertEquals(2, repository.stageCalls)
        }

    @Test
    fun `breath prompt gates recording and ignores startup levels before sustained blowing`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(BREATH_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = successQuestion(page = 1)
            viewModel.openStage("1001", BREATH_STAGE)
            advanceUntilIdle()

            assertEquals(AudioSource.Remote(BREATH_PROMPT), playback.played.single())
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(0, capture.startCalls)
            assertEquals(TrainingPracticeMessage.CompletePromptFirst, viewModel.questionState.value.practice.message)

            playback.complete()
            advanceUntilIdle()
            assertEquals(true, viewModel.questionState.value.practice.isPromptCompleted)
            viewModel.startPracticeRecording()
            runCurrent()
            assertEquals(1, capture.startCalls)
            assertEquals(true, viewModel.questionState.value.practice.isRecording)

            capture.emitLevel(55)
            runCurrent()
            capture.emitLevel(55)
            runCurrent()
            capture.emitLevel(55)
            runCurrent()

            assertEquals(0, capture.stopCalls)
            assertEquals(true, viewModel.questionState.value.practice.isRecording)
            assertEquals(false, viewModel.questionState.value.practice.breathTriggered)

            advanceTimeBy(1_500)
            runCurrent()
            repeat(3) {
                capture.emitLevel(55)
                runCurrent()
            }

            assertEquals(1, capture.stopCalls)
            assertEquals(false, viewModel.questionState.value.practice.isRecording)
            assertEquals(true, viewModel.questionState.value.practice.breathTriggered)
            assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(listOf("training-recording"), fileStore.deletedIds)
            assertEquals(listOf(AudioSource.Remote(BREATH_PROMPT)), playback.played)
        }

    @Test
    fun `leaving a breath question cancels capture and deletes its private file`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(BREATH_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = successQuestion(page = 1)
            viewModel.openStage("1001", BREATH_STAGE)
            advanceUntilIdle()
            playback.complete()
            advanceUntilIdle()
            viewModel.startPracticeRecording()
            advanceUntilIdle()

            viewModel.clearQuestion()
            advanceUntilIdle()

            assertEquals(1, capture.cancelCalls)
            assertEquals(listOf("training-recording"), fileStore.deletedIds)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
        }

    @Test
    fun `breath stop failure reports error and still deletes its private file`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(BREATH_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = successQuestion(page = 1)
            viewModel.openStage("1001", BREATH_STAGE)
            advanceUntilIdle()
            playback.complete()
            advanceUntilIdle()
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            capture.stopResult = AudioOperationResult.Failure(AudioError.FileIo)

            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(false, viewModel.questionState.value.practice.isRecording)
            assertEquals(TrainingPracticeMessage.FileError, viewModel.questionState.value.practice.message)
            assertEquals(listOf("training-recording"), fileStore.deletedIds)
        }

    @Test
    fun `breath final completion is single flight and refreshes stages`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(BREATH_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = successQuestion(page = 1)
            viewModel.openStage("1001", BREATH_STAGE)
            advanceUntilIdle()
            repository.questionResult = successQuestion(page = 2)
            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.breathCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
        }

    @Test
    fun `strength requires voice and a fresh strength reading before replay and completion`() =
        runTest(dispatcher) {
            val course = COURSE.copy(id = 9000, templateId = 9000)
            val stage = DURATION_STAGE.copy(id = 9004, totalParts = 1)
            val content = TrainingQuestionContent.Spoken(SpokenExercise.Strength, "/a/", "以舒适音量发音")
            repository.stageResult = TrainingStageListResult.Success(DURATION_CATALOG.copy(stages = listOf(stage)))
            viewModel.loadStages("1001", course)
            advanceUntilIdle()
            repository.questionResult =
                TrainingQuestionResult.Success(TrainingQuestion(9004, 1, 1, stage.template, content))
            viewModel.openStage("1001", stage)
            advanceUntilIdle()
            assertTrue(viewModel.questionState.value.practice.isPromptCompleted)
            assertTrue(playback.played.isEmpty())

            fun record() {
                viewModel.startPracticeRecording()
                advanceUntilIdle()
                assertEquals(null, viewModel.questionState.value.practice.strength)
                assertEquals(5_000L, capture.lastConfiguration?.maxDurationMillis)
                viewModel.stopPracticeRecording()
                advanceUntilIdle()
            }

            val voiced = voiceAnalyzer.silenceResult
            voiceAnalyzer.silenceResult = VoiceAnalysisResult.Success(SilenceDetection(0, false, 0f, 0f))
            record()
            assertEquals(TrainingPracticeMessage.SilenceDetected, viewModel.questionState.value.practice.message)
            assertTrue(voiceAnalyzer.strengthFiles.isEmpty())
            voiceAnalyzer.silenceResult = voiced
            record()
            assertEquals(TrainingPracticeMessage.AnalysisFailed, viewModel.questionState.value.practice.message)
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()
            assertEquals(0, repository.durationCompletionCalls)
            assertEquals(2, fileStore.deleteCalls.count { it == fileStore.wavFile })

            voiceAnalyzer.strengthResult = VoiceAnalysisResult.Success(VoiceStrength(38.5))
            record()
            assertEquals(38.5, viewModel.questionState.value.practice.strength)
            assertEquals(2, voiceAnalyzer.strengthFiles.size)
            assertTrue(voiceAnalyzer.durationFiles.isEmpty())
            viewModel.togglePracticeRecordingPlayback()
            advanceUntilIdle()
            assertEquals(AudioSource.Local(fileStore.wavFile), playback.played.single())
            playback.complete()
            advanceUntilIdle()
            record()
            repository.completionResult = TrainingCompletionResult.Success
            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()
            assertEquals(1, repository.durationCompletionCalls)
            assertEquals(4, fileStore.deleteCalls.count { it == fileStore.wavFile })
        }

    @Test
    fun `duration recording uses five second wav analysis and deletes both private files`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(DURATION_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = durationQuestion()
            viewModel.openStage("1001", DURATION_STAGE)
            advanceUntilIdle()

            assertEquals(AudioSource.Remote(DURATION_PROMPT), playback.played.single())
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(0, capture.startCalls)

            playback.complete()
            advanceUntilIdle()
            viewModel.playPracticeGuide()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(DURATION_GUIDE), playback.played.last())

            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(5_000L, capture.lastConfiguration?.maxDurationMillis)
            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(listOf(fileStore.rawFile), wavPreparer.recordings.map { it.file })
            assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.durationFiles)
            assertEquals(1.75, viewModel.questionState.value.practice.durationSeconds)
            assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(false, viewModel.questionState.value.practice.isAnalyzing)
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)
        }

    @Test
    fun `duration zero result uses legacy two second feedback and native failure stays retryable`() =
        runTest(dispatcher) {
            openDurationQuestion()
            voiceAnalyzer.durationResult = VoiceAnalysisResult.Success(VoiceDurationSeconds(0.0))
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()
            assertEquals(2.0, viewModel.questionState.value.practice.durationSeconds)

            voiceAnalyzer.durationResult = VoiceAnalysisResult.Failure(VoiceAnalysisError.TooShort)
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()
            assertEquals(TrainingPracticeMessage.AnalysisFailed, viewModel.questionState.value.practice.message)
            assertEquals(null, viewModel.questionState.value.practice.durationSeconds)
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)
        }

    @Test
    fun `leaving during duration analysis cancels work and deletes wav`() =
        runTest(dispatcher) {
            openDurationQuestion()
            voiceAnalyzer.waitForever = true
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            runCurrent()
            assertEquals(true, viewModel.questionState.value.practice.isAnalyzing)

            viewModel.clearQuestion()
            runCurrent()

            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)
        }

    @Test
    fun `ending the authenticated session permanently cancels native analysis`() =
        runTest(dispatcher) {
            openDurationQuestion()
            voiceAnalyzer.waitForever = true
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            runCurrent()

            viewModel.cancelSessionWork().join()
            runCurrent()

            assertEquals(true, voiceAnalyzer.waitWasCancelled)
            assertEquals(true, viewModel.cancelSessionWork().isCancelled)
        }

    @Test
    fun `duration final completion is single flight and refreshes stages`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(DURATION_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = durationQuestion()
            viewModel.openStage("1001", DURATION_STAGE)
            advanceUntilIdle()
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.durationCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
        }

    @Test
    fun `pitch prompt gates ten second recording and native pitch analysis`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(PITCH_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = pitchQuestion()
            viewModel.openStage("1001", PITCH_STAGE)
            advanceUntilIdle()

            assertEquals(AudioSource.Remote(PITCH_PROMPT), playback.played.single())
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(0, capture.startCalls)

            playback.complete()
            advanceUntilIdle()
            viewModel.playPracticeGuide()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(PITCH_GUIDE), playback.played.last())

            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(10_000L, capture.lastConfiguration?.maxDurationMillis)
            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(listOf(fileStore.rawFile), wavPreparer.recordings.map { it.file })
            assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.pitchFiles)
            assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(false, viewModel.questionState.value.practice.isAnalyzing)
            assertEquals(236.36, viewModel.questionState.value.practice.pitchHz)
            assertEquals(2.0, requireNotNull(viewModel.questionState.value.practice.pitchFeedbackSeconds), 0.0001)
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)
        }

    @Test
    fun `pitch native failure remains retryable and successful completion is single flight`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(PITCH_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = pitchQuestion()
            viewModel.openStage("1001", PITCH_STAGE)
            advanceUntilIdle()
            playback.complete()
            advanceUntilIdle()

            voiceAnalyzer.pitchResult = VoiceAnalysisResult.Failure(VoiceAnalysisError.TooShort)
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()
            assertEquals(TrainingPracticeMessage.AnalysisFailed, viewModel.questionState.value.practice.message)
            assertEquals(false, viewModel.questionState.value.practice.hasRecorded)

            voiceAnalyzer.pitchResult = VoiceAnalysisResult.Success(VoicePitchHz(218.18))
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()
            repository.completionResult = TrainingCompletionResult.Success
            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.pitchCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
        }

    @Test
    fun `tone prompt gates recording and correct native result plays success feedback`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(TONE_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = toneQuestion(page = 1)
            viewModel.openStage("1001", TONE_STAGE)
            advanceUntilIdle()

            assertEquals(AudioSource.Remote(TONE_PROMPT), playback.played.single())
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(0, capture.startCalls)

            playback.complete()
            advanceUntilIdle()
            viewModel.playPracticeGuide()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(TONE_GUIDE), playback.played.last())

            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(10_000L, capture.lastConfiguration?.maxDurationMillis)
            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.silenceFiles)
            assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.toneFiles)
            assertEquals(listOf(fileStore.wavFile), plpExtractor.extractedFrom)
            assertEquals(1, viewModel.questionState.value.practice.detectedTone)
            assertEquals(true, viewModel.questionState.value.practice.isToneCorrect)
            assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(AudioSource.Remote(TONE_SUCCESS), playback.played.last())
            assertEquals(listOf("training-analysis"), fileStore.deletedIds)
        }

    @Test
    fun `tone wrong result plays failed feedback and remains eligible for retry`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(TONE_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = toneQuestion(page = 2)
            viewModel.openStage("1001", TONE_STAGE)
            advanceUntilIdle()
            playback.complete()
            advanceUntilIdle()
            voiceAnalyzer.toneResult = VoiceAnalysisResult.Success(VoiceTone(1))

            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(1, viewModel.questionState.value.practice.detectedTone)
            assertEquals(false, viewModel.questionState.value.practice.isToneCorrect)
            assertEquals(AudioSource.Remote(TONE_FAILED), playback.played.last())
        }

    @Test
    fun `tone requires a fresh analyzed recording on every page and uploads final artifacts once`() =
        runTest(dispatcher) {
            repository.stageResult = TrainingStageListResult.Success(TONE_CATALOG)
            viewModel.loadStages("1001", COURSE)
            advanceUntilIdle()
            repository.questionResult = toneQuestion(page = 1)
            viewModel.openStage("1001", TONE_STAGE)
            advanceUntilIdle()

            repeat(4) { index ->
                val page = index + 1
                playback.complete()
                advanceUntilIdle()
                voiceAnalyzer.toneResult = VoiceAnalysisResult.Success(VoiceTone(page))
                viewModel.startPracticeRecording()
                advanceUntilIdle()
                viewModel.stopPracticeRecording()
                advanceUntilIdle()
                if (page < 4) {
                    repository.questionResult = toneQuestion(page = page + 1)
                    viewModel.nextQuestion("1001")
                    advanceUntilIdle()
                    assertEquals(page + 1, viewModel.questionState.value.requestedPage)
                    assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
                }
            }
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.toneCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(4, plpExtractor.deleted.size)
        }

    @Test
    fun `new breath one records ten seconds detects voice and replays retained wav locally`() =
        runTest(dispatcher) {
            openNewBreathOneQuestion()

            assertEquals(true, viewModel.questionState.value.practice.isPromptCompleted)
            assertEquals(emptyList<AudioSource>(), playback.played)
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(10_000L, capture.lastConfiguration?.maxDurationMillis)

            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(listOf(fileStore.rawFile), wavPreparer.recordings.map { it.file })
            assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.silenceFiles)
            assertEquals(listOf("training-recording"), fileStore.deletedIds)
            assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(false, viewModel.questionState.value.practice.isAnalyzing)

            viewModel.togglePracticeRecordingPlayback()
            advanceUntilIdle()
            assertEquals(AudioSource.Local(fileStore.wavFile), playback.played.single())
            assertEquals(true, viewModel.questionState.value.practice.isRecordingPlaybackPlaying)
            playback.complete()
            advanceUntilIdle()
            assertEquals(false, viewModel.questionState.value.practice.isRecordingPlaybackPlaying)

            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)
            assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
        }

    @Test
    fun `new breath one silence and analysis failure delete all files and require retry`() =
        runTest(dispatcher) {
            openNewBreathOneQuestion()
            voiceAnalyzer.silenceResult =
                VoiceAnalysisResult.Success(SilenceDetection(0, false, 0f, 0f))
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(TrainingPracticeMessage.SilenceDetected, viewModel.questionState.value.practice.message)
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)

            voiceAnalyzer.silenceResult = VoiceAnalysisResult.Failure(VoiceAnalysisError.NativeFailure)
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()

            assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(TrainingPracticeMessage.AnalysisFailed, viewModel.questionState.value.practice.message)
        }

    @Test
    fun `leaving new breath one during silence analysis cancels work and deletes private files`() =
        runTest(dispatcher) {
            openNewBreathOneQuestion()
            voiceAnalyzer.silenceWaitForever = true
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            runCurrent()
            assertEquals(true, viewModel.questionState.value.practice.isAnalyzing)

            viewModel.clearQuestion()
            advanceUntilIdle()

            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
        }

    @Test
    fun `new breath one completion is single flight and refreshes stages`() =
        runTest(dispatcher) {
            openNewBreathOneQuestion()
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()
            assertEquals(0, repository.newBreathOneCompletionCalls)

            voiceAnalyzer.silenceResult =
                VoiceAnalysisResult.Success(SilenceDetection(1, true, 0.1f, 0.2f))
            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.newBreathOneCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
        }

    @Test
    fun `new breath two requires a fresh valid recording on both pages and completes final part once`() =
        runTest(dispatcher) {
            openNewBreathTwoQuestion(page = 1)

            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            assertEquals(1, repository.questionCalls)
            assertEquals(1, viewModel.questionState.value.requestedPage)

            viewModel.startPracticeRecording()
            advanceUntilIdle()
            assertEquals(10_000L, capture.lastConfiguration?.maxDurationMillis)
            viewModel.stopPracticeRecording()
            advanceUntilIdle()
            assertEquals(true, viewModel.questionState.value.practice.hasRecorded)

            repository.questionResult = newBreathTwoQuestion(page = 2)
            viewModel.nextQuestion("1001")
            advanceUntilIdle()

            assertEquals(2, repository.questionCalls)
            assertEquals(2, viewModel.questionState.value.requestedPage)
            assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
            assertEquals(listOf("training-recording", "training-analysis"), fileStore.deletedIds)

            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()
            assertEquals(0, repository.newBreathTwoCompletionCalls)

            viewModel.startPracticeRecording()
            advanceUntilIdle()
            viewModel.stopPracticeRecording()
            advanceUntilIdle()
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.newBreathTwoCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
        }

    @Test
    fun `pronounce records ten seconds detects voice replays locally and requires a fresh recording per page`() =
        runTest(dispatcher) {
            openPronounceQuestion(page = 1)

            assertEquals(true, viewModel.questionState.value.practice.isPromptCompleted)
            assertEquals(emptyList<AudioSource>(), playback.played)
            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            assertEquals(1, repository.questionCalls)

            repeat(4) { index ->
                val page = index + 1
                if (page == 4) {
                    viewModel.completePracticeTraining("1001")
                    advanceUntilIdle()
                    assertEquals(0, repository.pronounceCompletionCalls)
                }
                viewModel.startPracticeRecording()
                advanceUntilIdle()
                assertEquals(10_000L, capture.lastConfiguration?.maxDurationMillis)
                viewModel.stopPracticeRecording()
                advanceUntilIdle()

                assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
                if (page == 1) {
                    assertEquals(listOf(fileStore.rawFile), wavPreparer.recordings.map { it.file })
                    assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.silenceFiles)
                    viewModel.togglePracticeRecordingPlayback()
                    advanceUntilIdle()
                    assertEquals(AudioSource.Local(fileStore.wavFile), playback.played.single())
                }
                if (page < 4) {
                    repository.questionResult = pronounceQuestion(page = page + 1)
                    viewModel.nextQuestion("1001")
                    advanceUntilIdle()
                    assertEquals(page + 1, viewModel.questionState.value.requestedPage)
                    assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
                }
            }
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.pronounceCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(4, wavPreparer.recordings.size)
            assertEquals(4, voiceAnalyzer.silenceFiles.size)
        }

    @Test
    fun `syllable records ten seconds detects voice replays locally and requires a fresh recording per page`() =
        runTest(dispatcher) {
            openSyllableQuestion(page = 1)

            assertEquals(true, viewModel.questionState.value.practice.isPromptCompleted)
            assertEquals(emptyList<AudioSource>(), playback.played)
            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            assertEquals(1, repository.questionCalls)

            repeat(4) { index ->
                val page = index + 1
                if (page == 4) {
                    viewModel.completePracticeTraining("1001")
                    advanceUntilIdle()
                    assertEquals(0, repository.syllableCompletionCalls)
                }
                viewModel.startPracticeRecording()
                advanceUntilIdle()
                assertEquals(10_000L, capture.lastConfiguration?.maxDurationMillis)
                viewModel.stopPracticeRecording()
                advanceUntilIdle()

                assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
                if (page == 1) {
                    assertEquals(listOf(fileStore.rawFile), wavPreparer.recordings.map { it.file })
                    assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.silenceFiles)
                    viewModel.togglePracticeRecordingPlayback()
                    advanceUntilIdle()
                    assertEquals(AudioSource.Local(fileStore.wavFile), playback.played.single())
                }
                if (page < 4) {
                    repository.questionResult = syllableQuestion(page = page + 1)
                    viewModel.nextQuestion("1001")
                    advanceUntilIdle()
                    assertEquals(page + 1, viewModel.questionState.value.requestedPage)
                    assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
                }
            }
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.syllableCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(4, wavPreparer.recordings.size)
            assertEquals(4, voiceAnalyzer.silenceFiles.size)
        }

    @Test
    fun `word standard audio is manual and every page requires a valid locally replayable recording`() =
        runTest(dispatcher) {
            openWordQuestion(page = 1)

            assertEquals(false, viewModel.questionState.value.practice.isPromptCompleted)
            assertEquals(emptyList<AudioSource>(), playback.played)
            viewModel.togglePracticePrompt()
            advanceUntilIdle()
            assertEquals(AudioSource.Remote(WORD_PROMPT), playback.played.single())
            playback.complete()
            advanceUntilIdle()
            viewModel.nextQuestion("1001")
            advanceUntilIdle()
            assertEquals(1, repository.questionCalls)

            repeat(4) { index ->
                val page = index + 1
                if (page == 4) {
                    viewModel.completePracticeTraining("1001")
                    advanceUntilIdle()
                    assertEquals(0, repository.wordCompletionCalls)
                }
                viewModel.startPracticeRecording()
                advanceUntilIdle()
                assertEquals(10_000L, capture.lastConfiguration?.maxDurationMillis)
                viewModel.stopPracticeRecording()
                advanceUntilIdle()

                assertEquals(true, viewModel.questionState.value.practice.hasRecorded)
                if (page == 1) {
                    assertEquals(listOf(fileStore.rawFile), wavPreparer.recordings.map { it.file })
                    assertEquals(listOf(fileStore.wavFile), voiceAnalyzer.silenceFiles)
                    viewModel.togglePracticeRecordingPlayback()
                    advanceUntilIdle()
                    assertEquals(AudioSource.Local(fileStore.wavFile), playback.played.last())
                }
                if (page < 4) {
                    repository.questionResult = wordQuestion(page = page + 1)
                    viewModel.nextQuestion("1001")
                    advanceUntilIdle()
                    assertEquals(page + 1, viewModel.questionState.value.requestedPage)
                    assertEquals(false, viewModel.questionState.value.practice.hasRecorded)
                    assertEquals(false, viewModel.questionState.value.practice.isPromptCompleted)
                }
            }
            repository.completionResult = TrainingCompletionResult.Success

            viewModel.completePracticeTraining("1001")
            viewModel.completePracticeTraining("1001")
            advanceUntilIdle()

            assertEquals(1, repository.wordCompletionCalls)
            assertEquals(2, repository.stageCalls)
            assertEquals(TrainingQuestionUiState(), viewModel.questionState.value)
            assertEquals(4, wavPreparer.recordings.size)
            assertEquals(4, voiceAnalyzer.silenceFiles.size)
        }

    private suspend fun TestScope.openDurationQuestion() {
        repository.stageResult = TrainingStageListResult.Success(DURATION_CATALOG)
        viewModel.loadStages("1001", COURSE)
        advanceUntilIdle()
        repository.questionResult = durationQuestion()
        viewModel.openStage("1001", DURATION_STAGE)
        advanceUntilIdle()
        playback.complete()
        advanceUntilIdle()
    }

    private suspend fun TestScope.openNewBreathOneQuestion() {
        repository.stageResult = TrainingStageListResult.Success(NEW_BREATH_ONE_CATALOG)
        viewModel.loadStages("1001", COURSE)
        advanceUntilIdle()
        repository.questionResult = newBreathOneQuestion()
        viewModel.openStage("1001", NEW_BREATH_ONE_STAGE)
        advanceUntilIdle()
    }

    private suspend fun TestScope.openNewBreathTwoQuestion(page: Int) {
        repository.stageResult = TrainingStageListResult.Success(NEW_BREATH_TWO_CATALOG)
        viewModel.loadStages("1001", COURSE)
        advanceUntilIdle()
        repository.questionResult = newBreathTwoQuestion(page)
        viewModel.openStage("1001", NEW_BREATH_TWO_STAGE)
        advanceUntilIdle()
    }

    private suspend fun TestScope.openPronounceQuestion(page: Int) {
        repository.stageResult = TrainingStageListResult.Success(PRONOUNCE_CATALOG)
        viewModel.loadStages("1001", COURSE)
        advanceUntilIdle()
        repository.questionResult = pronounceQuestion(page)
        viewModel.openStage("1001", PRONOUNCE_STAGE)
        advanceUntilIdle()
    }

    private suspend fun TestScope.openSyllableQuestion(page: Int) {
        repository.stageResult = TrainingStageListResult.Success(SYLLABLE_CATALOG)
        viewModel.loadStages("1001", COURSE)
        advanceUntilIdle()
        repository.questionResult = syllableQuestion(page)
        viewModel.openStage("1001", SYLLABLE_STAGE)
        advanceUntilIdle()
    }

    private suspend fun TestScope.openWordQuestion(page: Int) {
        repository.stageResult = TrainingStageListResult.Success(WORD_CATALOG)
        viewModel.loadStages("1001", COURSE)
        advanceUntilIdle()
        repository.questionResult = wordQuestion(page)
        viewModel.openStage("1001", WORD_STAGE)
        advanceUntilIdle()
    }

    private fun durationQuestion() =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 473,
                page = 1,
                totalPages = 1,
                template = StageTemplate.DurationTraining,
                content =
                    TrainingQuestionContent.Guided(
                        title = "请尽可能持续发音/a:/",
                        instruction = "",
                        imageUrl = "",
                        posterUrl = "https://emotionannotation.siat.ac.cn/tree.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/tree.webm",
                        exampleAudioUrl = DURATION_PROMPT,
                        successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                        failedAudioUrl = "",
                        guideAudioUrl = DURATION_GUIDE,
                    ),
            ),
        )

    private fun pitchQuestion() =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 9002,
                page = 1,
                totalPages = 1,
                template = StageTemplate.PitchControl,
                content =
                    TrainingQuestionContent.Guided(
                        title = "点击录音按钮并发音ba，点击图片播放标准音",
                        instruction = "",
                        imageUrl = "",
                        posterUrl = "https://emotionannotation.siat.ac.cn/pitch.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/pitch.webm",
                        exampleAudioUrl = PITCH_PROMPT,
                        successAudioUrl = "",
                        failedAudioUrl = "",
                        guideAudioUrl = PITCH_GUIDE,
                    ),
            ),
        )

    private fun toneQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 7 + page,
                page = page,
                totalPages = 4,
                template = StageTemplate.ToneTraining,
                content =
                    TrainingQuestionContent.Guided(
                        title = "点击录音按钮，按照画面中的拼音提示发音",
                        instruction = "",
                        imageUrl = "",
                        posterUrl = "https://emotionannotation.siat.ac.cn/tone-$page.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/tone-$page.webm",
                        exampleAudioUrl = TONE_PROMPT,
                        successAudioUrl = TONE_SUCCESS,
                        failedAudioUrl = TONE_FAILED,
                        guideAudioUrl = TONE_GUIDE,
                    ),
            ),
        )

    private fun newBreathOneQuestion() =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 9001,
                page = 1,
                totalPages = 1,
                template = StageTemplate.NewBreathOneTraining,
                content =
                    TrainingQuestionContent.Guided(
                        title = "点击图片，根据视频指导开始动作",
                        instruction = "全身放松，一手放腹",
                        imageUrl = "",
                        posterUrl = "https://emotionannotation.siat.ac.cn/poster.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/guide.mp4",
                        exampleAudioUrl = "",
                        successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                        failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                    ),
            ),
        )

    private fun newBreathTwoQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 84 + page,
                page = page,
                totalPages = 2,
                template = StageTemplate.NewBreathTwoTraining,
                content =
                    TrainingQuestionContent.Guided(
                        title = "点击图片，根据视频指导开始动作",
                        instruction = if (page == 1) "全身放松，双手下垂" else "全身放松，一手按腹",
                        imageUrl = "",
                        posterUrl = "https://emotionannotation.siat.ac.cn/deep-$page.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/deep-$page.mp4",
                        exampleAudioUrl = "",
                        successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                        failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                    ),
            ),
        )

    private fun pronounceQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 68 + page,
                page = page,
                totalPages = 4,
                template = StageTemplate.PronounceTraining,
                content =
                    TrainingQuestionContent.Guided(
                        title = if (page == 1) "ɑ" else "mā",
                        instruction = "发音时，嘴唇自然张大，舌放平，声带颤动。",
                        imageUrl = "https://emotionannotation.siat.ac.cn/pronounce-$page.png",
                        posterUrl = "https://emotionannotation.siat.ac.cn/preview.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/pronounce-$page.webm",
                        exampleAudioUrl = "",
                        successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                        failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                    ),
            ),
        )

    private fun syllableQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 11 + page,
                page = page,
                totalPages = 4,
                template = StageTemplate.SyllablePronunciation,
                content =
                    TrainingQuestionContent.Guided(
                        title = if (page == 1) "bá" else "pō",
                        instruction = "拔：先紧闭双唇，使小团气流突破双唇阻碍。",
                        imageUrl = "https://emotionannotation.siat.ac.cn/syllable-$page.png",
                        posterUrl = "https://emotionannotation.siat.ac.cn/preview.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/syllable-$page.webm",
                        exampleAudioUrl = "",
                        successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                        failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                    ),
            ),
        )

    private fun wordQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 16 + page,
                page = page,
                totalPages = 4,
                template = StageTemplate.WordLearning,
                content =
                    TrainingQuestionContent.Guided(
                        title = "点击录音按钮，朗读图片右侧词语",
                        instruction = if (page == 1) "bá luó bo\n拔 萝 卜" else "pō shuǐ\n泼 水",
                        imageUrl = "https://emotionannotation.siat.ac.cn/word-$page.png",
                        posterUrl = "",
                        animationUrl = "https://emotionannotation.siat.ac.cn/word-$page.webm",
                        exampleAudioUrl = WORD_PROMPT,
                        successAudioUrl = "https://emotionannotation.siat.ac.cn/success.mp3",
                        failedAudioUrl = "https://emotionannotation.siat.ac.cn/failed.mp3",
                    ),
            ),
        )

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
                        posterUrl = "https://emotionannotation.siat.ac.cn/poster.png",
                        animationUrl = "https://emotionannotation.siat.ac.cn/action.webm",
                        exampleAudioUrl = BREATH_PROMPT,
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
                                    "https://emotionannotation.siat.ac.cn/one.png",
                                    "https://emotionannotation.siat.ac.cn/one.mp3",
                                    null,
                                ),
                                com.yuanyin.children.training.model.TrainingChoiceOption(
                                    1,
                                    "二",
                                    "https://emotionannotation.siat.ac.cn/two.png",
                                    "https://emotionannotation.siat.ac.cn/two.mp3",
                                    null,
                                ),
                            ),
                    ),
            ),
        )

    private fun identificationQuestion(page: Int) =
        TrainingQuestionResult.Success(
            TrainingQuestion(
                partId = 940 + page,
                page = page,
                totalPages = 4,
                template = StageTemplate.AuditoryIdentification,
                content =
                    TrainingQuestionContent.Choice(
                        promptAudioUrl = PROMPT_AUDIO,
                        options =
                            listOf(
                                TrainingChoiceOption(
                                    id = 0,
                                    label = "坡",
                                    imageUrl = "https://emotionannotation.siat.ac.cn/po.png",
                                    audioUrl = WRONG_OPTION_AUDIO,
                                    isCorrect = false,
                                ),
                                TrainingChoiceOption(
                                    id = 1,
                                    label = "趴",
                                    imageUrl = "https://emotionannotation.siat.ac.cn/pa.png",
                                    audioUrl = CORRECT_OPTION_AUDIO,
                                    isCorrect = true,
                                ),
                            ),
                        feedback =
                            TrainingChoiceFeedback(
                                success = TrainingFeedbackMedia(SUCCESS_AUDIO, SUCCESS_VIDEO, SUCCESS_POSTER),
                                failed =
                                    TrainingFeedbackMedia(
                                        FAILED_AUDIO,
                                        "https://emotionannotation.siat.ac.cn/fail.webm",
                                        "",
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
                imageUrl = "https://emotionannotation.siat.ac.cn/course.png",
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
        val IDENTIFICATION_STAGE =
            TrainingStage(
                id = 18,
                title = "听觉辨识",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.AuditoryIdentification,
                lastCompletedAt = "",
            )
        val IDENTIFICATION_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(IDENTIFICATION_STAGE),
            )
        val BREATH_STAGE =
            TrainingStage(
                id = 19,
                title = "呼吸训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 2,
                template = StageTemplate.BreathTraining,
                lastCompletedAt = "",
            )
        val BREATH_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(BREATH_STAGE),
            )
        val DURATION_STAGE =
            TrainingStage(
                id = 21,
                title = "音长训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.DurationTraining,
                lastCompletedAt = "",
            )
        val DURATION_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(DURATION_STAGE),
            )
        val PITCH_STAGE =
            TrainingStage(
                id = 9002,
                title = "音高控制训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.PitchControl,
                lastCompletedAt = "",
            )
        val PITCH_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(PITCH_STAGE),
            )
        val TONE_STAGE =
            TrainingStage(
                id = 5,
                title = "声调训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.ToneTraining,
                lastCompletedAt = "",
            )
        val TONE_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(TONE_STAGE),
            )
        val NEW_BREATH_ONE_STAGE =
            TrainingStage(
                id = 9001,
                title = "呼吸训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.NewBreathOneTraining,
                lastCompletedAt = "",
            )
        val NEW_BREATH_ONE_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(NEW_BREATH_ONE_STAGE),
            )
        val NEW_BREATH_TWO_STAGE =
            TrainingStage(
                id = 26,
                title = "深呼吸训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 2,
                template = StageTemplate.NewBreathTwoTraining,
                lastCompletedAt = "",
            )
        val NEW_BREATH_TWO_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(NEW_BREATH_TWO_STAGE),
            )
        val PRONOUNCE_STAGE =
            TrainingStage(
                id = 20,
                title = "发音训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.PronounceTraining,
                lastCompletedAt = "",
            )
        val PRONOUNCE_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(PRONOUNCE_STAGE),
            )
        val SYLLABLE_STAGE =
            TrainingStage(
                id = 6,
                title = "音节发音训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.SyllablePronunciation,
                lastCompletedAt = "",
            )
        val SYLLABLE_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(SYLLABLE_STAGE),
            )
        val WORD_STAGE =
            TrainingStage(
                id = 7,
                title = "词语学习",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.WordLearning,
                lastCompletedAt = "",
            )
        val WORD_CATALOG =
            TrainingStageCatalog(
                turn = "123e4567-e89b-12d3-a456-426614174000",
                stages = listOf(WORD_STAGE),
            )
        const val PROMPT_AUDIO = "https://emotionannotation.siat.ac.cn/prompt.mp3"
        const val WRONG_OPTION_AUDIO = "https://emotionannotation.siat.ac.cn/po.mp3"
        const val CORRECT_OPTION_AUDIO = "https://emotionannotation.siat.ac.cn/pa.mp3"
        const val SUCCESS_AUDIO = "https://emotionannotation.siat.ac.cn/success.mp3"
        const val FAILED_AUDIO = "https://emotionannotation.siat.ac.cn/failed.mp3"
        const val SUCCESS_VIDEO = "https://emotionannotation.siat.ac.cn/success.webm"
        const val SUCCESS_POSTER = "https://emotionannotation.siat.ac.cn/success.png"
        const val BREATH_PROMPT = "https://emotionannotation.siat.ac.cn/breath-prompt.mp3"
        const val DURATION_PROMPT = "https://emotionannotation.siat.ac.cn/duration-prompt.mp3"
        const val DURATION_GUIDE = "https://emotionannotation.siat.ac.cn/duration-guide.mp3"
        const val PITCH_PROMPT = "https://emotionannotation.siat.ac.cn/pitch-prompt.mp3"
        const val PITCH_GUIDE = "https://emotionannotation.siat.ac.cn/pitch-guide.mp3"
        const val TONE_PROMPT = "https://emotionannotation.siat.ac.cn/tone-prompt.mp3"
        const val TONE_GUIDE = "https://emotionannotation.siat.ac.cn/tone-guide.mp3"
        const val TONE_SUCCESS = "https://emotionannotation.siat.ac.cn/tone-success.mp3"
        const val TONE_FAILED = "https://emotionannotation.siat.ac.cn/tone-failed.mp3"
        const val WORD_PROMPT = "https://emotionannotation.siat.ac.cn/word-prompt.mp3"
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
    var requestedPage = 0
    var completionCalls = 0
    var breathCompletionCalls = 0
    var durationCompletionCalls = 0
    var pitchCompletionCalls = 0
    var newBreathOneCompletionCalls = 0
    var newBreathTwoCompletionCalls = 0
    var pronounceCompletionCalls = 0
    var syllableCompletionCalls = 0
    var wordCompletionCalls = 0
    var toneCompletionCalls = 0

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
        requestedPage = page
        return questionResult
    }

    override suspend fun completeAuditoryChoice(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        completionCalls += 1
        return completionResult
    }

    override suspend fun completeBreathTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        breathCompletionCalls += 1
        return completionResult
    }

    override suspend fun completeDurationTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        durationCompletionCalls += 1
        return completionResult
    }

    override suspend fun completePitchControlTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        pitchCompletionCalls += 1
        return completionResult
    }

    override suspend fun completeNewBreathOneTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        newBreathOneCompletionCalls += 1
        return completionResult
    }

    override suspend fun completeNewBreathTwoTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        newBreathTwoCompletionCalls += 1
        return completionResult
    }

    override suspend fun completePronounceTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        pronounceCompletionCalls += 1
        return completionResult
    }

    override suspend fun completeSyllablePronunciationTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        syllableCompletionCalls += 1
        return completionResult
    }

    override suspend fun completeWordLearning(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
    ): TrainingCompletionResult {
        wordCompletionCalls += 1
        return completionResult
    }

    override suspend fun completeToneTraining(
        userId: String,
        course: TrainingCourse,
        catalog: TrainingStageCatalog,
        stage: TrainingStage,
        finalQuestion: TrainingQuestion,
        rawPcm: AudioFile,
        plp: PlpFeatureFile,
    ): TrainingCompletionResult {
        toneCompletionCalls += 1
        return completionResult
    }
}

private class FakeTrainingAudioCapture : LeveledAudioCapture {
    private val mutableState = MutableStateFlow<AudioCaptureState>(AudioCaptureState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioCaptureEvent>(extraBufferCapacity = 1)
    private val mutableInputLevel = MutableStateFlow(0)
    private val mutableInputLevelSamples = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    var startCalls = 0
    var stopCalls = 0
    var cancelCalls = 0
    var stopResult: AudioOperationResult? = null
    var lastConfiguration: AudioCaptureConfiguration? = null
    private var activeFile: AudioFile? = null

    override val state: StateFlow<AudioCaptureState> = mutableState
    override val events: Flow<AudioCaptureEvent> = mutableEvents
    override val inputLevelPercent: StateFlow<Int> = mutableInputLevel
    override val inputLevelSamples: Flow<Int> = mutableInputLevelSamples

    override suspend fun start(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ): AudioOperationResult {
        startCalls += 1
        lastConfiguration = configuration
        activeFile = target
        mutableState.value = AudioCaptureState.Recording(target, 1)
        return AudioOperationResult.Accepted
    }

    override suspend fun stop(): AudioOperationResult {
        stopCalls += 1
        val file = requireNotNull(activeFile)
        activeFile = null
        mutableState.value = AudioCaptureState.Idle
        mutableInputLevel.value = 0
        stopResult?.let { return it }
        return AudioOperationResult.RecordingReady(
            AudioRecording.fromBytes(file, PcmAudioFormat.SpeechAnalysis, 3_200),
        )
    }

    override suspend fun cancel(): AudioOperationResult {
        cancelCalls += 1
        activeFile = null
        mutableState.value = AudioCaptureState.Idle
        mutableInputLevel.value = 0
        return AudioOperationResult.Accepted
    }

    override suspend fun interrupt(error: AudioError): AudioOperationResult {
        activeFile = null
        mutableState.value = AudioCaptureState.Failed(error)
        mutableEvents.emit(AudioCaptureEvent.Interrupted(error))
        return AudioOperationResult.Accepted
    }

    fun emitLevel(level: Int) {
        mutableInputLevel.value = level
        mutableInputLevelSamples.tryEmit(level)
    }
}

private class FakeTrainingAudioFileStore : AudioFileStore {
    val deleteCalls = mutableListOf<AudioFile>()
    val deletedIds: List<String> get() = deleteCalls.map { it.id }.distinct()
    val rawFile =
        AudioFile(
            id = "training-recording",
            absolutePath = "/cache/audio/training-recording.pcm",
            purpose = AudioFilePurpose.Recording,
            container = AudioContainer.RawPcm,
        )
    val wavFile =
        AudioFile(
            id = "training-analysis",
            absolutePath = "/cache/audio/training-analysis.wav",
            purpose = AudioFilePurpose.AlgorithmIntermediate,
            container = AudioContainer.Wav,
        )

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult = AudioFileResult.Success(if (container == AudioContainer.RawPcm) rawFile else wavFile)

    override suspend fun inspect(file: AudioFile): AudioFileInfoResult =
        AudioFileInfoResult.Success(AudioFileInfo(file, 0, 1))

    override suspend fun delete(file: AudioFile): AudioOperationResult {
        deleteCalls += file
        return AudioOperationResult.Accepted
    }

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ): AudioCleanupResult = AudioCleanupResult(deletedFiles = 0, reclaimedBytes = 0, failedFiles = 0)
}

private class FakeTrainingWavPreparer(
    private val wavFile: AudioFile,
) : WavUploadPreparer {
    val recordings = mutableListOf<AudioRecording>()

    override suspend fun prepare(recording: AudioRecording): AudioFileResult {
        recordings += recording
        return AudioFileResult.Success(wavFile)
    }
}

private class FakeTrainingVoiceAnalyzer : VoiceAnalyzer {
    val durationFiles = mutableListOf<AudioFile>()
    val pitchFiles = mutableListOf<AudioFile>()
    val silenceFiles = mutableListOf<AudioFile>()
    val toneFiles = mutableListOf<AudioFile>()
    var durationResult: VoiceAnalysisResult<VoiceDurationSeconds> =
        VoiceAnalysisResult.Success(VoiceDurationSeconds(1.75))
    var silenceResult: VoiceAnalysisResult<SilenceDetection> =
        VoiceAnalysisResult.Success(SilenceDetection(1, true, 0.1f, 0.2f))
    var pitchResult: VoiceAnalysisResult<VoicePitchHz> =
        VoiceAnalysisResult.Success(VoicePitchHz(236.36))
    var toneResult: VoiceAnalysisResult<VoiceTone> = VoiceAnalysisResult.Success(VoiceTone(1))
    var waitForever = false
    var silenceWaitForever = false
    var waitWasCancelled = false

    override suspend fun detectDuration(wav: AudioFile): VoiceAnalysisResult<VoiceDurationSeconds> {
        durationFiles += wav
        if (waitForever) {
            try {
                awaitCancellation()
            } finally {
                waitWasCancelled = true
            }
        }
        return durationResult
    }

    override suspend fun detectSilence(wav: AudioFile): VoiceAnalysisResult<SilenceDetection> {
        silenceFiles += wav
        if (silenceWaitForever) awaitCancellation()
        return silenceResult
    }

    override suspend fun detectPitch(wav: AudioFile): VoiceAnalysisResult<VoicePitchHz> {
        pitchFiles += wav
        return pitchResult
    }

    val strengthFiles = mutableListOf<AudioFile>()
    var strengthResult: VoiceAnalysisResult<VoiceStrength> =
        VoiceAnalysisResult.Failure(VoiceAnalysisError.NativeFailure)

    override suspend fun detectStrength(wav: AudioFile): VoiceAnalysisResult<VoiceStrength> {
        strengthFiles += wav
        return strengthResult
    }

    override suspend fun detectTone(wav: AudioFile): VoiceAnalysisResult<VoiceTone> {
        toneFiles += wav
        return toneResult
    }
}

private class FakeTrainingPlpExtractor : PlpExtractor {
    val extractedFrom = mutableListOf<AudioFile>()
    val deleted = mutableListOf<PlpFeatureFile>()
    val feature = PlpFeatureFile("tone-feature", "/cache/plp-features/plp-tone-feature.plp", 10)

    override suspend fun extract(wav: AudioFile): PlpExtractionResult {
        extractedFrom += wav
        return PlpExtractionResult.Success(feature)
    }

    override suspend fun delete(file: PlpFeatureFile): Boolean {
        deleted += file
        return true
    }

    override suspend fun clearTemporary() = TemporaryFileCleanupResult(0, 0)
}

private class FakeTrainingAudioPlayback : AudioPlayback {
    private val mutableState = MutableStateFlow<AudioPlaybackState>(AudioPlaybackState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioPlaybackEvent>(extraBufferCapacity = 4)
    val played = mutableListOf<AudioSource>()
    val preloaded = mutableListOf<AudioSource.Remote>()
    var waitToPlay = false
    var pendingCancelled = false
    var stopCalls = 0

    override val state: StateFlow<AudioPlaybackState> = mutableState
    override val events: Flow<AudioPlaybackEvent> = mutableEvents

    override suspend fun preload(source: AudioSource.Remote): AudioOperationResult {
        preloaded += source
        mutableState.value = AudioPlaybackState.Preloading(source)
        return AudioOperationResult.Accepted
    }

    override suspend fun play(source: AudioSource): AudioOperationResult {
        if (waitToPlay) {
            try {
                awaitCancellation()
            } finally {
                pendingCancelled = true
            }
        }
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

    fun fail() {
        val source = (mutableState.value as? AudioPlaybackState.Playing)?.source ?: return
        mutableState.value = AudioPlaybackState.Failed(source, AudioError.Network)
    }
}
