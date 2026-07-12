package com.yuanyin.children.core.audio.analysis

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class DefaultVoiceAnalyzerTest {
    @Test
    fun `five methods map native values into typed results`() =
        runTest {
            val bindings = FakeBindings()
            val fixture = fixture(bindings)

            assertEquals(
                VoiceAnalysisResult.Success(SilenceDetection(1, true, 0.1f, 7.6f)),
                fixture.analyzer.detectSilence(wav()),
            )
            assertEquals(VoiceAnalysisResult.Success(VoicePitchHz(135.14)), fixture.analyzer.detectPitch(wav()))
            assertEquals(
                VoiceAnalysisResult.Success(VoiceDurationSeconds(7.55)),
                fixture.analyzer.detectDuration(wav()),
            )
            assertEquals(VoiceAnalysisResult.Success(VoiceStrength(84.9)), fixture.analyzer.detectStrength(wav()))
            assertEquals(VoiceAnalysisResult.Success(VoiceTone(1)), fixture.analyzer.detectTone(wav()))
            assertEquals(listOf("silence", "pitch", "duration", "strength", "tone"), bindings.calls)
            assertFalse(fixture.feature.exists())
            assertFalse(fixture.scaled.exists())
        }

    @Test
    fun `native status is preserved and mapped`() =
        runTest {
            val bindings = FakeBindings(pitch = doubleArrayOf(-1003.0, 0.0))
            val result = fixture(bindings).analyzer.detectPitch(wav())

            assertEquals(
                VoiceAnalysisResult.Failure(VoiceAnalysisError.InvalidWav, nativeCode = -1003),
                result,
            )
        }

    @Test
    fun `non wav and unavailable input are rejected before native call`() =
        runTest {
            val bindings = FakeBindings()
            val fixture = fixture(bindings, available = false)

            assertEquals(
                VoiceAnalysisResult.Failure(VoiceAnalysisError.FileUnavailable),
                fixture.analyzer.detectPitch(wav()),
            )
            assertEquals(
                VoiceAnalysisResult.Failure(VoiceAnalysisError.FileUnavailable),
                fixture.analyzer.detectPitch(wav().copy(container = AudioContainer.RawPcm)),
            )
            assertTrue(bindings.calls.isEmpty())
        }

    @Test
    fun `wav structure and format errors are rejected before native call`() =
        runTest {
            listOf(
                AnalysisWavValidationError.InvalidWav to VoiceAnalysisError.InvalidWav,
                AnalysisWavValidationError.UnsupportedFormat to VoiceAnalysisError.UnsupportedFormat,
            ).forEach { (validationError, expected) ->
                val bindings = FakeBindings()
                val fixture = fixture(bindings, validationError = validationError)

                assertEquals(
                    VoiceAnalysisResult.Failure(expected),
                    fixture.analyzer.detectPitch(wav()),
                )
                assertTrue(bindings.calls.isEmpty())
            }
        }

    @Test
    fun `concurrent calls are serialized`() =
        runTest {
            val active = AtomicInteger()
            val maximum = AtomicInteger()
            val bindings =
                FakeBindings(
                    onCall = {
                        val current = active.incrementAndGet()
                        maximum.updateAndGet { previous -> maxOf(previous, current) }
                        Thread.sleep(40)
                        active.decrementAndGet()
                    },
                )
            val analyzer = fixture(bindings, dispatcher = Dispatchers.Default).analyzer

            val pitch = async { analyzer.detectPitch(wav()) }
            val duration = async { analyzer.detectDuration(wav()) }
            pitch.await()
            duration.await()

            assertEquals(1, maximum.get())
        }

    @Test
    fun `binding failure is controlled and tone work files are cleaned`() =
        runTest {
            val fixture = fixture(FakeBindings(onCall = { error("native binding failed") }))

            assertEquals(
                VoiceAnalysisResult.Failure(VoiceAnalysisError.NativeFailure),
                fixture.analyzer.detectTone(wav()),
            )
            assertFalse(fixture.feature.exists())
            assertFalse(fixture.scaled.exists())
        }

    private fun fixture(
        bindings: FakeBindings,
        available: Boolean = true,
        dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
        validationError: AnalysisWavValidationError? = null,
    ): Fixture {
        val feature = File.createTempFile("voice-feature", ".txt").apply { delete() }
        val scaled = File.createTempFile("voice-scaled", ".txt").apply { delete() }
        val toneFiles =
            object : ToneAnalysisFiles {
                override suspend fun resources() = ToneResources(File("/model/rang"), File("/model/tone.model"))

                override fun createWorkFiles() = ToneWorkFiles(feature, scaled)
            }
        return Fixture(
            analyzer =
                DefaultVoiceAnalyzer(
                    fileStore = FakeFileStore(available),
                    bindings = bindings,
                    toneFiles = toneFiles,
                    dispatcher = dispatcher,
                    wavValidator = { validationError },
                ),
            feature = feature,
            scaled = scaled,
        )
    }

    private fun wav() =
        AudioFile(
            id = "golden",
            absolutePath = "/cache/audio/golden.wav",
            purpose = AudioFilePurpose.AlgorithmIntermediate,
            container = AudioContainer.Wav,
        )

    private data class Fixture(
        val analyzer: VoiceAnalyzer,
        val feature: File,
        val scaled: File,
    )
}

private class FakeBindings(
    private val pitch: DoubleArray = doubleArrayOf(0.0, 135.14),
    private val onCall: () -> Unit = {},
) : NativeVoiceAnalysisBindings {
    val calls = mutableListOf<String>()

    override fun detectSilence(path: String) = called("silence", doubleArrayOf(0.0, 1.0, 0.1, 7.6))

    override fun detectPitch(path: String) = called("pitch", pitch)

    override fun detectDuration(path: String) = called("duration", doubleArrayOf(0.0, 7.55))

    override fun detectStrength(path: String) = called("strength", doubleArrayOf(0.0, 84.9))

    override fun detectTone(
        path: String,
        rangePath: String,
        featurePath: String,
        scaledPath: String,
        modelPath: String,
    ): IntArray {
        calls += "tone"
        onCall()
        File(featurePath).writeText("feature")
        File(scaledPath).writeText("scaled")
        return intArrayOf(0, 1)
    }

    private fun called(
        name: String,
        result: DoubleArray,
    ): DoubleArray {
        calls += name
        onCall()
        return result
    }
}

private class FakeFileStore(
    private val available: Boolean,
) : AudioFileStore {
    override suspend fun inspect(file: AudioFile): AudioFileInfoResult =
        if (available) {
            AudioFileInfoResult.Success(AudioFileInfo(file, sizeBytes = 266_284, createdAtEpochMillis = 1))
        } else {
            AudioFileInfoResult.Failure(AudioError.FileIo)
        }

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult = AudioFileResult.Failure(AudioError.FileIo)

    override suspend fun delete(file: AudioFile) = AudioOperationResult.Accepted

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ) = AudioCleanupResult(0, 0, 0)
}
