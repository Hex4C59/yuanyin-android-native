package com.yuanyin.children.rehab.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.core.audio.AudioCaptureConfiguration
import com.yuanyin.children.core.audio.AudioCaptureEvent
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioError
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioRecording
import com.yuanyin.children.core.audio.InterruptibleAudioCapture
import com.yuanyin.children.core.audio.PcmAudioFormat
import com.yuanyin.children.core.audio.WavUploadPreparer
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.rehab.data.RehabRepository
import com.yuanyin.children.rehab.data.RehabUploadResult
import com.yuanyin.children.rehab.model.RehabVowel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

internal const val REHAB_CAPTURE_DURATION_SECONDS = 3

data class RehabUiState(
    val currentVowel: RehabVowel = RehabVowel.A,
    val demoCompletedVowels: Set<RehabVowel> = emptySet(),
    val completedVideoUrls: Map<RehabVowel, String> = emptyMap(),
    val isRecording: Boolean = false,
    val isPreparingUpload: Boolean = false,
    val isUploading: Boolean = false,
    val hasPendingUpload: Boolean = false,
    val message: RehabMessage? = null,
) {
    val isDemoCompleted: Boolean get() = currentVowel in demoCompletedVowels
    val currentResultVideoUrl: String? get() = completedVideoUrls[currentVowel]
    val canRecord: Boolean get() = isDemoCompleted && !isRecording && !isPreparingUpload && !isUploading
    val canRetry: Boolean get() = hasPendingUpload && !isRecording && !isPreparingUpload && !isUploading
    val firstIncompleteVowel: RehabVowel? get() = RehabVowel.entries.firstOrNull { it !in completedVideoUrls }
    val nextVowel: RehabVowel?
        get() =
            firstIncompleteVowel?.takeIf {
                currentResultVideoUrl != null &&
                    it != currentVowel &&
                    !hasPendingUpload &&
                    !isPreparingUpload &&
                    !isUploading
            }
    val isComplete: Boolean get() = completedVideoUrls.size == RehabVowel.entries.size

    fun canSelectVowel(vowel: RehabVowel): Boolean =
        !isRecording &&
            !isPreparingUpload &&
            !isUploading &&
            !hasPendingUpload &&
            (vowel == currentVowel || vowel in completedVideoUrls || vowel == firstIncompleteVowel)
}

enum class RehabMessage {
    CompleteDemoFirst,
    PermissionDenied,
    RecordingBusy,
    RecordingUnavailable,
    RecordingInterrupted,
    FileError,
    Offline,
    Timeout,
    SessionExpired,
    RecordingTooShort,
    ServiceRejected,
    InvalidResponse,
    Unexpected,
}

class RehabViewModel(
    private val repository: RehabRepository,
    private val audioCapture: InterruptibleAudioCapture,
    private val audioFileStore: AudioFileStore,
    private val wavUploadPreparer: WavUploadPreparer,
    private val now: () -> Long = System::currentTimeMillis,
) : SessionScopedViewModel() {
    private val mutableUiState = MutableStateFlow(RehabUiState())
    val uiState: StateFlow<RehabUiState> = mutableUiState.asStateFlow()

    private var activeRawFile: AudioFile? = null
    private var pendingWavFile: AudioFile? = null
    private var pendingVowel: RehabVowel? = null
    private var operationJob: Job? = null

    init {
        viewModelScope.launch {
            audioFileStore.clearExpired(
                AudioFilePurpose.AlgorithmIntermediate,
                now() - TEMP_FILE_MAX_AGE_MILLIS,
            )
        }
        viewModelScope.launch {
            audioCapture.events.collect { event ->
                when (event) {
                    is AudioCaptureEvent.Completed -> {
                        operationJob?.cancel()
                        operationJob = viewModelScope.launch { completeRecording(event.recording) }
                    }
                    is AudioCaptureEvent.Interrupted -> {
                        activeRawFile = null
                        mutableUiState.value =
                            mutableUiState.value.copy(
                                isRecording = false,
                                message = event.error.toRehabMessage(),
                            )
                    }
                }
            }
        }
    }

    fun markDemoCompleted(vowel: RehabVowel = mutableUiState.value.currentVowel) {
        mutableUiState.value =
            mutableUiState.value.copy(
                demoCompletedVowels = mutableUiState.value.demoCompletedVowels + vowel,
                message = null,
            )
    }

    fun reportPermissionDenied() {
        mutableUiState.value = mutableUiState.value.copy(message = RehabMessage.PermissionDenied)
    }

    fun selectVowel(vowel: RehabVowel) {
        val state = mutableUiState.value
        if (!state.canSelectVowel(vowel)) return
        mutableUiState.value = state.copy(currentVowel = vowel, message = null)
    }

    fun advanceToNextVowel() {
        mutableUiState.value.nextVowel?.let(::selectVowel)
    }

    fun startRecording() {
        val state = mutableUiState.value
        if (!state.isDemoCompleted) {
            mutableUiState.value = state.copy(message = RehabMessage.CompleteDemoFirst)
            return
        }
        if (state.isRecording || state.isPreparingUpload || state.isUploading) return
        operationJob?.cancel()
        operationJob =
            viewModelScope.launch {
                discardPendingUpload()
                val target =
                    when (
                        val created =
                            audioFileStore.createTemporary(
                                AudioFilePurpose.Recording,
                                AudioContainer.RawPcm,
                            )
                    ) {
                        is AudioFileResult.Failure -> {
                            mutableUiState.value =
                                mutableUiState.value.copy(message = created.error.toRehabMessage())
                            return@launch
                        }
                        is AudioFileResult.Success -> created.file
                    }
                activeRawFile = target
                when (val result = audioCapture.start(target, REHAB_CAPTURE_CONFIGURATION)) {
                    AudioOperationResult.Accepted -> {
                        mutableUiState.value =
                            mutableUiState.value.copy(
                                isRecording = true,
                                hasPendingUpload = false,
                                message = null,
                            )
                    }
                    is AudioOperationResult.Failure -> {
                        activeRawFile = null
                        audioFileStore.delete(target)
                        mutableUiState.value =
                            mutableUiState.value.copy(
                                isRecording = false,
                                message = result.error.toRehabMessage(),
                            )
                    }
                    is AudioOperationResult.RecordingReady -> completeRecording(result.recording)
                }
            }
    }

    fun stopRecording() {
        if (!mutableUiState.value.isRecording) return
        operationJob?.cancel()
        operationJob =
            viewModelScope.launch {
                when (val result = audioCapture.stop()) {
                    is AudioOperationResult.RecordingReady -> completeRecording(result.recording)
                    is AudioOperationResult.Failure -> {
                        mutableUiState.value =
                            mutableUiState.value.copy(
                                isRecording = false,
                                message = result.error.toRehabMessage(),
                            )
                    }
                    AudioOperationResult.Accepted -> Unit
                }
            }
    }

    fun retryUpload() {
        if (!mutableUiState.value.canRetry || pendingWavFile == null || pendingVowel == null) return
        operationJob?.cancel()
        operationJob = viewModelScope.launch { uploadPending() }
    }

    fun leaveScreen() {
        operationJob?.cancel()
        operationJob =
            viewModelScope.launch {
                if (mutableUiState.value.isRecording) audioCapture.cancel()
                discardLocalFiles()
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isRecording = false,
                        isPreparingUpload = false,
                        isUploading = false,
                        hasPendingUpload = false,
                        message = null,
                    )
            }
    }

    private suspend fun completeRecording(recording: AudioRecording) {
        if (recording.file != activeRawFile) return
        activeRawFile = null
        mutableUiState.value =
            mutableUiState.value.copy(
                isRecording = false,
                isPreparingUpload = true,
                message = null,
            )
        val prepared = wavUploadPreparer.prepare(recording)
        audioFileStore.delete(recording.file)
        when (prepared) {
            is AudioFileResult.Failure -> {
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isPreparingUpload = false,
                        message = prepared.error.toRehabMessage(),
                    )
            }
            is AudioFileResult.Success -> {
                pendingWavFile = prepared.file
                pendingVowel = mutableUiState.value.currentVowel
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isPreparingUpload = false,
                        hasPendingUpload = true,
                    )
                uploadPending()
            }
        }
    }

    private suspend fun uploadPending() {
        val wavFile = pendingWavFile ?: return
        val vowel = pendingVowel ?: return
        mutableUiState.value =
            mutableUiState.value.copy(
                isUploading = true,
                hasPendingUpload = true,
                message = null,
            )
        when (val result = repository.upload(vowel, wavFile)) {
            is RehabUploadResult.Success -> {
                audioFileStore.delete(wavFile)
                pendingWavFile = null
                pendingVowel = null
                mutableUiState.value =
                    mutableUiState.value.copy(
                        completedVideoUrls = mutableUiState.value.completedVideoUrls + (vowel to result.videoUrl),
                        isUploading = false,
                        hasPendingUpload = false,
                    )
            }
            is RehabUploadResult.Failure -> {
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isUploading = false,
                        hasPendingUpload = true,
                        message = result.error.toRehabMessage(),
                    )
            }
            is RehabUploadResult.Rejected -> {
                val recordingTooShort = result.errorCode == AUDIO_TOO_SHORT_ERROR
                if (recordingTooShort) {
                    audioFileStore.delete(wavFile)
                    pendingWavFile = null
                    pendingVowel = null
                }
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isUploading = false,
                        hasPendingUpload = !recordingTooShort,
                        message =
                            when {
                                result.httpStatus == 401 -> RehabMessage.SessionExpired
                                recordingTooShort -> RehabMessage.RecordingTooShort
                                else -> RehabMessage.ServiceRejected
                            },
                    )
            }
            RehabUploadResult.InvalidResponse -> {
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isUploading = false,
                        hasPendingUpload = true,
                        message = RehabMessage.InvalidResponse,
                    )
            }
        }
    }

    private suspend fun discardPendingUpload() {
        pendingWavFile?.let { audioFileStore.delete(it) }
        pendingWavFile = null
        pendingVowel = null
        mutableUiState.value = mutableUiState.value.copy(hasPendingUpload = false)
    }

    private suspend fun discardLocalFiles() {
        activeRawFile?.let { audioFileStore.delete(it) }
        activeRawFile = null
        discardPendingUpload()
    }

    companion object {
        private const val AUDIO_TOO_SHORT_ERROR = "err_audio_too_short"
        private const val TEMP_FILE_MAX_AGE_MILLIS = 24 * 60 * 60 * 1_000L
        private val REHAB_CAPTURE_CONFIGURATION =
            AudioCaptureConfiguration(
                format = PcmAudioFormat.SpeechAnalysis,
                container = AudioContainer.RawPcm,
                bufferSizeBytes = 3_200,
                maxDurationMillis = REHAB_CAPTURE_DURATION_SECONDS * 1_000L,
            )

        fun factory(
            repository: RehabRepository,
            audioCapture: InterruptibleAudioCapture,
            audioFileStore: AudioFileStore,
            wavUploadPreparer: WavUploadPreparer,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    RehabViewModel(repository, audioCapture, audioFileStore, wavUploadPreparer) as T
            }
    }
}

private fun AudioError.toRehabMessage(): RehabMessage =
    when (this) {
        AudioError.PermissionDenied -> RehabMessage.PermissionDenied
        AudioError.Busy -> RehabMessage.RecordingBusy
        AudioError.DeviceUnavailable,
        AudioError.AudioFocusDenied,
        -> RehabMessage.RecordingUnavailable
        AudioError.Interrupted,
        AudioError.InputDeviceChanged,
        AudioError.AppBackgrounded,
        -> RehabMessage.RecordingInterrupted
        AudioError.FileIo,
        AudioError.UnsupportedFormat,
        -> RehabMessage.FileError
        AudioError.Network -> RehabMessage.Offline
        AudioError.InvalidConfiguration,
        AudioError.InvalidState,
        AudioError.Unknown,
        -> RehabMessage.Unexpected
    }

private fun AppError.toRehabMessage(): RehabMessage =
    when (this) {
        AppError.Offline -> RehabMessage.Offline
        AppError.Timeout -> RehabMessage.Timeout
        is AppError.Http -> if (statusCode == 401) RehabMessage.SessionExpired else RehabMessage.Unexpected
        AppError.InvalidResponse -> RehabMessage.InvalidResponse
        AppError.Unexpected -> RehabMessage.Unexpected
    }
