package com.yuanyin.children.core.audio

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface PlaybackEngine {
    var listener: Listener?
    val positionMillis: Long
    val durationMillis: Long?

    fun prepareAndPlay(uri: String)

    fun pause()

    fun play()

    fun seekTo(positionMillis: Long)

    fun stop()

    fun clearCache()

    fun release()

    interface Listener {
        fun onReady()

        fun onPlayingChanged(isPlaying: Boolean)

        fun onCompleted()

        fun onInterrupted(error: AudioError)

        fun onError(error: AudioError)
    }
}

class DefaultAudioPlayback(
    private val resolver: AudioSourceResolver,
    private val engine: PlaybackEngine,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : AudioPlayback {
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow<AudioPlaybackState>(AudioPlaybackState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioPlaybackEvent>(extraBufferCapacity = 4)
    private var current: CurrentPlayback? = null
    private var positionJob: Job? = null

    override val state: StateFlow<AudioPlaybackState> = mutableState.asStateFlow()
    override val events: Flow<AudioPlaybackEvent> = mutableEvents.asSharedFlow()

    init {
        engine.listener = EngineListener()
    }

    override suspend fun play(source: AudioSource): AudioOperationResult =
        withContext(dispatcher) {
            mutex.withLock {
                stopCurrent()
                mutableState.value = AudioPlaybackState.Preparing(source)
                when (val result = resolver.resolve(source)) {
                    is AudioSourceResolutionResult.Failure -> {
                        mutableState.value = AudioPlaybackState.Failed(source, result.error)
                        AudioOperationResult.Failure(result.error)
                    }
                    is AudioSourceResolutionResult.Success -> {
                        current = CurrentPlayback(source, result.source)
                        try {
                            engine.prepareAndPlay(result.source.uri)
                            AudioOperationResult.Accepted
                        } catch (_: RuntimeException) {
                            failCurrent(AudioError.DeviceUnavailable)
                            AudioOperationResult.Failure(AudioError.DeviceUnavailable)
                        }
                    }
                }
            }
        }

    override suspend fun pause(): AudioOperationResult =
        withContext(dispatcher) {
            if (mutableState.value !is AudioPlaybackState.Playing) {
                return@withContext AudioOperationResult.Failure(AudioError.InvalidState)
            }
            engine.pause()
            updatePausedState()
            AudioOperationResult.Accepted
        }

    override suspend fun resume(): AudioOperationResult =
        withContext(dispatcher) {
            if (mutableState.value !is AudioPlaybackState.Paused) {
                return@withContext AudioOperationResult.Failure(AudioError.InvalidState)
            }
            engine.play()
            updatePlayingState()
            AudioOperationResult.Accepted
        }

    override suspend fun seekTo(positionMillis: Long): AudioOperationResult =
        withContext(dispatcher) {
            val state = mutableState.value
            if (state !is AudioPlaybackState.Playing && state !is AudioPlaybackState.Paused) {
                return@withContext AudioOperationResult.Failure(AudioError.InvalidState)
            }
            val duration = engine.durationMillis
            if (positionMillis < 0 || duration != null && positionMillis > duration) {
                return@withContext AudioOperationResult.Failure(AudioError.InvalidConfiguration)
            }
            engine.seekTo(positionMillis)
            updateTimelineState()
            AudioOperationResult.Accepted
        }

    override suspend fun stop(): AudioOperationResult =
        withContext(dispatcher) {
            if (current == null) return@withContext AudioOperationResult.Failure(AudioError.InvalidState)
            stopCurrent()
            AudioOperationResult.Accepted
        }

    override suspend fun clearCache(): AudioOperationResult =
        withContext(dispatcher) {
            try {
                stopCurrent()
                engine.clearCache()
                AudioOperationResult.Accepted
            } catch (_: RuntimeException) {
                AudioOperationResult.Failure(AudioError.FileIo)
            }
        }

    override fun release() {
        scope.launch(dispatcher) {
            mutex.withLock {
                stopCurrent()
                engine.release()
                engine.listener = null
            }
        }
    }

    private suspend fun stopCurrent() {
        positionJob?.cancel()
        positionJob = null
        current?.let { active ->
            engine.stop()
            resolver.cleanup(active.resolved)
        }
        current = null
        mutableState.value = AudioPlaybackState.Idle
    }

    private suspend fun failCurrent(
        error: AudioError,
        expected: CurrentPlayback? = current,
    ) {
        val failed = current ?: return
        if (failed !== expected) return
        positionJob?.cancel()
        engine.stop()
        resolver.cleanup(failed.resolved)
        current = null
        mutableState.value = AudioPlaybackState.Failed(failed.source, error)
    }

    private fun updatePlayingState() {
        updatePlayingSnapshot()
        startPositionUpdates()
    }

    private fun updatePlayingSnapshot() {
        val playback = current ?: return
        mutableState.value =
            AudioPlaybackState.Playing(
                playback.source,
                engine.positionMillis.coerceAtLeast(0),
                engine.durationMillis,
            )
    }

    private fun updatePausedState() {
        val playback = current ?: return
        positionJob?.cancel()
        mutableState.value =
            AudioPlaybackState.Paused(
                playback.source,
                engine.positionMillis.coerceAtLeast(0),
                engine.durationMillis,
            )
    }

    private fun updateTimelineState() {
        when (mutableState.value) {
            is AudioPlaybackState.Playing -> updatePlayingState()
            is AudioPlaybackState.Paused -> updatePausedState()
            else -> Unit
        }
    }

    private fun startPositionUpdates() {
        positionJob?.cancel()
        positionJob =
            scope.launch(dispatcher) {
                while (true) {
                    delay(POSITION_UPDATE_INTERVAL_MILLIS)
                    updatePlayingSnapshot()
                }
            }
    }

    private inner class EngineListener : PlaybackEngine.Listener {
        override fun onReady() {
            if (current != null) updateTimelineState()
        }

        override fun onPlayingChanged(isPlaying: Boolean) {
            if (current == null) return
            if (isPlaying) updatePlayingState()
        }

        override fun onCompleted() {
            val completed = current ?: return
            current = null
            positionJob?.cancel()
            positionJob = null
            mutableState.value = AudioPlaybackState.Idle
            scope.launch(dispatcher) {
                resolver.cleanup(completed.resolved)
                mutableEvents.emit(AudioPlaybackEvent.Completed(completed.source))
            }
        }

        override fun onInterrupted(error: AudioError) {
            val interrupted = current ?: return
            updatePausedState()
            mutableEvents.tryEmit(AudioPlaybackEvent.Interrupted(interrupted.source, error))
        }

        override fun onError(error: AudioError) {
            val failed = current ?: return
            scope.launch(dispatcher) {
                mutex.withLock { failCurrent(error, failed) }
            }
        }
    }

    private data class CurrentPlayback(
        val source: AudioSource,
        val resolved: ResolvedAudioSource,
    )

    private companion object {
        const val POSITION_UPDATE_INTERVAL_MILLIS = 250L
    }
}
