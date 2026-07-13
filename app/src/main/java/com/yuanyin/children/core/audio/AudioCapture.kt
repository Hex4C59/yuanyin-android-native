package com.yuanyin.children.core.audio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface AudioError {
    data object PermissionDenied : AudioError

    data object Busy : AudioError

    data object InvalidConfiguration : AudioError

    data object DeviceUnavailable : AudioError

    data object AudioFocusDenied : AudioError

    data object Interrupted : AudioError

    data object InputDeviceChanged : AudioError

    data object AppBackgrounded : AudioError

    data object FileIo : AudioError

    data object Network : AudioError

    data object UnsupportedFormat : AudioError

    data object InvalidState : AudioError

    data object Unknown : AudioError
}

sealed interface AudioOperationResult {
    data object Accepted : AudioOperationResult

    data class RecordingReady(
        val recording: AudioRecording,
    ) : AudioOperationResult

    data class Failure(
        val error: AudioError,
    ) : AudioOperationResult
}

data class AudioRecording(
    val file: AudioFile,
    val format: PcmAudioFormat,
    val byteCount: Long,
    val durationMillis: Long,
) {
    init {
        require(file.container == AudioContainer.RawPcm)
        require(byteCount > 0 && byteCount % format.bytesPerFrame == 0L)
        require(durationMillis == format.durationMillis(byteCount))
    }

    companion object {
        fun fromBytes(
            file: AudioFile,
            format: PcmAudioFormat,
            byteCount: Long,
        ): AudioRecording = AudioRecording(file, format, byteCount, format.durationMillis(byteCount))
    }
}

sealed interface AudioCaptureState {
    data object Idle : AudioCaptureState

    data object Starting : AudioCaptureState

    data class Recording(
        val target: AudioFile,
        val startedAtEpochMillis: Long,
    ) : AudioCaptureState

    data object Stopping : AudioCaptureState

    data class Failed(
        val error: AudioError,
    ) : AudioCaptureState
}

sealed interface AudioCaptureEvent {
    data class Completed(
        val recording: AudioRecording,
    ) : AudioCaptureEvent

    data class Interrupted(
        val error: AudioError,
    ) : AudioCaptureEvent
}

interface AudioCapture {
    val state: StateFlow<AudioCaptureState>
    val events: Flow<AudioCaptureEvent>

    suspend fun start(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ): AudioOperationResult

    suspend fun stop(): AudioOperationResult

    suspend fun cancel(): AudioOperationResult
}

interface InterruptibleAudioCapture : AudioCapture {
    suspend fun interrupt(error: AudioError): AudioOperationResult
}

interface LeveledAudioCapture : InterruptibleAudioCapture {
    val inputLevelPercent: StateFlow<Int>
    val inputLevelSamples: Flow<Int>
}
