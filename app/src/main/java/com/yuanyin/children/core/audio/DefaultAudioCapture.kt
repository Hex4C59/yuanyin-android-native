package com.yuanyin.children.core.audio

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

class DefaultAudioCapture(
    private val fileStore: AudioFileStore,
    private val permissionChecker: AudioPermissionChecker,
    private val driverFactory: AudioRecordDriverFactory,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
    private val outputFactory: (AudioFile) -> OutputStream = { FileOutputStream(it.absolutePath) },
) : InterruptibleAudioCapture {
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow<AudioCaptureState>(AudioCaptureState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioCaptureEvent>(extraBufferCapacity = 1)
    private var activeSession: CaptureSession? = null

    override val state: StateFlow<AudioCaptureState> = mutableState.asStateFlow()
    override val events: Flow<AudioCaptureEvent> = mutableEvents.asSharedFlow()

    override suspend fun start(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ): AudioOperationResult =
        mutex.withLock {
            if (activeSession != null) return@withLock AudioOperationResult.Failure(AudioError.Busy)
            if (!permissionChecker.hasRecordPermission()) {
                return@withLock AudioOperationResult.Failure(AudioError.PermissionDenied)
            }
            if (target.purpose != AudioFilePurpose.Recording || target.container != configuration.container) {
                return@withLock AudioOperationResult.Failure(AudioError.InvalidConfiguration)
            }
            if (fileStore.inspect(target) !is AudioFileInfoResult.Success) {
                return@withLock AudioOperationResult.Failure(AudioError.FileIo)
            }
            mutableState.value = AudioCaptureState.Starting
            val session =
                when (val creation = createSession(target, configuration)) {
                    is SessionCreation.Success -> creation.session
                    is SessionCreation.Failure -> {
                        fileStore.delete(target)
                        mutableState.value = AudioCaptureState.Failed(creation.error)
                        return@withLock AudioOperationResult.Failure(creation.error)
                    }
                }
            activeSession = session
            try {
                session.driver.start()
                mutableState.value = AudioCaptureState.Recording(target, session.startedAtEpochMillis)
                session.job = scope.launch(dispatcher) { recordUntilComplete(session) }
                AudioOperationResult.Accepted
            } catch (_: RuntimeException) {
                activeSession = null
                closeSession(session)
                fileStore.delete(target)
                mutableState.value = AudioCaptureState.Failed(AudioError.DeviceUnavailable)
                AudioOperationResult.Failure(AudioError.DeviceUnavailable)
            }
        }

    override suspend fun stop(): AudioOperationResult {
        val session = claimActiveSession() ?: return AudioOperationResult.Failure(AudioError.InvalidState)
        mutableState.value = AudioCaptureState.Stopping
        stopDriver(session)
        session.job?.cancelAndJoin()
        return finishSession(session)
    }

    override suspend fun cancel(): AudioOperationResult {
        val session = claimActiveSession() ?: return AudioOperationResult.Failure(AudioError.InvalidState)
        stopDriver(session)
        session.job?.cancelAndJoin()
        closeSession(session)
        fileStore.delete(session.target)
        mutableState.value = AudioCaptureState.Idle
        return AudioOperationResult.Accepted
    }

    override suspend fun interrupt(error: AudioError): AudioOperationResult {
        val session = claimActiveSession() ?: return AudioOperationResult.Failure(AudioError.InvalidState)
        stopDriver(session)
        session.job?.cancelAndJoin()
        closeSession(session)
        fileStore.delete(session.target)
        mutableState.value = AudioCaptureState.Failed(error)
        mutableEvents.emit(AudioCaptureEvent.Interrupted(error))
        return AudioOperationResult.Accepted
    }

    private fun createSession(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ): SessionCreation {
        var driver: AudioRecordDriver? = null
        return try {
            val createdDriver =
                driverFactory.create(configuration) { error -> scope.launch { interrupt(error) } }
            driver = createdDriver
            SessionCreation.Success(
                CaptureSession(
                    target = target,
                    configuration = configuration,
                    driver = createdDriver,
                    output = outputFactory(target),
                    startedAtEpochMillis = clock(),
                ),
            )
        } catch (_: SecurityException) {
            driver?.release()
            SessionCreation.Failure(AudioError.PermissionDenied)
        } catch (_: IOException) {
            driver?.release()
            SessionCreation.Failure(AudioError.FileIo)
        } catch (_: Exception) {
            driver?.release()
            SessionCreation.Failure(AudioError.DeviceUnavailable)
        }
    }

    private suspend fun recordUntilComplete(session: CaptureSession) {
        val buffer = ByteArray(session.configuration.bufferSizeBytes)
        val maxBytes = session.configuration.maxByteCount
        try {
            while (session.byteCount < maxBytes) {
                val bytesToRead = minOf(buffer.size.toLong(), maxBytes - session.byteCount).toInt()
                val readBuffer = if (bytesToRead == buffer.size) buffer else ByteArray(bytesToRead)
                val count = session.driver.read(readBuffer)
                check(count > 0) { "AudioRecord read failed: $count" }
                session.output.write(readBuffer, 0, count)
                session.byteCount += count
            }
            if (claimSession(session)) {
                mutableState.value = AudioCaptureState.Stopping
                stopDriver(session)
                val result = finishSession(session)
                if (result is AudioOperationResult.RecordingReady) {
                    mutableEvents.emit(AudioCaptureEvent.Completed(result.recording))
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (claimSession(session)) {
                closeSession(session)
                fileStore.delete(session.target)
                mutableState.value = AudioCaptureState.Failed(AudioError.FileIo)
                mutableEvents.emit(AudioCaptureEvent.Interrupted(AudioError.FileIo))
            }
        }
    }

    private suspend fun finishSession(session: CaptureSession): AudioOperationResult =
        try {
            session.output.flush()
            closeSession(session)
            val recording =
                AudioRecording.fromBytes(
                    file = session.target,
                    format = session.configuration.format,
                    byteCount = session.byteCount,
                )
            mutableState.value = AudioCaptureState.Idle
            AudioOperationResult.RecordingReady(recording)
        } catch (_: Exception) {
            closeSession(session)
            fileStore.delete(session.target)
            mutableState.value = AudioCaptureState.Failed(AudioError.FileIo)
            AudioOperationResult.Failure(AudioError.FileIo)
        }

    private suspend fun claimActiveSession(): CaptureSession? =
        mutex.withLock {
            activeSession?.also { activeSession = null }
        }

    private suspend fun claimSession(session: CaptureSession): Boolean =
        mutex.withLock {
            if (activeSession !== session) return@withLock false
            activeSession = null
            true
        }

    private fun stopDriver(session: CaptureSession) {
        runCatching { session.driver.stop() }
    }

    private fun closeSession(session: CaptureSession) {
        runCatching { session.output.close() }
        runCatching { session.driver.release() }
    }

    private val AudioCaptureConfiguration.maxByteCount: Long
        get() = format.sampleRateHz.toLong() * format.bytesPerFrame * maxDurationMillis / 1_000

    private data class CaptureSession(
        val target: AudioFile,
        val configuration: AudioCaptureConfiguration,
        val driver: AudioRecordDriver,
        val output: OutputStream,
        val startedAtEpochMillis: Long,
        var byteCount: Long = 0,
        var job: Job? = null,
    )

    private sealed interface SessionCreation {
        data class Success(
            val session: CaptureSession,
        ) : SessionCreation

        data class Failure(
            val error: AudioError,
        ) : SessionCreation
    }
}
