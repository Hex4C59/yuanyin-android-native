package com.yuanyin.children.evaluation.ui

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
import com.yuanyin.children.evaluation.data.CognitiveQuestionsResult
import com.yuanyin.children.evaluation.data.EvaluationCatalogResult
import com.yuanyin.children.evaluation.data.EvaluationExerciseResult
import com.yuanyin.children.evaluation.data.EvaluationRepository
import com.yuanyin.children.evaluation.data.EvaluationSubmissionResult
import com.yuanyin.children.evaluation.data.EvaluationUploadFile
import com.yuanyin.children.evaluation.data.EvaluationUploadFormat
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationExercise
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class EvaluationCatalogUiState(
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val templates: List<EvaluationTemplate> = emptyList(),
    val cognitiveGroups: List<CognitiveGroup> = emptyList(),
    val message: EvaluationMessage? = null,
)

data class EvaluationStageUiState(
    val template: EvaluationTemplate? = null,
    val isLoading: Boolean = false,
    val exercise: EvaluationExercise? = null,
    val isRecording: Boolean = false,
    val inputLevelPercent: Int = 0,
    val isProcessing: Boolean = false,
    val isSubmitting: Boolean = false,
    val score: Float? = null,
    val feedbackAnimationDurationMillis: Long? = null,
    val feedbackAnimationSpeed: Float = 1f,
    val feedbackAnimationSequence: Int = 0,
    val isCompleted: Boolean = false,
    val canRetrySubmission: Boolean = false,
    val message: EvaluationMessage? = null,
)

data class CognitiveUiState(
    val group: CognitiveGroup? = null,
    val isLoading: Boolean = false,
    val questionSet: CognitiveQuestionSet? = null,
    val currentIndex: Int = 0,
    val activeAudioUrl: String? = null,
    val isAudioActive: Boolean = false,
    val message: EvaluationMessage? = null,
) {
    val currentQuestion: CognitiveQuestion?
        get() = questionSet?.questions?.getOrNull(currentIndex)
}

enum class EvaluationMessage {
    Offline,
    Timeout,
    InvalidResponse,
    AudioPlaybackFailed,
    PermissionDenied,
    RecordingUnavailable,
    RecordingInterrupted,
    RecordingTooShort,
    AnalysisFailed,
    SubmissionFailed,
    Unexpected,
}

class EvaluationViewModel(
    private val repository: EvaluationRepository,
    private val audioPlayback: AudioPlayback,
    private val audioCapture: LeveledAudioCapture,
    private val audioFileStore: AudioFileStore,
    private val wavUploadPreparer: WavUploadPreparer,
    private val voiceAnalyzer: VoiceAnalyzer,
    private val plpExtractor: PlpExtractor,
) : SessionScopedViewModel() {
    private val mutableCatalogState = MutableStateFlow(EvaluationCatalogUiState())
    private val mutableStageState = MutableStateFlow(EvaluationStageUiState())
    private val mutableCognitiveState = MutableStateFlow(CognitiveUiState())
    private var loadedCatalogKey: Pair<String, UserMode>? = null
    private var catalogJob: Job? = null
    private var stageJob: Job? = null
    private var cognitiveJob: Job? = null
    private var recordingJob: Job? = null
    private var processingJob: Job? = null
    private var submissionJob: Job? = null
    private var activeRawFile: AudioFile? = null
    private var activeWavFile: AudioFile? = null
    private var activePlpFile: PlpFeatureFile? = null
    private var pendingUpload: EvaluationUploadFile? = null
    private var pendingScore: Float? = null
    private var currentUserId: String? = null

    val catalogState: StateFlow<EvaluationCatalogUiState> = mutableCatalogState.asStateFlow()
    val stageState: StateFlow<EvaluationStageUiState> = mutableStageState.asStateFlow()
    val cognitiveState: StateFlow<CognitiveUiState> = mutableCognitiveState.asStateFlow()

    init {
        viewModelScope.launch {
            audioPlayback.state.collect { playbackState ->
                val source = playbackState.sourceOrNull() as? AudioSource.Remote
                mutableCognitiveState.value =
                    mutableCognitiveState.value.copy(
                        activeAudioUrl = source?.url,
                        isAudioActive =
                            playbackState is AudioPlaybackState.Preparing ||
                                playbackState is AudioPlaybackState.Playing ||
                                playbackState is AudioPlaybackState.Paused,
                        message =
                            if (playbackState is AudioPlaybackState.Failed && source?.url in currentAudioUrls()) {
                                EvaluationMessage.AudioPlaybackFailed
                            } else {
                                mutableCognitiveState.value.message
                            },
                    )
            }
        }
        viewModelScope.launch {
            audioCapture.inputLevelPercent.collect { level ->
                if (mutableStageState.value.isRecording) {
                    mutableStageState.value = mutableStageState.value.copy(inputLevelPercent = level)
                }
            }
        }
        viewModelScope.launch {
            audioCapture.events.collect { event ->
                when (event) {
                    is AudioCaptureEvent.Completed -> processRecording(event.recording)
                    is AudioCaptureEvent.Interrupted -> {
                        if (activeRawFile == null) return@collect
                        discardExecutionFiles()
                        mutableStageState.value =
                            mutableStageState.value.copy(
                                isRecording = false,
                                inputLevelPercent = 0,
                                isProcessing = false,
                                message = EvaluationMessage.RecordingInterrupted,
                            )
                    }
                }
            }
        }
    }

    fun loadCatalog(
        userId: String,
        userMode: UserMode,
        force: Boolean = false,
    ) {
        val key = userId to userMode
        if (!force && (key == loadedCatalogKey || catalogJob?.isActive == true)) return
        catalogJob?.cancel()
        catalogJob =
            viewModelScope.launch {
                mutableCatalogState.value = mutableCatalogState.value.copy(isLoading = true, message = null)
                mutableCatalogState.value =
                    when (val result = repository.getCatalog(userId, userMode)) {
                        is EvaluationCatalogResult.Success -> {
                            loadedCatalogKey = key
                            EvaluationCatalogUiState(
                                hasLoaded = true,
                                templates = result.templates,
                                cognitiveGroups = result.cognitiveGroups,
                            )
                        }
                        EvaluationCatalogResult.Empty -> {
                            loadedCatalogKey = key
                            EvaluationCatalogUiState(hasLoaded = true)
                        }
                        EvaluationCatalogResult.InvalidResponse ->
                            EvaluationCatalogUiState(hasLoaded = true, message = EvaluationMessage.InvalidResponse)
                        is EvaluationCatalogResult.Failure ->
                            EvaluationCatalogUiState(hasLoaded = true, message = result.error.toMessage())
                    }
            }
    }

    fun openTemplate(
        userId: String,
        template: EvaluationTemplate,
        force: Boolean = false,
    ) {
        currentUserId = userId
        if (!force &&
            mutableStageState.value.template?.id == template.id &&
            mutableStageState.value.exercise != null
        ) {
            return
        }
        stageJob?.cancel()
        stageJob =
            viewModelScope.launch {
                mutableStageState.value = EvaluationStageUiState(template = template, isLoading = true)
                mutableStageState.value =
                    when (val result = repository.getExercise(userId, template.id)) {
                        is EvaluationExerciseResult.Success ->
                            EvaluationStageUiState(
                                template,
                                exercise = result.exercise,
                            )
                        EvaluationExerciseResult.Empty -> EvaluationStageUiState(template)
                        EvaluationExerciseResult.InvalidResponse ->
                            EvaluationStageUiState(template, message = EvaluationMessage.InvalidResponse)
                        is EvaluationExerciseResult.Failure ->
                            EvaluationStageUiState(template, message = result.error.toMessage())
                    }
            }
    }

    fun closeTemplate() {
        stageJob?.cancel()
        recordingJob?.cancel()
        processingJob?.cancel()
        submissionJob?.cancel()
        mutableStageState.value = EvaluationStageUiState()
        currentUserId = null
        viewModelScope.launch {
            audioCapture.cancel()
            audioPlayback.stop()
            discardExecutionFiles()
        }
    }

    fun playEvaluationSample() {
        val url =
            mutableStageState.value.exercise
                ?.sampleAudioUrl
                ?.takeIf(String::isNotBlank) ?: return
        viewModelScope.launch { audioPlayback.play(AudioSource.Remote(url)) }
    }

    fun reportEvaluationPermissionDenied() {
        mutableStageState.value = mutableStageState.value.copy(message = EvaluationMessage.PermissionDenied)
    }

    fun startEvaluationRecording() {
        val state = mutableStageState.value
        val exercise = state.exercise ?: return
        if (state.isRecording || state.isProcessing || state.isSubmitting || state.isCompleted) return
        recordingJob?.cancel()
        processingJob?.cancel()
        recordingJob =
            viewModelScope.launch {
                audioPlayback.stop()
                discardExecutionFiles()
                val target =
                    when (
                        val created =
                            audioFileStore.createTemporary(
                                AudioFilePurpose.Recording,
                                AudioContainer.RawPcm,
                            )
                    ) {
                        is AudioFileResult.Failure -> {
                            mutableStageState.value = state.copy(message = EvaluationMessage.RecordingUnavailable)
                            return@launch
                        }
                        is AudioFileResult.Success -> created.file
                    }
                activeRawFile = target
                val configuration = exercise.stage.template.captureConfiguration()
                when (val result = audioCapture.start(target, configuration)) {
                    AudioOperationResult.Accepted -> {
                        mutableStageState.value =
                            mutableStageState.value.copy(
                                isRecording = true,
                                inputLevelPercent = 0,
                                score = null,
                                feedbackAnimationDurationMillis = null,
                                feedbackAnimationSpeed = 1f,
                                isCompleted = false,
                                canRetrySubmission = false,
                                message = null,
                            )
                    }
                    is AudioOperationResult.RecordingReady -> processRecording(result.recording)
                    is AudioOperationResult.Failure -> {
                        discardExecutionFiles()
                        mutableStageState.value = state.copy(message = result.error.toEvaluationMessage())
                    }
                }
            }
    }

    fun stopEvaluationRecording() {
        if (!mutableStageState.value.isRecording) return
        recordingJob?.cancel()
        recordingJob =
            viewModelScope.launch {
                when (val result = audioCapture.stop()) {
                    AudioOperationResult.Accepted -> Unit
                    is AudioOperationResult.RecordingReady -> processRecording(result.recording)
                    is AudioOperationResult.Failure -> {
                        discardExecutionFiles()
                        mutableStageState.value =
                            mutableStageState.value.copy(
                                isRecording = false,
                                inputLevelPercent = 0,
                                message = result.error.toEvaluationMessage(),
                            )
                    }
                }
            }
    }

    fun retryEvaluationSubmission(userId: String) {
        if (!mutableStageState.value.canRetrySubmission) return
        submitPreparedRecording(userId)
    }

    fun openCognitiveGroup(
        userId: String,
        group: CognitiveGroup,
        force: Boolean = false,
    ) {
        if (!force &&
            mutableCognitiveState.value.group?.id == group.id &&
            mutableCognitiveState.value.questionSet != null
        ) {
            return
        }
        cognitiveJob?.cancel()
        cognitiveJob =
            viewModelScope.launch {
                audioPlayback.stop()
                mutableCognitiveState.value = CognitiveUiState(group = group, isLoading = true)
                mutableCognitiveState.value =
                    when (val result = repository.getCognitiveQuestions(userId, group.id)) {
                        is CognitiveQuestionsResult.Success -> CognitiveUiState(group, questionSet = result.questionSet)
                        CognitiveQuestionsResult.Empty -> CognitiveUiState(group)
                        CognitiveQuestionsResult.InvalidResponse ->
                            CognitiveUiState(group, message = EvaluationMessage.InvalidResponse)
                        is CognitiveQuestionsResult.Failure ->
                            CognitiveUiState(group, message = result.error.toMessage())
                    }
            }
    }

    fun closeCognitiveGroup() {
        cognitiveJob?.cancel()
        mutableCognitiveState.value = CognitiveUiState()
        viewModelScope.launch { audioPlayback.stop() }
    }

    fun previousQuestion() = moveQuestion(-1)

    fun nextQuestion() = moveQuestion(1)

    fun playTitleAudio() = playAudio(mutableCognitiveState.value.currentQuestion?.titleAudioUrl)

    fun playQuestionAudio() = playAudio(mutableCognitiveState.value.currentQuestion?.questionAudioUrl)

    fun leaveEvaluation() {
        closeTemplate()
        closeCognitiveGroup()
    }

    private fun processRecording(recording: AudioRecording) {
        val exercise = mutableStageState.value.exercise ?: return
        processingJob?.cancel()
        processingJob =
            viewModelScope.launch {
                mutableStageState.value =
                    mutableStageState.value.copy(
                        isRecording = false,
                        inputLevelPercent = 0,
                        isProcessing = true,
                        message = null,
                    )
                if (recording.durationMillis < MIN_RECORDING_MILLIS) {
                    discardExecutionFiles()
                    mutableStageState.value =
                        mutableStageState.value.copy(
                            isProcessing = false,
                            message = EvaluationMessage.RecordingTooShort,
                        )
                    return@launch
                }
                val template = exercise.stage.template
                if (template in PCM_WITHOUT_ANALYSIS_TEMPLATES) {
                    pendingUpload = EvaluationUploadFile(recording.file.absolutePath, EvaluationUploadFormat.Pcm)
                    pendingScore = 0f
                    mutableStageState.value = mutableStageState.value.copy(isProcessing = false, score = 0f)
                    submitPreparedRecording(currentUserId ?: return@launch)
                    return@launch
                }
                val wav =
                    when (val prepared = wavUploadPreparer.prepare(recording)) {
                        is AudioFileResult.Failure -> {
                            discardExecutionFiles()
                            mutableStageState.value =
                                mutableStageState.value.copy(
                                    isProcessing = false,
                                    message = EvaluationMessage.AnalysisFailed,
                                )
                            return@launch
                        }
                        is AudioFileResult.Success -> prepared.file
                    }
                activeWavFile = wav
                if (template in QUALITY_TEMPLATES) {
                    val plp =
                        when (val extracted = plpExtractor.extract(wav)) {
                            is PlpExtractionResult.Failure -> {
                                discardExecutionFiles()
                                mutableStageState.value =
                                    mutableStageState.value.copy(
                                        isProcessing = false,
                                        message = EvaluationMessage.AnalysisFailed,
                                    )
                                return@launch
                            }
                            is PlpExtractionResult.Success -> extracted.file
                        }
                    activePlpFile = plp
                    audioFileStore.delete(recording.file)
                    activeRawFile = null
                    audioFileStore.delete(wav)
                    activeWavFile = null
                    pendingUpload = EvaluationUploadFile(plp.absolutePath, EvaluationUploadFormat.Plp)
                    pendingScore = 0f
                    mutableStageState.value = mutableStageState.value.copy(isProcessing = false, score = pendingScore)
                } else {
                    val analysis = analyzeScore(template, wav)
                    audioFileStore.delete(wav)
                    activeWavFile = null
                    if (analysis == null) {
                        discardExecutionFiles()
                        mutableStageState.value =
                            mutableStageState.value.copy(
                                isProcessing = false,
                                message = EvaluationMessage.AnalysisFailed,
                            )
                        return@launch
                    }
                    pendingUpload = EvaluationUploadFile(recording.file.absolutePath, EvaluationUploadFormat.Pcm)
                    pendingScore = analysis.score
                    val state = mutableStageState.value
                    mutableStageState.value =
                        state.copy(
                            isProcessing = false,
                            score = analysis.score,
                            feedbackAnimationDurationMillis = analysis.animationDurationMillis,
                            feedbackAnimationSpeed = analysis.animationSpeed,
                            feedbackAnimationSequence = state.feedbackAnimationSequence + 1,
                        )
                }
                submitPreparedRecording(currentUserId ?: return@launch)
            }
    }

    private suspend fun analyzeScore(
        template: StageTemplate,
        wav: AudioFile,
    ): GuidedEvaluationAnalysis? =
        when (template) {
            StageTemplate.SoundEvaluation ->
                (voiceAnalyzer.detectStrength(wav) as? VoiceAnalysisResult.Success)
                    ?.value
                    ?.value
                    ?.let { strengthDb ->
                        GuidedEvaluationAnalysis(
                            score = gaussianScore(strengthDb.roundToInt().toDouble(), mean = 70.0, sigma = 20.0),
                            durationSeconds = (strengthDb - 40.0) / 5.5,
                            animationSpeed = 0.3f,
                        )
                    }
            StageTemplate.DurationEvaluation ->
                (voiceAnalyzer.detectDuration(wav) as? VoiceAnalysisResult.Success)
                    ?.value
                    ?.value
                    ?.let { durationSeconds ->
                        GuidedEvaluationAnalysis(
                            score = durationSeconds.toFloat(),
                            durationSeconds = durationSeconds,
                        )
                    }
            StageTemplate.PitchEvaluation ->
                (voiceAnalyzer.detectPitch(wav) as? VoiceAnalysisResult.Success)
                    ?.value
                    ?.value
                    ?.let { pitchHz ->
                        GuidedEvaluationAnalysis(
                            score = gaussianScore(pitchHz.roundToInt().toDouble(), mean = 280.0, sigma = 70.0),
                            durationSeconds = (pitchHz - 200.0) / 18.18,
                        )
                    }
            else -> null
        }

    private fun submitPreparedRecording(userId: String) {
        val exercise = mutableStageState.value.exercise ?: return
        val upload = pendingUpload ?: return
        val score = pendingScore ?: return
        submissionJob?.cancel()
        submissionJob =
            viewModelScope.launch {
                mutableStageState.value =
                    mutableStageState.value.copy(
                        isSubmitting = true,
                        canRetrySubmission = false,
                        message = null,
                    )
                mutableStageState.value =
                    when (val result = repository.submitRecording(userId, exercise, upload, score)) {
                        EvaluationSubmissionResult.Success -> {
                            discardExecutionFiles()
                            mutableStageState.value.copy(
                                isSubmitting = false,
                                isCompleted = true,
                                canRetrySubmission = false,
                                message = null,
                            )
                        }
                        EvaluationSubmissionResult.InvalidRequest,
                        EvaluationSubmissionResult.InvalidResponse,
                        is EvaluationSubmissionResult.Failure,
                        ->
                            mutableStageState.value.copy(
                                isSubmitting = false,
                                canRetrySubmission = true,
                                message = EvaluationMessage.SubmissionFailed,
                            )
                    }
            }
    }

    private suspend fun discardExecutionFiles() {
        activeRawFile?.let { audioFileStore.delete(it) }
        activeRawFile = null
        activeWavFile?.let { audioFileStore.delete(it) }
        activeWavFile = null
        activePlpFile?.let { plpExtractor.delete(it) }
        activePlpFile = null
        pendingUpload = null
        pendingScore = null
    }

    private fun moveQuestion(delta: Int) {
        val state = mutableCognitiveState.value
        val lastIndex = state.questionSet?.questions?.lastIndex ?: return
        val target = (state.currentIndex + delta).coerceIn(0, lastIndex)
        if (target == state.currentIndex) return
        mutableCognitiveState.value = state.copy(currentIndex = target, message = null)
        viewModelScope.launch { audioPlayback.stop() }
    }

    private fun playAudio(url: String?) {
        if (url.isNullOrBlank()) return
        viewModelScope.launch { audioPlayback.play(AudioSource.Remote(url)) }
    }

    private fun currentAudioUrls(): Set<String> =
        mutableCognitiveState.value.currentQuestion
            ?.let { setOf(it.titleAudioUrl, it.questionAudioUrl) }
            .orEmpty()

    private fun AppError.toMessage(): EvaluationMessage =
        when (this) {
            AppError.Offline -> EvaluationMessage.Offline
            AppError.Timeout -> EvaluationMessage.Timeout
            AppError.InvalidResponse -> EvaluationMessage.InvalidResponse
            else -> EvaluationMessage.Unexpected
        }

    companion object {
        fun factory(
            repository: EvaluationRepository,
            audioPlayback: AudioPlayback,
            audioCapture: LeveledAudioCapture,
            audioFileStore: AudioFileStore,
            wavUploadPreparer: WavUploadPreparer,
            voiceAnalyzer: VoiceAnalyzer,
            plpExtractor: PlpExtractor,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    EvaluationViewModel(
                        repository,
                        audioPlayback,
                        audioCapture,
                        audioFileStore,
                        wavUploadPreparer,
                        voiceAnalyzer,
                        plpExtractor,
                    ) as T
            }
    }
}

private class GuidedEvaluationAnalysis(
    val score: Float,
    durationSeconds: Double,
    val animationSpeed: Float = 1f,
    minAnimationSeconds: Double = MIN_GUIDED_FEEDBACK_ANIMATION_SECONDS,
) {
    val animationDurationMillis =
        (durationSeconds.coerceAtLeast(minAnimationSeconds) * 1_000.0).roundToLong().coerceAtLeast(1L)
}

private const val MIN_GUIDED_FEEDBACK_ANIMATION_SECONDS = 1.5

private fun StageTemplate.captureConfiguration(): AudioCaptureConfiguration =
    AudioCaptureConfiguration(
        format = PcmAudioFormat.SpeechAnalysis,
        container = AudioContainer.RawPcm,
        bufferSizeBytes = 3_200,
        maxDurationMillis = if (this in LONG_FORM_TEMPLATES) 15_000 else 10_000,
    )

private fun AudioError.toEvaluationMessage(): EvaluationMessage =
    when (this) {
        AudioError.PermissionDenied -> EvaluationMessage.PermissionDenied
        AudioError.Interrupted,
        AudioError.InputDeviceChanged,
        AudioError.AppBackgrounded,
        -> EvaluationMessage.RecordingInterrupted
        else -> EvaluationMessage.RecordingUnavailable
    }

private fun gaussianScore(
    value: Double,
    mean: Double,
    sigma: Double,
): Float = (10.0 * exp(-((value - mean) * (value - mean)) / (2.0 * sigma * sigma))).roundToInt().toFloat()

private val PCM_WITHOUT_ANALYSIS_TEMPLATES =
    setOf(StageTemplate.ClearEvaluation, StageTemplate.FluencyEvaluation)
private val QUALITY_TEMPLATES =
    setOf(StageTemplate.QualityEvaluationUp, StageTemplate.QualityEvaluationDown)
private val LONG_FORM_TEMPLATES =
    setOf(StageTemplate.ClearEvaluation, StageTemplate.FluencyEvaluation)
private const val MIN_RECORDING_MILLIS = 300L

private fun AudioPlaybackState.sourceOrNull(): AudioSource? =
    when (this) {
        AudioPlaybackState.Idle, is AudioPlaybackState.Preloading -> null
        is AudioPlaybackState.Preparing -> source
        is AudioPlaybackState.Playing -> source
        is AudioPlaybackState.Paused -> source
        is AudioPlaybackState.Failed -> source
    }
