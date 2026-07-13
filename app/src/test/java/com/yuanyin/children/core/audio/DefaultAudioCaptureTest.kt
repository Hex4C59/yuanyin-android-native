package com.yuanyin.children.core.audio

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAudioCaptureTest {
    @Test
    fun `normalizes signed little endian pcm into a bounded input level`() {
        assertEquals(0, normalizedPcm16LevelPercent(ByteArray(8), 8))

        val fullScale =
            byteArrayOf(
                0xFF.toByte(),
                0x7F,
                0x00,
                0x80.toByte(),
            )

        assertTrue(normalizedPcm16LevelPercent(fullScale, fullScale.size) in 95..100)
        assertEquals(0, normalizedPcm16LevelPercent(fullScale, 0))

        val controlledBreathLevel = byteArrayOf(0x00, 0x01, 0x00, 0x01)
        val quietNoiseLevel = byteArrayOf(0x10, 0x00, 0x10, 0x00)
        assertTrue(normalizedPcm16LevelPercent(controlledBreathLevel, controlledBreathLevel.size) in 50..60)
        assertTrue(normalizedPcm16LevelPercent(quietNoiseLevel, quietNoiseLevel.size) < 45)
    }

    @Test
    fun `automatic completion writes exact bounded pcm and emits recording`() =
        runTest {
            val fixture = fixture()
            val completed = async { fixture.capture.events.first() }
            runCurrent()

            assertEquals(AudioOperationResult.Accepted, fixture.capture.start(recordingFile(), shortConfiguration()))
            advanceUntilIdle()

            val event = completed.await() as AudioCaptureEvent.Completed
            assertEquals(3_200, event.recording.byteCount)
            assertEquals(100, event.recording.durationMillis)
            assertEquals(AudioCaptureState.Idle, fixture.capture.state.value)
            assertEquals(0, fixture.capture.inputLevelPercent.value)
            assertEquals(3_200, fixture.output.size())
            assertArrayEquals(ByteArray(3_200) { 0x2A }, fixture.output.toByteArray())
            assertTrue(fixture.driver.stopped)
            assertTrue(fixture.driver.released)
        }

    @Test
    fun `identical pcm buffers emit distinct input level samples`() =
        runTest {
            val fixture = fixture()
            val samples =
                async {
                    fixture.capture.inputLevelSamples
                        .take(3)
                        .toList()
                }
            runCurrent()

            assertEquals(AudioOperationResult.Accepted, fixture.capture.start(recordingFile(), shortConfiguration()))
            advanceUntilIdle()

            val emittedSamples = samples.await()
            assertEquals(3, emittedSamples.size)
            assertEquals(1, emittedSamples.distinct().size)
        }

    @Test
    fun `manual stop rejects an empty recording`() =
        runTest {
            val fixture = fixture()

            assertEquals(AudioOperationResult.Accepted, fixture.capture.start(recordingFile(), shortConfiguration()))
            val result = fixture.capture.stop()

            assertEquals(AudioOperationResult.Failure(AudioError.FileIo), result)
            assertEquals(AudioCaptureState.Failed(AudioError.FileIo), fixture.capture.state.value)
            assertEquals(listOf("recording_1"), fixture.fileStore.deletedIds)
            assertTrue(fixture.driver.stopped)
            assertTrue(fixture.driver.released)
        }

    @Test
    fun `missing permission rejects capture before opening device`() =
        runTest {
            val fixture = fixture(hasPermission = false)

            assertEquals(
                AudioOperationResult.Failure(AudioError.PermissionDenied),
                fixture.capture.start(recordingFile(), shortConfiguration()),
            )
            assertFalse(fixture.driver.started)
            assertEquals(AudioCaptureState.Idle, fixture.capture.state.value)
        }

    @Test
    fun `target outside audio file store is rejected before opening device`() =
        runTest {
            val fixture = fixture(ownsTarget = false)

            assertEquals(
                AudioOperationResult.Failure(AudioError.FileIo),
                fixture.capture.start(recordingFile(), shortConfiguration()),
            )
            assertFalse(fixture.driver.started)
        }

    @Test
    fun `permission revoked while opening device is mapped and target is cleaned`() =
        runTest {
            val fixture = fixture(driverFailure = SecurityException("revoked"))

            assertEquals(
                AudioOperationResult.Failure(AudioError.PermissionDenied),
                fixture.capture.start(recordingFile(), shortConfiguration()),
            )
            assertEquals(AudioCaptureState.Failed(AudioError.PermissionDenied), fixture.capture.state.value)
            assertEquals(listOf("recording_1"), fixture.fileStore.deletedIds)
        }

    @Test
    fun `second start is rejected while recording`() =
        runTest {
            val fixture = fixture()

            assertEquals(AudioOperationResult.Accepted, fixture.capture.start(recordingFile(), shortConfiguration()))
            assertEquals(
                AudioOperationResult.Failure(AudioError.Busy),
                fixture.capture.start(recordingFile(id = "recording_2"), shortConfiguration()),
            )
            fixture.capture.cancel()
        }

    @Test
    fun `interruption removes partial file and emits controlled reason`() =
        runTest {
            val fixture = fixture()
            val interrupted = async { fixture.capture.events.first() }
            runCurrent()
            fixture.capture.start(recordingFile(), shortConfiguration())

            assertEquals(AudioOperationResult.Accepted, fixture.capture.interrupt(AudioError.InputDeviceChanged))

            assertEquals(
                AudioCaptureEvent.Interrupted(AudioError.InputDeviceChanged),
                interrupted.await(),
            )
            assertEquals(AudioCaptureState.Failed(AudioError.InputDeviceChanged), fixture.capture.state.value)
            assertEquals(listOf("recording_1"), fixture.fileStore.deletedIds)
        }

    @Test
    fun `read failure removes partial file and resets input level`() =
        runTest {
            val fixture = fixture(readFailureAfter = 1)
            val interrupted = async { fixture.capture.events.first() }
            runCurrent()

            assertEquals(AudioOperationResult.Accepted, fixture.capture.start(recordingFile(), shortConfiguration()))
            advanceUntilIdle()

            assertEquals(AudioCaptureEvent.Interrupted(AudioError.FileIo), interrupted.await())
            assertEquals(AudioCaptureState.Failed(AudioError.FileIo), fixture.capture.state.value)
            assertEquals(0, fixture.capture.inputLevelPercent.value)
            assertEquals(listOf("recording_1"), fixture.fileStore.deletedIds)
        }

    @Test
    fun `visible boundary interrupts recording when host stops`() =
        runTest {
            val capture = BoundaryFakeAudioCapture()
            val boundary = VisibleAudioCaptureBoundary(capture, this)

            boundary.onStop(
                object : LifecycleOwner {
                    override val lifecycle: Lifecycle
                        get() = error("Not used")
                },
            )
            advanceUntilIdle()

            assertEquals(listOf(AudioError.AppBackgrounded), capture.interruptions)
        }

    private fun TestScope.fixture(
        hasPermission: Boolean = true,
        ownsTarget: Boolean = true,
        driverFailure: Throwable? = null,
        readFailureAfter: Int? = null,
    ): Fixture {
        val driver = FakeAudioRecordDriver(readFailureAfter)
        val fileStore = FakeAudioFileStore(ownsTarget)
        val output = ByteArrayOutputStream()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val capture =
            DefaultAudioCapture(
                fileStore = fileStore,
                permissionChecker = AudioPermissionChecker { hasPermission },
                driverFactory =
                    AudioRecordDriverFactory { _, _ ->
                        driverFailure?.let { throw it }
                        driver
                    },
                scope = backgroundScope,
                dispatcher = dispatcher,
                clock = { 123L },
                outputFactory = { output },
            )
        return Fixture(capture, driver, fileStore, output)
    }

    private fun shortConfiguration() =
        AudioCaptureConfiguration(
            format = PcmAudioFormat.SpeechAnalysis,
            container = AudioContainer.RawPcm,
            bufferSizeBytes = 1_024,
            maxDurationMillis = 100,
        )

    private fun recordingFile(id: String = "recording_1") =
        AudioFile(
            id = id,
            absolutePath = "/cache/audio/$id.pcm",
            purpose = AudioFilePurpose.Recording,
            container = AudioContainer.RawPcm,
        )

    private data class Fixture(
        val capture: DefaultAudioCapture,
        val driver: FakeAudioRecordDriver,
        val fileStore: FakeAudioFileStore,
        val output: ByteArrayOutputStream,
    )
}

private class BoundaryFakeAudioCapture : InterruptibleAudioCapture {
    private val mutableState =
        MutableStateFlow<AudioCaptureState>(
            AudioCaptureState.Recording(
                target =
                    AudioFile(
                        id = "boundary",
                        absolutePath = "/cache/audio/boundary.pcm",
                        purpose = AudioFilePurpose.Recording,
                        container = AudioContainer.RawPcm,
                    ),
                startedAtEpochMillis = 1,
            ),
        )
    val interruptions = mutableListOf<AudioError>()

    override val state: StateFlow<AudioCaptureState> = mutableState
    override val events: Flow<AudioCaptureEvent> = emptyFlow()

    override suspend fun start(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ): AudioOperationResult = error("Not used")

    override suspend fun stop(): AudioOperationResult = error("Not used")

    override suspend fun cancel(): AudioOperationResult = error("Not used")

    override suspend fun interrupt(error: AudioError): AudioOperationResult {
        interruptions += error
        return AudioOperationResult.Accepted
    }
}

private class FakeAudioRecordDriver(
    private val readFailureAfter: Int? = null,
) : AudioRecordDriver {
    var started = false
    var stopped = false
    var released = false
    private var readCount = 0

    override fun start() {
        started = true
    }

    override fun read(buffer: ByteArray): Int {
        if (readFailureAfter != null && readCount >= readFailureAfter) error("read failed")
        readCount += 1
        buffer.fill(0x2A)
        return buffer.size
    }

    override fun stop() {
        stopped = true
    }

    override fun release() {
        released = true
    }
}

private class FakeAudioFileStore(
    private val ownsTarget: Boolean = true,
) : AudioFileStore {
    val deletedIds = mutableListOf<String>()

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult = error("Not used")

    override suspend fun inspect(file: AudioFile): AudioFileInfoResult =
        if (ownsTarget) {
            AudioFileInfoResult.Success(
                AudioFileInfo(
                    file = file,
                    sizeBytes = 0,
                    createdAtEpochMillis = 1,
                ),
            )
        } else {
            AudioFileInfoResult.Failure(AudioError.FileIo)
        }

    override suspend fun delete(file: AudioFile): AudioOperationResult {
        deletedIds += file.id
        return AudioOperationResult.Accepted
    }

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ): AudioCleanupResult = error("Not used")
}
