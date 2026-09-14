package com.yuanyin.children.core.session

import com.yuanyin.children.core.audio.AudioCaptureState
import com.yuanyin.children.core.audio.AudioError
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.LeveledAudioCapture
import com.yuanyin.children.core.audio.analysis.PlpExtractor
import com.yuanyin.children.profile.data.AvatarImageProcessor
import kotlinx.coroutines.CancellationException

enum class SessionCleanupFailure {
    AudioCapture,
    AudioPlayback,
    AudioFiles,
    PlpFiles,
    AvatarDrafts,
    Timeout,
    Unexpected,
}

data class SessionCleanupResult(
    val failures: Set<SessionCleanupFailure> = emptySet(),
) {
    val isSuccessful: Boolean get() = failures.isEmpty()
}

interface SessionResourceCleaner {
    suspend fun stopActiveMedia(): SessionCleanupResult

    suspend fun clearTemporaryResources(): SessionCleanupResult
}

class DefaultSessionResourceCleaner(
    private val audioCapture: LeveledAudioCapture,
    private val audioPlayback: AudioPlayback,
    private val audioFileStore: AudioFileStore,
    private val plpExtractor: PlpExtractor,
    private val avatarImageProcessor: AvatarImageProcessor,
) : SessionResourceCleaner {
    override suspend fun stopActiveMedia(): SessionCleanupResult {
        val failures = mutableSetOf<SessionCleanupFailure>()
        if (audioCapture.state.value is AudioCaptureState.Starting ||
            audioCapture.state.value is AudioCaptureState.Recording ||
            audioCapture.state.value is AudioCaptureState.Stopping
        ) {
            failures +=
                cleanupFailure(SessionCleanupFailure.AudioCapture) {
                    audioCapture.cancel().failureUnlessInactive(SessionCleanupFailure.AudioCapture)
                }
        }
        if (audioPlayback.state.value !is AudioPlaybackState.Idle) {
            failures +=
                cleanupFailure(SessionCleanupFailure.AudioPlayback) {
                    audioPlayback.stop().failureUnlessInactive(SessionCleanupFailure.AudioPlayback)
                }
        }
        return SessionCleanupResult(failures)
    }

    override suspend fun clearTemporaryResources(): SessionCleanupResult {
        val failures = mutableSetOf<SessionCleanupFailure>()
        failures +=
            cleanupFailure(SessionCleanupFailure.AudioFiles) {
                SessionCleanupFailure.AudioFiles.takeIf {
                    audioFileStore
                        .clearTemporary(
                            setOf(
                                AudioFilePurpose.Recording,
                                AudioFilePurpose.AlgorithmIntermediate,
                            ),
                        ).failedFiles > 0
                }
            }
        failures +=
            cleanupFailure(SessionCleanupFailure.PlpFiles) {
                SessionCleanupFailure.PlpFiles.takeUnless { plpExtractor.clearTemporary().isSuccessful }
            }
        failures +=
            cleanupFailure(SessionCleanupFailure.AvatarDrafts) {
                SessionCleanupFailure.AvatarDrafts.takeUnless { avatarImageProcessor.clearTemporary().isSuccessful }
            }
        return SessionCleanupResult(failures)
    }

    private suspend fun cleanupFailure(
        fallback: SessionCleanupFailure,
        block: suspend () -> SessionCleanupFailure?,
    ): Set<SessionCleanupFailure> =
        try {
            setOfNotNull(block())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            setOf(fallback)
        }

    private fun AudioOperationResult.failureUnlessInactive(failure: SessionCleanupFailure): SessionCleanupFailure? =
        when (this) {
            AudioOperationResult.Accepted,
            is AudioOperationResult.RecordingReady,
            -> null
            is AudioOperationResult.Failure ->
                failure.takeUnless { error == AudioError.InvalidState }
        }
}
