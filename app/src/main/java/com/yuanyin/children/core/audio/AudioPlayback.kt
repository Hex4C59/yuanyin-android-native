package com.yuanyin.children.core.audio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface AudioSource {
    data class Local(
        val file: AudioFile,
    ) : AudioSource

    data class Remote(
        val url: String,
    ) : AudioSource {
        init {
            require(url.isNotBlank())
        }
    }
}

sealed interface AudioPlaybackState {
    data object Idle : AudioPlaybackState

    /** Prepared or buffering without play intent. No audio focus or playback events until play(). */
    data class Preloading(
        val source: AudioSource.Remote,
    ) : AudioPlaybackState

    data class Preparing(
        val source: AudioSource,
    ) : AudioPlaybackState

    data class Playing(
        val source: AudioSource,
        val positionMillis: Long,
        val durationMillis: Long?,
    ) : AudioPlaybackState {
        init {
            requireValidTimeline(positionMillis, durationMillis)
        }
    }

    data class Paused(
        val source: AudioSource,
        val positionMillis: Long,
        val durationMillis: Long?,
    ) : AudioPlaybackState {
        init {
            requireValidTimeline(positionMillis, durationMillis)
        }
    }

    data class Failed(
        val source: AudioSource,
        val error: AudioError,
    ) : AudioPlaybackState

    companion object {
        private fun requireValidTimeline(
            positionMillis: Long,
            durationMillis: Long?,
        ) {
            require(positionMillis >= 0) { "Playback position cannot be negative" }
            require(durationMillis == null || durationMillis >= positionMillis) {
                "Playback position cannot exceed the known duration"
            }
        }
    }
}

sealed interface AudioPlaybackEvent {
    data class Completed(
        val source: AudioSource,
    ) : AudioPlaybackEvent

    data class Interrupted(
        val source: AudioSource,
        val error: AudioError,
    ) : AudioPlaybackEvent
}

interface AudioPlayback {
    val state: StateFlow<AudioPlaybackState>
    val events: Flow<AudioPlaybackEvent>

    suspend fun preload(source: AudioSource.Remote): AudioOperationResult =
        AudioOperationResult.Failure(AudioError.UnsupportedFormat)

    suspend fun play(source: AudioSource): AudioOperationResult

    suspend fun pause(): AudioOperationResult

    suspend fun resume(): AudioOperationResult

    suspend fun seekTo(positionMillis: Long): AudioOperationResult

    suspend fun stop(): AudioOperationResult

    suspend fun clearCache(): AudioOperationResult

    fun release()
}
