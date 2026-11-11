package com.yuanyin.children.rehab.ui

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
import com.yuanyin.children.core.audio.InterruptibleAudioCapture
import com.yuanyin.children.core.audio.PcmAudioFormat
import com.yuanyin.children.core.audio.WavUploadPreparer
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.rehab.data.RehabReferenceAudio
import com.yuanyin.children.rehab.data.RehabRepository
import com.yuanyin.children.rehab.data.RehabUploadResult
import com.yuanyin.children.rehab.model.RehabVowel
import com.yuanyin.children.rehab.motionFixture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RehabViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeRehabRepository
    private lateinit var capture: FakeRehabCapture
    private lateinit var store: FakeRehabFileStore
    private lateinit var preparer: FakeWavPreparer
    private lateinit var viewModel: RehabViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeRehabRepository()
        capture = FakeRehabCapture()
        store = FakeRehabFileStore()
        preparer = FakeWavPreparer()
        viewModel = RehabViewModel(repository, capture, store, preparer, now = { 100_000_000L })
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `requires the demonstration and records with the three second format`() =
        runTest(dispatcher) {
            viewModel.startRecording()
            advanceUntilIdle()
            assertEquals(RehabMessage.CompleteDemoFirst, viewModel.uiState.value.message)
            assertEquals(null, capture.configuration)

            viewModel.markDemoCompleted()
            viewModel.startRecording()
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isRecording)
            assertEquals(PcmAudioFormat.SpeechAnalysis, capture.configuration?.format)
            assertEquals(AudioContainer.RawPcm, capture.configuration?.container)
            assertEquals(3_000L, capture.configuration?.maxDurationMillis)
        }

    @Test
    fun `manual stop prepares wav uploads once and retains replay audio until leaving`() =
        runTest(dispatcher) {
            repository.result = RehabUploadResult.Success(motionFixture())
            viewModel.markDemoCompleted()
            viewModel.startRecording()
            advanceUntilIdle()
            capture.stopResult = AudioOperationResult.RecordingReady(recording(store.rawFile))

            viewModel.stopRecording()
            advanceUntilIdle()

            assertEquals(
                "job-a",
                viewModel.uiState.value.currentMotionResult
                    ?.jobId,
            )
            assertFalse(viewModel.uiState.value.hasPendingUpload)
            assertEquals(listOf(RehabVowel.A), repository.vowels)
            assertTrue(store.deleted.contains(store.rawFile))
            assertFalse(store.deleted.contains(store.wavFile))
            assertEquals(RehabVowel.O, viewModel.uiState.value.nextVowel)

            viewModel.advanceToNextVowel()
            assertEquals(RehabVowel.O, viewModel.uiState.value.currentVowel)
            viewModel.selectVowel(RehabVowel.E)
            assertEquals(RehabVowel.O, viewModel.uiState.value.currentVowel)
            viewModel.selectVowel(RehabVowel.A)
            assertEquals(RehabVowel.A, viewModel.uiState.value.currentVowel)

            viewModel.leaveScreen()
            advanceUntilIdle()
            assertTrue(store.deleted.contains(store.wavFile))
            assertTrue(
                viewModel.uiState.value.completedMotions
                    .isEmpty(),
            )
            assertTrue(
                viewModel.uiState.value.demoCompletedVowels
                    .isEmpty(),
            )
            assertEquals(RehabVowel.A, viewModel.uiState.value.currentVowel)
        }

    @Test
    fun `record start locks input before asynchronous audio work begins`() =
        runTest(dispatcher) {
            viewModel.markDemoCompleted()
            viewModel.startRecording()
            assertTrue(viewModel.uiState.value.isPreparingUpload)
            assertFalse(viewModel.uiState.value.canRecord)
            assertFalse(viewModel.uiState.value.canSelectVowel(RehabVowel.O))
            viewModel.startRecording()
            advanceUntilIdle()
            assertEquals(1, capture.startCount)
            assertTrue(viewModel.uiState.value.isRecording)
        }

    @Test
    fun `failed upload retains only wav and retries after explicit action`() =
        runTest(dispatcher) {
            repository.result = RehabUploadResult.Failure(AppError.Timeout)
            viewModel.markDemoCompleted()
            viewModel.startRecording()
            advanceUntilIdle()
            capture.stopResult = AudioOperationResult.RecordingReady(recording(store.rawFile))
            viewModel.stopRecording()
            advanceUntilIdle()

            assertEquals(RehabMessage.Timeout, viewModel.uiState.value.message)
            assertTrue(viewModel.uiState.value.canRetry)
            assertFalse(store.deleted.contains(store.wavFile))

            repository.result = RehabUploadResult.Success(motionFixture())
            viewModel.retryUpload()
            advanceUntilIdle()
            assertEquals(2, repository.vowels.size)
            assertEquals(
                "job-a",
                viewModel.uiState.value.currentMotionResult
                    ?.jobId,
            )
            assertFalse(store.deleted.contains(store.wavFile))
        }

    @Test
    fun `ending the authenticated session cancels an in-flight upload`() =
        runTest(dispatcher) {
            repository.uploadGate = CompletableDeferred()
            repository.result = RehabUploadResult.Success(motionFixture())
            viewModel.markDemoCompleted()
            viewModel.startRecording()
            advanceUntilIdle()
            capture.stopResult = AudioOperationResult.RecordingReady(recording(store.rawFile))

            viewModel.stopRecording()
            runCurrent()
            assertTrue(viewModel.uiState.value.isUploading)

            viewModel.cancelSessionWork().join()
            runCurrent()

            assertTrue(repository.uploadCancelled)
            assertEquals(null, viewModel.uiState.value.currentMotionResult)
        }

    @Test
    fun `short recording is discarded and requires a new recording`() =
        runTest(dispatcher) {
            repository.result =
                RehabUploadResult.Rejected(
                    errorCode = "err_audio_too_short",
                    message = "有效发音时长不足",
                    httpStatus = 200,
                )
            viewModel.markDemoCompleted()
            viewModel.startRecording()
            advanceUntilIdle()
            capture.stopResult = AudioOperationResult.RecordingReady(recording(store.rawFile))

            viewModel.stopRecording()
            advanceUntilIdle()

            assertEquals(RehabMessage.RecordingTooShort, viewModel.uiState.value.message)
            assertFalse(viewModel.uiState.value.hasPendingUpload)
            assertFalse(viewModel.uiState.value.canRetry)
            assertTrue(viewModel.uiState.value.canRecord)
            assertTrue(store.deleted.contains(store.wavFile))
        }

    @Test
    fun `native playback completion unlocks capture and replay files are cleared on leave`() =
        runTest(dispatcher) {
            val playback = FakeRehabPlayback()
            val reference =
                AudioFile("reference-a", "/audio/reference-a.wav", AudioFilePurpose.PlaybackCache, AudioContainer.Wav)
            val model =
                RehabViewModel(
                    repository,
                    capture,
                    store,
                    preparer,
                    audioPlayback = playback,
                    referenceAudio = RehabReferenceAudio { AudioFileResult.Success(reference) },
                )
            runCurrent()
            model.onPlaybackAction(RehabPlaybackAction.Reference)
            advanceUntilIdle()
            assertEquals(AudioSource.Local(reference), playback.source)
            assertFalse(model.uiState.value.canRecord)

            playback.advanceTo(600)
            runCurrent()
            assertEquals(600L, model.uiState.value.playbackPositionMillis)
            playback.complete()
            runCurrent()
            assertTrue(model.uiState.value.canRecord)

            repository.result = RehabUploadResult.Success(motionFixture())
            model.startRecording()
            advanceUntilIdle()
            capture.stopResult = AudioOperationResult.RecordingReady(recording(store.rawFile))
            model.stopRecording()
            advanceUntilIdle()
            model.onPlaybackAction(RehabPlaybackAction.Recording)
            advanceUntilIdle()
            assertEquals(AudioSource.Local(store.wavFile), playback.source)
            assertFalse(model.uiState.value.isReferencePlayback)

            model.leaveScreen()
            advanceUntilIdle()
            assertTrue(store.deleted.containsAll(listOf(reference, store.wavFile)))
            assertFalse(model.uiState.value.isPlaying)
            assertTrue(
                model.uiState.value.completedMotions
                    .isEmpty(),
            )
        }

    @Test
    fun `permission denial and background interruption stay explicit`() =
        runTest(dispatcher) {
            viewModel.reportPermissionDenied()
            assertEquals(RehabMessage.PermissionDenied, viewModel.uiState.value.message)

            viewModel.markDemoCompleted()
            viewModel.startRecording()
            advanceUntilIdle()
            capture.emitInterrupted(AudioError.AppBackgrounded)
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRecording)
            assertEquals(RehabMessage.RecordingInterrupted, viewModel.uiState.value.message)
        }

    private fun recording(file: AudioFile) = AudioRecording.fromBytes(file, PcmAudioFormat.SpeechAnalysis, 32_000)
}

private class FakeRehabPlayback : AudioPlayback {
    private val mutableState = MutableStateFlow<AudioPlaybackState>(AudioPlaybackState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioPlaybackEvent>(extraBufferCapacity = 1)
    override val state: StateFlow<AudioPlaybackState> = mutableState
    override val events: Flow<AudioPlaybackEvent> = mutableEvents
    var source: AudioSource? = null

    override suspend fun play(source: AudioSource): AudioOperationResult {
        this.source = source
        mutableState.value = AudioPlaybackState.Playing(source, 0, 1_180)
        return AudioOperationResult.Accepted
    }

    fun advanceTo(position: Long) {
        mutableState.value = AudioPlaybackState.Playing(requireNotNull(source), position, 1_180)
    }

    suspend fun complete() {
        mutableState.value = AudioPlaybackState.Idle
        mutableEvents.emit(AudioPlaybackEvent.Completed(requireNotNull(source)))
    }

    override suspend fun pause(): AudioOperationResult = AudioOperationResult.Accepted

    override suspend fun resume(): AudioOperationResult = AudioOperationResult.Accepted

    override suspend fun seekTo(positionMillis: Long): AudioOperationResult = AudioOperationResult.Accepted

    override suspend fun stop(): AudioOperationResult {
        mutableState.value = AudioPlaybackState.Idle
        return AudioOperationResult.Accepted
    }

    override suspend fun clearCache(): AudioOperationResult = AudioOperationResult.Accepted

    override fun release() = Unit
}

private class FakeRehabRepository : RehabRepository {
    var result: RehabUploadResult = RehabUploadResult.InvalidResponse
    var uploadGate: CompletableDeferred<Unit>? = null
    var uploadCancelled = false
    val vowels = mutableListOf<RehabVowel>()

    override suspend fun upload(
        vowel: RehabVowel,
        wavFile: AudioFile,
    ): RehabUploadResult {
        vowels += vowel
        try {
            uploadGate?.await()
        } catch (cancellation: CancellationException) {
            uploadCancelled = true
            throw cancellation
        }
        return result
    }
}

private class FakeRehabCapture : InterruptibleAudioCapture {
    private val mutableState = MutableStateFlow<AudioCaptureState>(AudioCaptureState.Idle)
    private val mutableEvents = MutableSharedFlow<AudioCaptureEvent>(extraBufferCapacity = 1)
    override val state: StateFlow<AudioCaptureState> = mutableState
    override val events: Flow<AudioCaptureEvent> = mutableEvents
    var configuration: AudioCaptureConfiguration? = null
    var startCount = 0
    var stopResult: AudioOperationResult = AudioOperationResult.Failure(AudioError.InvalidState)

    override suspend fun start(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ): AudioOperationResult {
        startCount++
        this.configuration = configuration
        return AudioOperationResult.Accepted
    }

    override suspend fun stop(): AudioOperationResult = stopResult

    override suspend fun cancel(): AudioOperationResult = AudioOperationResult.Accepted

    override suspend fun interrupt(error: AudioError): AudioOperationResult = AudioOperationResult.Accepted

    suspend fun emitInterrupted(error: AudioError) {
        mutableEvents.emit(AudioCaptureEvent.Interrupted(error))
    }
}

private class FakeRehabFileStore : AudioFileStore {
    val rawFile = AudioFile("rehab-raw", "/audio/rehab.raw", AudioFilePurpose.Recording, AudioContainer.RawPcm)
    val wavFile =
        AudioFile(
            "rehab-wav",
            "/audio/rehab.wav",
            AudioFilePurpose.AlgorithmIntermediate,
            AudioContainer.Wav,
        )
    val deleted = mutableListOf<AudioFile>()

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult = AudioFileResult.Success(if (container == AudioContainer.RawPcm) rawFile else wavFile)

    override suspend fun inspect(file: AudioFile): AudioFileInfoResult =
        AudioFileInfoResult.Success(AudioFileInfo(file, 0, 0))

    override suspend fun delete(file: AudioFile): AudioOperationResult {
        deleted += file
        return AudioOperationResult.Accepted
    }

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ) = AudioCleanupResult(0, 0, 0)
}

private class FakeWavPreparer : WavUploadPreparer {
    override suspend fun prepare(recording: AudioRecording): AudioFileResult =
        AudioFileResult.Success(
            AudioFile(
                "rehab-wav",
                "/audio/rehab.wav",
                AudioFilePurpose.AlgorithmIntermediate,
                AudioContainer.Wav,
            ),
        )
}
