package com.yuanyin.children.core.audio.analysis

import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile

enum class VoiceAnalysisError {
    FileUnavailable,
    InvalidWav,
    UnsupportedFormat,
    TooShort,
    ModelUnavailable,
    NativeFailure,
}

sealed interface VoiceAnalysisResult<out T> {
    data class Success<T>(
        val value: T,
    ) : VoiceAnalysisResult<T>

    data class Failure(
        val error: VoiceAnalysisError,
        val nativeCode: Int? = null,
    ) : VoiceAnalysisResult<Nothing>
}

data class SilenceDetection(
    val legacyValue: Int,
    val voiceDetected: Boolean,
    val frontSeconds: Float,
    val endSeconds: Float,
) {
    init {
        require(legacyValue in 0..1)
        require(frontSeconds >= 0f && endSeconds >= 0f)
        require(!voiceDetected || endSeconds >= frontSeconds)
    }
}

@JvmInline
value class VoicePitchHz(
    val value: Double,
) {
    init {
        require(value.isFinite() && value > 0.0)
    }
}

@JvmInline
value class VoiceDurationSeconds(
    val value: Double,
) {
    init {
        require(value.isFinite() && value >= 0.0)
    }
}

@JvmInline
value class VoiceStrength(
    val value: Double,
) {
    init {
        require(value.isFinite())
    }
}

@JvmInline
value class VoiceTone(
    val value: Int,
) {
    init {
        require(value in 1..4)
    }
}

interface VoiceAnalyzer {
    suspend fun detectSilence(wav: AudioFile): VoiceAnalysisResult<SilenceDetection>

    suspend fun detectPitch(wav: AudioFile): VoiceAnalysisResult<VoicePitchHz>

    suspend fun detectDuration(wav: AudioFile): VoiceAnalysisResult<VoiceDurationSeconds>

    suspend fun detectStrength(wav: AudioFile): VoiceAnalysisResult<VoiceStrength>

    suspend fun detectTone(wav: AudioFile): VoiceAnalysisResult<VoiceTone>
}

internal fun AudioFile.isAnalysisWav(): Boolean = container == AudioContainer.Wav
