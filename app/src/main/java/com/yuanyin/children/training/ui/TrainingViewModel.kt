package com.yuanyin.children.training.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioCaptureConfiguration
import com.yuanyin.children.core.audio.AudioCaptureEvent
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioError
import com.yuanyin.children.core.audio.AudioFile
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
import com.yuanyin.children.core.audio.analysis.VoiceAnalysisResult
import com.yuanyin.children.core.audio.analysis.VoiceAnalyzer
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.data.TrainingCompletionResult
import com.yuanyin.children.training.data.TrainingCourseListResult
import com.yuanyin.children.training.data.TrainingQuestionResult
import com.yuanyin.children.training.data.TrainingRepository
import com.yuanyin.children.training.data.TrainingStageListResult
import com.yuanyin.children.training.model.SpokenExercise
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TrainingCourseUiState(
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val courses: List<TrainingCourse> = emptyList(),
    val message: TrainingMessage? = null,
)

data class TrainingStageUiState(
    val course: TrainingCourse? = null,
    val isLoading: Boolean = false,
    val catalog: TrainingStageCatalog? = null,
    val message: TrainingMessage? = null,
)

data class TrainingQuestionUiState(
    val course: TrainingCourse? = null,
    val stage: TrainingStage? = null,
    val requestedPage: Int = 1,
    val isLoading: Boolean = false,
    val question: TrainingQuestion? = null,
    val isEmpty: Boolean = false,
    val isCompleting: Boolean = false,
    val identification: TrainingIdentificationUiState = TrainingIdentificationUiState(),
    val practice: TrainingPracticeUiState = TrainingPracticeUiState(),
    val message: TrainingMessage? = null,
)

data class TrainingPracticeUiState(
    val isPromptPlaying: Boolean = false,
    val isPromptCompleted: Boolean = false,
    val isRecording: Boolean = false,
    val inputLevelPercent: Int = 0,
    val breathTriggered: Boolean = false,
    val hasRecorded: Boolean = false,
    val isRecordingPlaybackPlaying: Boolean = false,
    val isAnalyzing: Boolean = false,
    val durationSeconds: Double? = null,
    val strength: Double? = null,
    val durationFeedbackSequence: Int = 0,
    val pitchHz: Double? = null,
    val pitchFeedbackSeconds: Double? = null,
    val pitchFeedbackSequence: Int = 0,
    val detectedTone: Int? = null,
    val isToneCorrect: Boolean? = null,
    val toneFeedbackSequence: Int = 0,
    val message: TrainingPracticeMessage? = null,
)

enum class TrainingPracticeMessage {
    CompletePromptFirst,
    PermissionDenied,
    RecordingBusy,
    RecordingUnavailable,
    RecordingInterrupted,
    FileError,
    AnalysisFailed,
    SilenceDetected,
    RecordingPlaybackFailed,
    PromptPlaybackFailed,
}

data class TrainingPlaybackUiState(
    val activeUrl: String? = null,
    val isActive: Boolean = false,
    val isSequence: Boolean = false,
    val hasError: Boolean = false,
    val isPreparing: Boolean = false,
)

data class TrainingIdentificationUiState(
    val isPromptPlaying: Boolean = false,
    val isSelectionEnabled: Boolean = false,
    val selectedOptionId: Int? = null,
    val successFeedbackVideoUrl: String? = null,
    val successFeedbackPosterUrl: String? = null,
)

enum class TrainingMessage {
    Offline,
    Timeout,
    InvalidResponse,
    UnsupportedTemplate,
    CompletionFailed,
    Unexpected,
}

class TrainingViewModel(
    private val repository: TrainingRepository,
    private val audioPlayback: AudioPlayback,
    private val audioCapture: LeveledAudioCapture,
    private val audioFileStore: AudioFileStore,
    private val wavPreparer: WavUploadPreparer,
    private val voiceAnalyzer: VoiceAnalyzer,
    private val plpExtractor: PlpExtractor,
) : SessionScopedViewModel() {
    private val mutableCourseState = MutableStateFlow(TrainingCourseUiState())
    private val mutableStageState = MutableStateFlow(TrainingStageUiState())
    private val mutableQuestionState = MutableStateFlow(TrainingQuestionUiState())
    private val mutablePlaybackState = MutableStateFlow(TrainingPlaybackUiState())
    private var loadedCourseKey: Pair<String, UserMode>? = null
    private var activeCourseKey: Pair<String, UserMode>? = null
    private var courseJob: Job? = null
    private var stageJob: Job? = null
    private var questionJob: Job? = null
    private var recordingJob: Job? = null
    private var breathArmingJob: Job? = null
    private var processingJob: Job? = null
    private var activeRawFile: AudioFile? = null
    private var activeWavFile: AudioFile? = null
    private var activePlpFile: PlpFeatureFile? = null
    private var activeRecordingTemplate: StageTemplate? = null
    private val restoredPages = mutableMapOf<CourseStageKey, Int>()
    private val playbackQueue = ArrayDeque<String>()
    private var playbackJob: Job? = null
    private var sequencePlayback = false
    private var activePlayback = ActiveTrainingPlayback.None
    private val recentInputLevels = ArrayDeque<Int>()
    private var breathDetectionArmed = false

    val courseState: StateFlow<TrainingCourseUiState> = mutableCourseState.asStateFlow()
    val stageState: StateFlow<TrainingStageUiState> = mutableStageState.asStateFlow()
    val questionState: StateFlow<TrainingQuestionUiState> = mutableQuestionState.asStateFlow()
    val playbackState: StateFlow<TrainingPlaybackUiState> = mutablePlaybackState.asStateFlow()

    init {
        viewModelScope.launch {
            audioPlayback.state.collect { state ->
                val source = state.sourceOrNull()
                mutablePlaybackState.value =
                    TrainingPlaybackUiState(
                        activeUrl = (source as? AudioSource.Remote)?.url,
                        isActive =
                            state is AudioPlaybackState.Preparing ||
                                state is AudioPlaybackState.Playing ||
                                state is AudioPlaybackState.Paused,
                        isSequence = activePlayback.purpose == TrainingPlaybackPurpose.Sequence,
                        hasError = state is AudioPlaybackState.Failed,
                        isPreparing = state is AudioPlaybackState.Preparing,
                    )
                if (state is AudioPlaybackState.Failed) {
                    val playback = activePlayback
                    if (state.sourceOrNull() == playback.source) {
                        handlePlaybackFailure(playback)
                    }
                }
            }
        }
        viewModelScope.launch {
            audioPlayback.events.collect { event ->
                when (event) {
                    is AudioPlaybackEvent.Completed -> {
                        val playback = activePlayback
                        if (event.source == playback.source) {
                            handlePlaybackFinished(playback)
                        }
                    }
                    is AudioPlaybackEvent.Interrupted -> {
                        val playback = activePlayback
                        if (event.source == playback.source) {
                            handlePlaybackFailure(playback)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            audioCapture.events.collect { event ->
                when (event) {
                    is AudioCaptureEvent.Completed -> processRecording(event.recording)
                    is AudioCaptureEvent.Interrupted -> {
                        if (activeRawFile == null) return@collect
                        discardActiveAudioFiles()
                        resetBreathDetection()
                        activeRecordingTemplate = null
                        mutableQuestionState.value =
                            mutableQuestionState.value.copy(
                                practice =
                                    mutableQuestionState.value.practice.copy(
                                        isRecording = false,
                                        inputLevelPercent = 0,
                                        message = event.error.toPracticeMessage(),
                                    ),
                            )
                    }
                }
            }
        }
        viewModelScope.launch {
            audioCapture.inputLevelSamples.collect { level ->
                val state = mutableQuestionState.value
                val template = state.stage?.template
                if (!state.practice.isRecording || template !in RECORDING_PRACTICE_TEMPLATES) {
                    return@collect
                }
                if (template != StageTemplate.BreathTraining) {
                    mutableQuestionState.value =
                        state.copy(practice = state.practice.copy(inputLevelPercent = level))
                    return@collect
                }
                if (!breathDetectionArmed) {
                    mutableQuestionState.value =
                        state.copy(practice = state.practice.copy(inputLevelPercent = level))
                    return@collect
                }
                recentInputLevels.addLast(level)
                while (recentInputLevels.size > BREATH_LEVEL_WINDOW_SIZE) recentInputLevels.removeFirst()
                val triggered =
                    !state.practice.breathTriggered &&
                        recentInputLevels.size >= BREATH_LEVEL_MIN_SAMPLES &&
                        recentInputLevels.average() > BREATH_TRIGGER_LEVEL &&
                        level < 100
                mutableQuestionState.value =
                    state.copy(
                        practice =
                            state.practice.copy(
                                inputLevelPercent = level,
                                breathTriggered = state.practice.breathTriggered || triggered,
                            ),
                    )
                if (triggered) stopPracticeRecording()
            }
        }
    }

    fun loadCourses(
        userId: String,
        userMode: UserMode,
        force: Boolean = false,
    ) {
        val key = userId to userMode
        if (!force && (loadedCourseKey == key || activeCourseKey == key)) return
        courseJob?.cancel()
        activeCourseKey = key
        val previous = mutableCourseState.value
        mutableCourseState.value =
            TrainingCourseUiState(
                hasLoaded = loadedCourseKey == key,
                isLoading = true,
                courses = previous.courses.takeIf { loadedCourseKey == key }.orEmpty(),
            )
        courseJob =
            viewModelScope.launch {
                mutableCourseState.value =
                    when (val result = repository.getOwnedCourses(userId, userMode)) {
                        is TrainingCourseListResult.Success ->
                            TrainingCourseUiState(hasLoaded = true, courses = result.courses)
                        TrainingCourseListResult.Empty -> TrainingCourseUiState(hasLoaded = true)
                        TrainingCourseListResult.InvalidResponse ->
                            TrainingCourseUiState(hasLoaded = true, message = TrainingMessage.InvalidResponse)
                        is TrainingCourseListResult.Failure ->
                            TrainingCourseUiState(hasLoaded = true, message = result.error.toTrainingMessage())
                    }
                val selectedId = mutableStageState.value.course?.id
                if (selectedId != null && mutableCourseState.value.courses.none { it.id == selectedId }) {
                    mutableStageState.value = TrainingStageUiState()
                    clearQuestion()
                }
                loadedCourseKey = key
                activeCourseKey = null
            }
    }

    fun loadStages(
        userId: String,
        course: TrainingCourse,
        force: Boolean = false,
    ) {
        val previous = mutableStageState.value
        if (!force && previous.course?.id == course.id && (previous.isLoading || previous.catalog != null)) return
        stageJob?.cancel()
        mutableStageState.value = TrainingStageUiState(course = course, isLoading = true)
        stageJob =
            viewModelScope.launch {
                mutableStageState.value =
                    when (val result = repository.getStages(userId, course)) {
                        is TrainingStageListResult.Success ->
                            TrainingStageUiState(course = course, catalog = result.catalog)
                        is TrainingStageListResult.UnsupportedTemplates ->
                            TrainingStageUiState(course = course, message = TrainingMessage.UnsupportedTemplate)
                        TrainingStageListResult.InvalidResponse ->
                            TrainingStageUiState(course = course, message = TrainingMessage.InvalidResponse)
                        is TrainingStageListResult.Failure ->
                            TrainingStageUiState(course = course, message = result.error.toTrainingMessage())
                    }
            }
    }

    fun clearSelectedCourse() {
        stageJob?.cancel()
        clearQuestion()
        mutableStageState.value = TrainingStageUiState()
    }

    fun openStage(
        userId: String,
        stage: TrainingStage,
    ) {
        val course = mutableStageState.value.course ?: return
        if (!stage.isUnlocked || stage.totalParts == 0) return
        val page = restoredPages[CourseStageKey(course.id, stage.id)]?.coerceIn(1, stage.totalParts) ?: 1
        loadQuestion(userId, course, stage, page)
    }

    fun previousQuestion(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        if (state.isLoading || state.requestedPage <= 1) return
        stopPlayback()
        loadQuestion(userId, course, stage, state.requestedPage - 1)
    }

    fun nextQuestion(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        if (
            state.isLoading ||
            state.requestedPage >= stage.totalParts ||
            (stage.template in FRESH_RECORDING_PER_PAGE_TEMPLATES && !state.practice.hasRecorded)
        ) {
            return
        }
        stopPlayback()
        loadQuestion(userId, course, stage, state.requestedPage + 1)
    }

    fun retryQuestion(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        loadQuestion(userId, course, stage, state.requestedPage)
    }

    fun clearQuestion() {
        questionJob?.cancel()
        cancelActiveRecording()
        stopPlayback()
        mutableQuestionState.value = TrainingQuestionUiState()
    }

    fun reportTrainingPermissionDenied() {
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice =
                    mutableQuestionState.value.practice.copy(
                        message = TrainingPracticeMessage.PermissionDenied,
                    ),
            )
    }

    fun togglePracticePrompt() {
        val content = recordingPracticeContent() ?: return
        if (activePlayback.purpose == TrainingPlaybackPurpose.PracticePrompt) {
            stopPlayback()
            return
        }
        stopPlayback()
        startPracticePrompt(content)
    }

    fun playPracticeGuide() {
        val content = practiceGuideContent() ?: return
        if (mutableQuestionState.value.practice.isRecording || mutableQuestionState.value.practice.isAnalyzing) return
        val guideUrl = content.guideAudioUrl.takeIf(String::isNotBlank) ?: return
        stopPlayback()
        playAudio(guideUrl, TrainingPlaybackPurpose.PracticeGuide)
    }

    fun togglePracticeRecordingPlayback() {
        val state = mutableQuestionState.value
        val wav = activeWavFile ?: return
        if (
            (state.stage?.template !in LOCAL_RECORDING_PLAYBACK_TEMPLATES && !state.isStrength) ||
            !state.practice.hasRecorded ||
            state.practice.isRecording ||
            state.practice.isAnalyzing ||
            state.isCompleting
        ) {
            return
        }
        if (activePlayback.purpose == TrainingPlaybackPurpose.PracticeRecording) {
            stopPlayback()
            return
        }
        stopPlayback()
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice =
                    mutableQuestionState.value.practice.copy(
                        isRecordingPlaybackPlaying = true,
                        message = null,
                    ),
            )
        playSource(AudioSource.Local(wav), TrainingPlaybackPurpose.PracticeRecording)
    }

    fun startPracticeRecording() {
        val state = mutableQuestionState.value
        val template = state.stage?.template ?: return
        if (template !in RECORDING_PRACTICE_TEMPLATES || state.question == null) return
        if (!state.practice.isPromptCompleted && template != StageTemplate.WordLearning) {
            mutableQuestionState.value =
                state.copy(
                    practice = state.practice.copy(message = TrainingPracticeMessage.CompletePromptFirst),
                )
            return
        }
        if (state.practice.isRecording || state.practice.isAnalyzing || state.isCompleting) return
        stopPlayback()
        recordingJob?.cancel()
        processingJob?.cancel()
        recordingJob =
            viewModelScope.launch {
                discardActiveAudioFiles()
                val target =
                    when (
                        val created =
                            audioFileStore.createTemporary(
                                AudioFilePurpose.Recording,
                                AudioContainer.RawPcm,
                            )
                    ) {
                        is AudioFileResult.Failure -> {
                            updatePracticeFailure(created.error.toPracticeMessage())
                            return@launch
                        }
                        is AudioFileResult.Success -> created.file
                    }
                activeRawFile = target
                activeRecordingTemplate = template
                resetBreathDetection()
                val configuration =
                    if (template == StageTemplate.DurationTraining) {
                        DURATION_CAPTURE_CONFIGURATION
                    } else {
                        BREATH_CAPTURE_CONFIGURATION
                    }
                when (val result = audioCapture.start(target, configuration)) {
                    AudioOperationResult.Accepted -> {
                        mutableQuestionState.value =
                            mutableQuestionState.value.copy(
                                practice =
                                    mutableQuestionState.value.practice.copy(
                                        isRecording = true,
                                        inputLevelPercent = 0,
                                        breathTriggered = false,
                                        hasRecorded = false,
                                        isRecordingPlaybackPlaying = false,
                                        isAnalyzing = false,
                                        durationSeconds = null,
                                        strength = null,
                                        pitchHz = null,
                                        pitchFeedbackSeconds = null,
                                        detectedTone = null,
                                        isToneCorrect = null,
                                        message = null,
                                    ),
                            )
                        if (template == StageTemplate.BreathTraining) armBreathDetection(target)
                    }
                    is AudioOperationResult.Failure -> {
                        updatePracticeFailure(result.error.toPracticeMessage())
                    }
                    is AudioOperationResult.RecordingReady -> processRecording(result.recording)
                }
            }
    }

    fun stopPracticeRecording() {
        if (!mutableQuestionState.value.practice.isRecording) return
        resetBreathDetection()
        recordingJob?.cancel()
        recordingJob =
            viewModelScope.launch {
                when (val result = audioCapture.stop()) {
                    is AudioOperationResult.RecordingReady -> processRecording(result.recording)
                    is AudioOperationResult.Failure -> updatePracticeFailure(result.error.toPracticeMessage())
                    AudioOperationResult.Accepted -> Unit
                }
            }
    }

    fun playAuditoryChoice(audioUrl: String) {
        val content = auditoryDiscriminationContent() ?: return
        if (content.options.none { it.audioUrl == audioUrl } || audioUrl.isBlank()) return
        playbackQueue.clear()
        sequencePlayback = false
        mutablePlaybackState.value = mutablePlaybackState.value.copy(isSequence = false)
        playAudio(audioUrl, TrainingPlaybackPurpose.Choice)
    }

    fun toggleAuditorySequence() {
        val content = auditoryDiscriminationContent() ?: return
        if (sequencePlayback) {
            stopPlayback()
            return
        }
        val urls = content.options.map { it.audioUrl }.filter(String::isNotBlank)
        if (urls.size != content.options.size || urls.isEmpty()) return
        playbackQueue.clear()
        playbackQueue.addAll(urls.drop(1))
        sequencePlayback = true
        mutablePlaybackState.value =
            TrainingPlaybackUiState(activeUrl = urls.first(), isActive = true, isSequence = true, isPreparing = true)
        playAudio(urls.first(), TrainingPlaybackPurpose.Sequence)
    }

    fun toggleAuditoryIdentificationPrompt() {
        val content = auditoryIdentificationContent() ?: return
        if (activePlayback.purpose == TrainingPlaybackPurpose.IdentificationPrompt) {
            stopPlayback()
            return
        }
        stopPlayback()
        mutableQuestionState.value =
            mutableQuestionState.value.copy(identification = TrainingIdentificationUiState(isPromptPlaying = true))
        playAudio(content.promptAudioUrl, TrainingPlaybackPurpose.IdentificationPrompt)
    }

    fun chooseAuditoryIdentification(optionId: Int) {
        val content = auditoryIdentificationContent() ?: return
        val interaction = mutableQuestionState.value.identification
        if (!interaction.isSelectionEnabled || activePlayback != ActiveTrainingPlayback.None) return
        val option = content.options.singleOrNull { it.id == optionId } ?: return
        val isCorrect = option.isCorrect ?: return
        val feedback = content.feedback ?: return
        val feedbackMedia = if (isCorrect) feedback.success else feedback.failed
        val successMedia = feedback.success.takeIf { isCorrect }
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                identification =
                    TrainingIdentificationUiState(
                        selectedOptionId = option.id,
                        successFeedbackVideoUrl = successMedia?.imageUrl,
                        successFeedbackPosterUrl = successMedia?.posterUrl,
                    ),
            )
        playAudio(
            option.audioUrl,
            TrainingPlaybackPurpose.IdentificationChoice,
            nextUrl = feedbackMedia.audioUrl,
        )
    }

    fun completeAuditoryChoice(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        val question = state.question ?: return
        val catalog = mutableStageState.value.catalog ?: return
        if (
            state.isLoading ||
            state.isCompleting ||
            stage.template !in AUDITORY_CHOICE_TEMPLATES ||
            question.page != stage.totalParts
        ) {
            return
        }
        stopPlayback()
        mutableQuestionState.value = state.copy(isCompleting = true, message = null)
        questionJob?.cancel()
        questionJob =
            viewModelScope.launch {
                when (
                    val result =
                        repository.completeAuditoryChoice(
                            userId,
                            course,
                            catalog,
                            stage,
                            question,
                        )
                ) {
                    TrainingCompletionResult.Success -> {
                        restoredPages.remove(CourseStageKey(course.id, stage.id))
                        mutableQuestionState.value = TrainingQuestionUiState()
                        loadStages(userId, course, force = true)
                    }
                    TrainingCompletionResult.InvalidRequest,
                    TrainingCompletionResult.InvalidResponse,
                    -> mutableQuestionState.value = state.copy(message = TrainingMessage.CompletionFailed)
                    is TrainingCompletionResult.Failure ->
                        mutableQuestionState.value = state.copy(message = result.error.toTrainingMessage())
                }
            }
    }

    fun completePracticeTraining(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        val question = state.question ?: return
        val catalog = mutableStageState.value.catalog ?: return
        if (
            state.isLoading ||
            state.isCompleting ||
            state.practice.isRecording ||
            state.practice.isAnalyzing ||
            stage.template !in RECORDING_PRACTICE_TEMPLATES ||
            ((stage.template in RECORDING_REQUIRED_TEMPLATES || state.isStrength) && !state.practice.hasRecorded) ||
            (
                stage.template == StageTemplate.ToneTraining &&
                    (!state.practice.hasRecorded || activeRawFile == null || activePlpFile == null)
            ) ||
            question.page != stage.totalParts
        ) {
            return
        }
        stopPlayback()
        val stoppedState = mutableQuestionState.value
        mutableQuestionState.value = stoppedState.copy(isCompleting = true, message = null)
        questionJob?.cancel()
        questionJob =
            viewModelScope.launch {
                when (
                    val result =
                        when (stage.template) {
                            StageTemplate.BreathTraining ->
                                repository.completeBreathTraining(userId, course, catalog, stage, question)
                            StageTemplate.DurationTraining ->
                                repository.completeDurationTraining(userId, course, catalog, stage, question)
                            StageTemplate.PitchControl ->
                                repository.completePitchControlTraining(userId, course, catalog, stage, question)
                            StageTemplate.NewBreathOneTraining ->
                                repository.completeNewBreathOneTraining(userId, course, catalog, stage, question)
                            StageTemplate.NewBreathTwoTraining ->
                                repository.completeNewBreathTwoTraining(userId, course, catalog, stage, question)
                            StageTemplate.PronounceTraining ->
                                repository.completePronounceTraining(userId, course, catalog, stage, question)
                            StageTemplate.SyllablePronunciation ->
                                repository.completeSyllablePronunciationTraining(
                                    userId,
                                    course,
                                    catalog,
                                    stage,
                                    question,
                                )
                            StageTemplate.WordLearning ->
                                repository.completeWordLearning(userId, course, catalog, stage, question)
                            StageTemplate.ToneTraining ->
                                repository.completeToneTraining(
                                    userId,
                                    course,
                                    catalog,
                                    stage,
                                    question,
                                    requireNotNull(activeRawFile),
                                    requireNotNull(activePlpFile),
                                )
                            else -> TrainingCompletionResult.InvalidRequest
                        }
                ) {
                    TrainingCompletionResult.Success -> {
                        restoredPages.remove(CourseStageKey(course.id, stage.id))
                        discardActiveAudioFiles()
                        activeRecordingTemplate = null
                        resetBreathDetection()
                        mutableQuestionState.value = TrainingQuestionUiState()
                        loadStages(userId, course, force = true)
                    }
                    TrainingCompletionResult.InvalidRequest,
                    TrainingCompletionResult.InvalidResponse,
                    -> mutableQuestionState.value = stoppedState.copy(message = TrainingMessage.CompletionFailed)
                    is TrainingCompletionResult.Failure ->
                        mutableQuestionState.value = stoppedState.copy(message = result.error.toTrainingMessage())
                }
            }
    }

    private fun auditoryDiscriminationContent(): TrainingQuestionContent.Choice? {
        val state = mutableQuestionState.value
        if (state.stage?.template != StageTemplate.AuditoryDiscrimination || state.isLoading) return null
        return state.question?.content as? TrainingQuestionContent.Choice
    }

    private fun auditoryIdentificationContent(): TrainingQuestionContent.Choice? {
        val state = mutableQuestionState.value
        if (state.stage?.template != StageTemplate.AuditoryIdentification || state.isLoading) return null
        return (state.question?.content as? TrainingQuestionContent.Choice)
            ?.takeIf { it.promptAudioUrl.isNotBlank() && it.feedback != null }
    }

    private fun recordingPracticeContent(): TrainingQuestionContent.Guided? {
        val state = mutableQuestionState.value
        if (state.stage?.template !in RECORDING_PRACTICE_TEMPLATES || state.isLoading) return null
        return state.question?.content as? TrainingQuestionContent.Guided
    }

    private fun practiceGuideContent(): TrainingQuestionContent.Guided? {
        val state = mutableQuestionState.value
        if (
            state.stage?.template != StageTemplate.DurationTraining &&
            state.stage?.template != StageTemplate.PitchControl &&
            state.stage?.template != StageTemplate.ToneTraining ||
            state.isLoading
        ) {
            return null
        }
        return state.question?.content as? TrainingQuestionContent.Guided
    }

    private fun playAudio(
        url: String,
        purpose: TrainingPlaybackPurpose,
        nextUrl: String? = null,
    ) = playSource(
        AudioSource.Remote(url),
        purpose,
        nextSource = nextUrl?.takeIf(String::isNotBlank)?.let(AudioSource::Remote),
    )

    private fun playSource(
        source: AudioSource,
        purpose: TrainingPlaybackPurpose,
        nextSource: AudioSource? = null,
    ) {
        activePlayback = ActiveTrainingPlayback(source, purpose, nextSource)
        playbackJob?.cancel()
        playbackJob =
            viewModelScope.launch {
                if (audioPlayback.play(source) is AudioOperationResult.Failure && activePlayback.source == source) {
                    handlePlaybackFailure(activePlayback)
                }
            }
    }

    private fun handlePlaybackFinished(playback: ActiveTrainingPlayback) {
        activePlayback = ActiveTrainingPlayback.None
        when (playback.purpose) {
            TrainingPlaybackPurpose.Sequence -> playNextQueuedAudio()
            TrainingPlaybackPurpose.IdentificationPrompt ->
                mutableQuestionState.value =
                    mutableQuestionState.value.copy(
                        identification = TrainingIdentificationUiState(isSelectionEnabled = true),
                    )
            TrainingPlaybackPurpose.IdentificationChoice -> {
                val feedbackSource = playback.nextSource
                if (feedbackSource == null) {
                    enableIdentificationSelection()
                } else {
                    playSource(feedbackSource, TrainingPlaybackPurpose.IdentificationFeedback)
                }
            }
            TrainingPlaybackPurpose.IdentificationFeedback -> enableIdentificationSelection()
            TrainingPlaybackPurpose.PracticePrompt ->
                mutableQuestionState.value =
                    mutableQuestionState.value.copy(
                        practice =
                            mutableQuestionState.value.practice.copy(
                                isPromptPlaying = false,
                                isPromptCompleted = true,
                                message = null,
                            ),
                    )
            TrainingPlaybackPurpose.PracticeGuide -> Unit
            TrainingPlaybackPurpose.PracticeFeedback -> Unit
            TrainingPlaybackPurpose.PracticeRecording ->
                mutableQuestionState.value =
                    mutableQuestionState.value.copy(
                        practice =
                            mutableQuestionState.value.practice.copy(
                                isRecordingPlaybackPlaying = false,
                                message = null,
                            ),
                    )
            TrainingPlaybackPurpose.Choice,
            TrainingPlaybackPurpose.None,
            -> Unit
        }
    }

    private fun handlePlaybackFailure(playback: ActiveTrainingPlayback) {
        playbackQueue.clear()
        sequencePlayback = false
        activePlayback = ActiveTrainingPlayback.None
        when (playback.purpose) {
            TrainingPlaybackPurpose.IdentificationPrompt ->
                mutableQuestionState.value =
                    mutableQuestionState.value.copy(identification = TrainingIdentificationUiState())
            TrainingPlaybackPurpose.IdentificationChoice,
            TrainingPlaybackPurpose.IdentificationFeedback,
            -> enableIdentificationSelection()
            TrainingPlaybackPurpose.PracticePrompt ->
                mutableQuestionState.value =
                    mutableQuestionState.value.copy(
                        practice =
                            mutableQuestionState.value.practice.copy(
                                isPromptPlaying = false,
                                message = TrainingPracticeMessage.PromptPlaybackFailed,
                            ),
                    )
            TrainingPlaybackPurpose.PracticeGuide -> Unit
            TrainingPlaybackPurpose.PracticeFeedback -> Unit
            TrainingPlaybackPurpose.PracticeRecording ->
                mutableQuestionState.value =
                    mutableQuestionState.value.copy(
                        practice =
                            mutableQuestionState.value.practice.copy(
                                isRecordingPlaybackPlaying = false,
                                message = TrainingPracticeMessage.RecordingPlaybackFailed,
                            ),
                    )
            TrainingPlaybackPurpose.Choice,
            TrainingPlaybackPurpose.Sequence,
            TrainingPlaybackPurpose.None,
            -> Unit
        }
    }

    private fun playNextQueuedAudio() {
        val next = playbackQueue.removeFirstOrNull()
        if (next == null) {
            sequencePlayback = false
            mutablePlaybackState.value = TrainingPlaybackUiState()
        } else {
            playAudio(next, TrainingPlaybackPurpose.Sequence)
        }
    }

    private fun enableIdentificationSelection() {
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                identification = mutableQuestionState.value.identification.copy(isSelectionEnabled = true),
            )
    }

    private fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        val playback = activePlayback
        playbackQueue.clear()
        sequencePlayback = false
        activePlayback = ActiveTrainingPlayback.None
        if (playback.purpose == TrainingPlaybackPurpose.IdentificationPrompt) {
            mutableQuestionState.value =
                mutableQuestionState.value.copy(identification = TrainingIdentificationUiState())
        } else if (
            playback.purpose == TrainingPlaybackPurpose.IdentificationChoice ||
            playback.purpose == TrainingPlaybackPurpose.IdentificationFeedback
        ) {
            enableIdentificationSelection()
        } else if (playback.purpose == TrainingPlaybackPurpose.PracticePrompt) {
            mutableQuestionState.value =
                mutableQuestionState.value.copy(
                    practice = mutableQuestionState.value.practice.copy(isPromptPlaying = false),
                )
        } else if (playback.purpose == TrainingPlaybackPurpose.PracticeRecording) {
            mutableQuestionState.value =
                mutableQuestionState.value.copy(
                    practice =
                        mutableQuestionState.value.practice.copy(
                            isRecordingPlaybackPlaying = false,
                        ),
                )
        }
        mutablePlaybackState.value = TrainingPlaybackUiState()
        viewModelScope.launch { audioPlayback.stop() }
    }

    private fun loadQuestion(
        userId: String,
        course: TrainingCourse,
        stage: TrainingStage,
        page: Int,
    ) {
        if (page !in 1..stage.totalParts) return
        questionJob?.cancel()
        cancelActiveRecording()
        mutableQuestionState.value =
            TrainingQuestionUiState(course = course, stage = stage, requestedPage = page, isLoading = true)
        questionJob =
            viewModelScope.launch {
                val nextState =
                    when (val result = repository.getQuestion(userId, course, stage, page)) {
                        is TrainingQuestionResult.Success -> {
                            restoredPages[CourseStageKey(course.id, stage.id)] = page
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                question = result.question,
                                practice =
                                    TrainingPracticeUiState(
                                        isPromptCompleted = result.question.content is TrainingQuestionContent.Spoken,
                                    ),
                            )
                        }
                        TrainingQuestionResult.Empty ->
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                isEmpty = true,
                            )
                        TrainingQuestionResult.InvalidResponse ->
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                message = TrainingMessage.InvalidResponse,
                            )
                        is TrainingQuestionResult.Failure ->
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                message = result.error.toTrainingMessage(),
                            )
                    }
                mutableQuestionState.value = nextState
                val question = nextState.question
                if (stage.template == StageTemplate.AuditoryDiscrimination) {
                    val choice = question?.content as? TrainingQuestionContent.Choice
                    val first = choice?.options?.firstOrNull()?.audioUrl
                    if (!first.isNullOrBlank()) audioPlayback.preload(AudioSource.Remote(first))
                }
                if (
                    stage.template in RECORDING_PRACTICE_TEMPLATES &&
                    stage.template != StageTemplate.WordLearning &&
                    question?.content is TrainingQuestionContent.Guided
                ) {
                    startPracticePrompt(question.content)
                }
            }
    }

    private fun startPracticePrompt(content: TrainingQuestionContent.Guided) {
        if (content.exampleAudioUrl.isBlank()) {
            mutableQuestionState.value =
                mutableQuestionState.value.copy(
                    practice = TrainingPracticeUiState(isPromptCompleted = true),
                )
            return
        }
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice = TrainingPracticeUiState(isPromptPlaying = true),
            )
        playAudio(content.exampleAudioUrl, TrainingPlaybackPurpose.PracticePrompt)
    }

    private fun processRecording(recording: AudioRecording) {
        if (recording.file != activeRawFile) return
        val template = activeRecordingTemplate ?: return
        processingJob?.cancel()
        processingJob =
            viewModelScope.launch {
                when (template) {
                    StageTemplate.BreathTraining -> completeBreathRecording(recording)
                    StageTemplate.DurationTraining ->
                        if (mutableQuestionState.value.isStrength) {
                            analyzeLocalPlaybackRecording(recording, measureStrength = true)
                        } else {
                            analyzeDurationRecording(recording)
                        }
                    StageTemplate.PitchControl -> analyzePitchRecording(recording)
                    StageTemplate.ToneTraining -> analyzeToneRecording(recording)
                    StageTemplate.NewBreathOneTraining,
                    StageTemplate.NewBreathTwoTraining,
                    StageTemplate.PronounceTraining,
                    StageTemplate.SyllablePronunciation,
                    StageTemplate.WordLearning,
                    -> analyzeLocalPlaybackRecording(recording)
                    else -> updatePracticeFailure(TrainingPracticeMessage.RecordingUnavailable)
                }
            }
    }

    private suspend fun completeBreathRecording(recording: AudioRecording) {
        if (recording.file != activeRawFile) return
        activeRawFile = null
        activeRecordingTemplate = null
        audioFileStore.delete(recording.file)
        resetBreathDetection()
        val state = mutableQuestionState.value
        mutableQuestionState.value =
            state.copy(
                practice =
                    state.practice.copy(
                        isRecording = false,
                        inputLevelPercent = 0,
                        hasRecorded = true,
                        message = null,
                    ),
            )
    }

    private suspend fun analyzeDurationRecording(recording: AudioRecording) {
        if (recording.file != activeRawFile) return
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice =
                    mutableQuestionState.value.practice.copy(
                        isRecording = false,
                        inputLevelPercent = 0,
                        isAnalyzing = true,
                        message = null,
                    ),
            )
        val wav =
            when (val prepared = wavPreparer.prepare(recording)) {
                is AudioFileResult.Failure -> {
                    updatePracticeFailure(prepared.error.toPracticeMessage())
                    return
                }
                is AudioFileResult.Success -> prepared.file
            }
        activeWavFile = wav
        audioFileStore.delete(recording.file)
        activeRawFile = null
        when (val result = voiceAnalyzer.detectDuration(wav)) {
            is VoiceAnalysisResult.Failure -> updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
            is VoiceAnalysisResult.Success -> {
                audioFileStore.delete(wav)
                activeWavFile = null
                activeRecordingTemplate = null
                val feedbackSeconds =
                    if (result.value.value > 0.0) {
                        result.value.value.coerceIn(MIN_DURATION_FEEDBACK_SECONDS, MAX_DURATION_RECORDING_SECONDS)
                    } else {
                        DEFAULT_DURATION_FEEDBACK_SECONDS
                    }
                val state = mutableQuestionState.value
                mutableQuestionState.value =
                    state.copy(
                        practice =
                            state.practice.copy(
                                isAnalyzing = false,
                                hasRecorded = true,
                                durationSeconds = feedbackSeconds,
                                durationFeedbackSequence = state.practice.durationFeedbackSequence + 1,
                                message = null,
                            ),
                    )
            }
        }
    }

    private suspend fun analyzeLocalPlaybackRecording(
        recording: AudioRecording,
        measureStrength: Boolean = false,
    ) {
        if (recording.file != activeRawFile) return
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice =
                    mutableQuestionState.value.practice.copy(
                        isRecording = false,
                        inputLevelPercent = 0,
                        isAnalyzing = true,
                        message = null,
                    ),
            )
        val wav =
            when (val prepared = wavPreparer.prepare(recording)) {
                is AudioFileResult.Failure -> {
                    updatePracticeFailure(prepared.error.toPracticeMessage())
                    return
                }
                is AudioFileResult.Success -> prepared.file
            }
        activeWavFile = wav
        audioFileStore.delete(recording.file)
        activeRawFile = null
        when (val result = voiceAnalyzer.detectSilence(wav)) {
            is VoiceAnalysisResult.Failure -> updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
            is VoiceAnalysisResult.Success -> {
                if (!result.value.voiceDetected) {
                    updatePracticeFailure(TrainingPracticeMessage.SilenceDetected)
                    return
                }
                val strength =
                    if (measureStrength) {
                        when (val reading = voiceAnalyzer.detectStrength(wav)) {
                            is VoiceAnalysisResult.Failure -> {
                                updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
                                return
                            }
                            is VoiceAnalysisResult.Success -> reading.value.value
                        }
                    } else {
                        null
                    }
                activeRecordingTemplate = null
                val state = mutableQuestionState.value
                mutableQuestionState.value =
                    state.copy(
                        practice =
                            state.practice.copy(
                                isAnalyzing = false,
                                hasRecorded = true,
                                strength = strength,
                                isRecordingPlaybackPlaying = false,
                                message = null,
                            ),
                    )
            }
        }
    }

    private suspend fun analyzePitchRecording(recording: AudioRecording) {
        if (recording.file != activeRawFile) return
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice =
                    mutableQuestionState.value.practice.copy(
                        isRecording = false,
                        inputLevelPercent = 0,
                        isAnalyzing = true,
                        message = null,
                    ),
            )
        val wav =
            when (val prepared = wavPreparer.prepare(recording)) {
                is AudioFileResult.Failure -> {
                    updatePracticeFailure(prepared.error.toPracticeMessage())
                    return
                }
                is AudioFileResult.Success -> prepared.file
            }
        activeWavFile = wav
        audioFileStore.delete(recording.file)
        activeRawFile = null
        when (val result = voiceAnalyzer.detectPitch(wav)) {
            is VoiceAnalysisResult.Failure -> updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
            is VoiceAnalysisResult.Success -> {
                audioFileStore.delete(wav)
                activeWavFile = null
                activeRecordingTemplate = null
                val pitch = result.value.value
                val feedbackSeconds =
                    ((pitch - PITCH_ANIMATION_BASE_HZ) / PITCH_ANIMATION_HZ_PER_SECOND)
                        .coerceAtLeast(MIN_PITCH_FEEDBACK_SECONDS)
                val state = mutableQuestionState.value
                mutableQuestionState.value =
                    state.copy(
                        practice =
                            state.practice.copy(
                                isAnalyzing = false,
                                hasRecorded = true,
                                pitchHz = pitch,
                                pitchFeedbackSeconds = feedbackSeconds,
                                pitchFeedbackSequence = state.practice.pitchFeedbackSequence + 1,
                                message = null,
                            ),
                    )
            }
        }
    }

    private suspend fun analyzeToneRecording(recording: AudioRecording) {
        if (recording.file != activeRawFile) return
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice =
                    mutableQuestionState.value.practice.copy(
                        isRecording = false,
                        inputLevelPercent = 0,
                        isAnalyzing = true,
                        message = null,
                    ),
            )
        val wav =
            when (val prepared = wavPreparer.prepare(recording)) {
                is AudioFileResult.Failure -> {
                    updatePracticeFailure(prepared.error.toPracticeMessage())
                    return
                }
                is AudioFileResult.Success -> prepared.file
            }
        activeWavFile = wav
        when (val silence = voiceAnalyzer.detectSilence(wav)) {
            is VoiceAnalysisResult.Failure -> {
                updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
                return
            }
            is VoiceAnalysisResult.Success ->
                if (!silence.value.voiceDetected) {
                    updatePracticeFailure(TrainingPracticeMessage.SilenceDetected)
                    return
                }
        }
        val detectedTone =
            when (val result = voiceAnalyzer.detectTone(wav)) {
                is VoiceAnalysisResult.Failure -> {
                    updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
                    return
                }
                is VoiceAnalysisResult.Success -> result.value.value
            }
        val plp =
            when (val result = plpExtractor.extract(wav)) {
                is PlpExtractionResult.Failure -> {
                    updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
                    return
                }
                is PlpExtractionResult.Success -> result.file
            }
        activePlpFile = plp
        audioFileStore.delete(wav)
        activeWavFile = null
        activeRecordingTemplate = null
        val state = mutableQuestionState.value
        val question =
            state.question ?: run {
                updatePracticeFailure(TrainingPracticeMessage.AnalysisFailed)
                return
            }
        val isCorrect = detectedTone == question.page
        mutableQuestionState.value =
            state.copy(
                practice =
                    state.practice.copy(
                        isAnalyzing = false,
                        hasRecorded = true,
                        detectedTone = detectedTone,
                        isToneCorrect = isCorrect,
                        toneFeedbackSequence = state.practice.toneFeedbackSequence + 1,
                        message = null,
                    ),
            )
        val content = question.content as? TrainingQuestionContent.Guided ?: return
        val feedbackUrl = if (isCorrect) content.successAudioUrl else content.failedAudioUrl
        if (feedbackUrl.isNotBlank()) playAudio(feedbackUrl, TrainingPlaybackPurpose.PracticeFeedback)
    }

    private suspend fun updatePracticeFailure(message: TrainingPracticeMessage) {
        discardActiveAudioFiles()
        resetBreathDetection()
        activeRecordingTemplate = null
        mutableQuestionState.value =
            mutableQuestionState.value.copy(
                practice =
                    mutableQuestionState.value.practice.copy(
                        isRecording = false,
                        inputLevelPercent = 0,
                        isAnalyzing = false,
                        hasRecorded = false,
                        isRecordingPlaybackPlaying = false,
                        durationSeconds = null,
                        strength = null,
                        pitchHz = null,
                        pitchFeedbackSeconds = null,
                        detectedTone = null,
                        isToneCorrect = null,
                        message = message,
                    ),
            )
    }

    private fun cancelActiveRecording() {
        val rawFile = activeRawFile
        val wavFile = activeWavFile
        val plpFile = activePlpFile
        val wasRecording = mutableQuestionState.value.practice.isRecording
        activeRawFile = null
        activeWavFile = null
        activePlpFile = null
        activeRecordingTemplate = null
        resetBreathDetection()
        recordingJob?.cancel()
        processingJob?.cancel()
        recordingJob =
            viewModelScope.launch {
                if (wasRecording) audioCapture.cancel()
                rawFile?.let { audioFileStore.delete(it) }
                wavFile?.let { audioFileStore.delete(it) }
                plpFile?.let { plpExtractor.delete(it) }
            }
    }

    private suspend fun discardActiveAudioFiles() {
        activeRawFile?.let { audioFileStore.delete(it) }
        activeWavFile?.let { audioFileStore.delete(it) }
        activePlpFile?.let { plpExtractor.delete(it) }
        activeRawFile = null
        activeWavFile = null
        activePlpFile = null
    }

    private fun armBreathDetection(target: AudioFile) {
        breathArmingJob?.cancel()
        breathDetectionArmed = false
        breathArmingJob =
            viewModelScope.launch {
                delay(BREATH_DETECTION_ARM_DELAY_MILLIS)
                val state = mutableQuestionState.value
                if (
                    activeRawFile == target &&
                    activeRecordingTemplate == StageTemplate.BreathTraining &&
                    state.practice.isRecording
                ) {
                    recentInputLevels.clear()
                    breathDetectionArmed = true
                }
            }
    }

    private fun resetBreathDetection() {
        breathArmingJob?.cancel()
        breathArmingJob = null
        breathDetectionArmed = false
        recentInputLevels.clear()
    }

    companion object {
        private val AUDITORY_CHOICE_TEMPLATES =
            setOf(
                StageTemplate.AuditoryDiscrimination,
                StageTemplate.AuditoryIdentification,
            )
        private val RECORDING_PRACTICE_TEMPLATES =
            setOf(
                StageTemplate.BreathTraining,
                StageTemplate.DurationTraining,
                StageTemplate.PitchControl,
                StageTemplate.NewBreathOneTraining,
                StageTemplate.NewBreathTwoTraining,
                StageTemplate.PronounceTraining,
                StageTemplate.SyllablePronunciation,
                StageTemplate.ToneTraining,
                StageTemplate.WordLearning,
            )
        private val NEW_BREATH_TEMPLATES =
            setOf(
                StageTemplate.NewBreathOneTraining,
                StageTemplate.NewBreathTwoTraining,
            )
        private val LOCAL_RECORDING_PLAYBACK_TEMPLATES =
            NEW_BREATH_TEMPLATES +
                StageTemplate.PronounceTraining +
                StageTemplate.SyllablePronunciation +
                StageTemplate.WordLearning
        private val FRESH_RECORDING_PER_PAGE_TEMPLATES =
            setOf(
                StageTemplate.NewBreathTwoTraining,
                StageTemplate.PronounceTraining,
                StageTemplate.SyllablePronunciation,
                StageTemplate.ToneTraining,
                StageTemplate.WordLearning,
            )
        private val RECORDING_REQUIRED_TEMPLATES =
            LOCAL_RECORDING_PLAYBACK_TEMPLATES + StageTemplate.PitchControl + StageTemplate.ToneTraining

        fun factory(
            repository: TrainingRepository,
            audioPlayback: AudioPlayback,
            audioCapture: LeveledAudioCapture,
            audioFileStore: AudioFileStore,
            wavPreparer: WavUploadPreparer,
            voiceAnalyzer: VoiceAnalyzer,
            plpExtractor: PlpExtractor,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TrainingViewModel(
                        repository,
                        audioPlayback,
                        audioCapture,
                        audioFileStore,
                        wavPreparer,
                        voiceAnalyzer,
                        plpExtractor,
                    ) as T
            }
    }
}

private enum class TrainingPlaybackPurpose {
    None,
    Choice,
    Sequence,
    IdentificationPrompt,
    IdentificationChoice,
    IdentificationFeedback,
    PracticePrompt,
    PracticeGuide,
    PracticeFeedback,
    PracticeRecording,
}

private val TrainingQuestionUiState.isStrength: Boolean
    get() = (question?.content as? TrainingQuestionContent.Spoken)?.exercise == SpokenExercise.Strength

private data class CourseStageKey(
    val courseId: Int,
    val stageId: Int,
)

private data class ActiveTrainingPlayback(
    val source: AudioSource? = null,
    val purpose: TrainingPlaybackPurpose = TrainingPlaybackPurpose.None,
    val nextSource: AudioSource? = null,
) {
    companion object {
        val None = ActiveTrainingPlayback()
    }
}

private fun AudioPlaybackState.sourceOrNull(): AudioSource? =
    when (this) {
        AudioPlaybackState.Idle, is AudioPlaybackState.Preloading -> null
        is AudioPlaybackState.Preparing -> source
        is AudioPlaybackState.Playing -> source
        is AudioPlaybackState.Paused -> source
        is AudioPlaybackState.Failed -> source
    }

private fun AppError.toTrainingMessage(): TrainingMessage =
    when (this) {
        AppError.Offline -> TrainingMessage.Offline
        AppError.Timeout -> TrainingMessage.Timeout
        AppError.InvalidResponse -> TrainingMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> TrainingMessage.Unexpected
    }

private fun AudioError.toPracticeMessage(): TrainingPracticeMessage =
    when (this) {
        AudioError.PermissionDenied -> TrainingPracticeMessage.PermissionDenied
        AudioError.Busy -> TrainingPracticeMessage.RecordingBusy
        AudioError.FileIo -> TrainingPracticeMessage.FileError
        AudioError.Interrupted,
        AudioError.InputDeviceChanged,
        AudioError.AppBackgrounded,
        -> TrainingPracticeMessage.RecordingInterrupted
        AudioError.InvalidConfiguration,
        AudioError.DeviceUnavailable,
        AudioError.AudioFocusDenied,
        AudioError.Network,
        AudioError.UnsupportedFormat,
        AudioError.InvalidState,
        AudioError.Unknown,
        -> TrainingPracticeMessage.RecordingUnavailable
    }

private val BREATH_CAPTURE_CONFIGURATION =
    AudioCaptureConfiguration(
        format = PcmAudioFormat.SpeechAnalysis,
        container = AudioContainer.RawPcm,
        bufferSizeBytes = 3_200,
        maxDurationMillis = 10_000,
    )

private val DURATION_CAPTURE_CONFIGURATION =
    AudioCaptureConfiguration(
        format = PcmAudioFormat.SpeechAnalysis,
        container = AudioContainer.RawPcm,
        bufferSizeBytes = 3_200,
        maxDurationMillis = 5_000,
    )

private const val BREATH_LEVEL_WINDOW_SIZE = 5
private const val BREATH_LEVEL_MIN_SAMPLES = 3
private const val BREATH_TRIGGER_LEVEL = 45.0
private const val BREATH_DETECTION_ARM_DELAY_MILLIS = 1_500L
private const val MIN_DURATION_FEEDBACK_SECONDS = 0.5
private const val DEFAULT_DURATION_FEEDBACK_SECONDS = 2.0
private const val MAX_DURATION_RECORDING_SECONDS = 5.0
private const val PITCH_ANIMATION_BASE_HZ = 200.0
private const val PITCH_ANIMATION_HZ_PER_SECOND = 18.18
private const val MIN_PITCH_FEEDBACK_SECONDS = 0.5
