package com.yuanyin.children.core.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class PcmWavUploadPreparerTest {
    @Test
    fun `writes canonical riff from declared pcm without using path extensions`() =
        runTest {
            val pcm = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
            val source =
                audioFile(
                    "source",
                    AudioFilePurpose.Recording,
                    AudioContainer.RawPcm,
                    absolutePath = "/audio/source.wav",
                )
            val output =
                audioFile(
                    "output",
                    AudioFilePurpose.AlgorithmIntermediate,
                    AudioContainer.Wav,
                    absolutePath = "/audio/output.pcm",
                )
            val store = FakeRehabAudioFileStore(source, pcm.size.toLong(), output)
            val written = ByteArrayOutputStream()
            val preparer =
                PcmWavUploadPreparer(
                    fileStore = store,
                    dispatcher = Dispatchers.Unconfined,
                    inputFactory = { ByteArrayInputStream(pcm) },
                    outputFactory = { written },
                )

            assertEquals(
                AudioFileResult.Success(output),
                preparer.prepare(AudioRecording.fromBytes(source, PcmAudioFormat.SpeechAnalysis, pcm.size.toLong())),
            )

            val bytes = written.toByteArray()
            assertArrayEquals("RIFF".toByteArray(), bytes.copyOfRange(0, 4))
            assertArrayEquals("WAVE".toByteArray(), bytes.copyOfRange(8, 12))
            assertArrayEquals("data".toByteArray(), bytes.copyOfRange(36, 40))
            assertArrayEquals(pcm, bytes.copyOfRange(44, bytes.size))
            assertEquals(52, bytes.size)
        }

    @Test
    fun `rejects a mismatched source and deletes an incomplete output`() =
        runTest {
            val pcm = byteArrayOf(1, 2, 3, 4)
            val source = audioFile("source", AudioFilePurpose.Recording, AudioContainer.RawPcm)
            val output = audioFile("output", AudioFilePurpose.AlgorithmIntermediate, AudioContainer.Wav)
            val mismatchedStore = FakeRehabAudioFileStore(source, 2, output)
            val preparer =
                PcmWavUploadPreparer(
                    mismatchedStore,
                    Dispatchers.Unconfined,
                    inputFactory = { ByteArrayInputStream(pcm) },
                    outputFactory = { ByteArrayOutputStream() },
                )
            assertEquals(
                AudioFileResult.Failure(AudioError.FileIo),
                preparer.prepare(AudioRecording.fromBytes(source, PcmAudioFormat.SpeechAnalysis, pcm.size.toLong())),
            )

            val shortStore = FakeRehabAudioFileStore(source, pcm.size.toLong(), output)
            val shortPreparer =
                PcmWavUploadPreparer(
                    shortStore,
                    Dispatchers.Unconfined,
                    inputFactory = { ByteArrayInputStream(byteArrayOf(1, 2)) },
                    outputFactory = { ByteArrayOutputStream() },
                )
            assertEquals(
                AudioFileResult.Failure(AudioError.FileIo),
                shortPreparer
                    .prepare(
                        AudioRecording.fromBytes(
                            source,
                            PcmAudioFormat.SpeechAnalysis,
                            pcm.size.toLong(),
                        ),
                    ),
            )
            assertEquals(listOf(output), shortStore.deleted)
        }

    private fun audioFile(
        id: String,
        purpose: AudioFilePurpose,
        container: AudioContainer,
        absolutePath: String = "/audio/$id",
    ) = AudioFile(id, absolutePath, purpose, container)
}

private class FakeRehabAudioFileStore(
    private val source: AudioFile,
    private val sourceSize: Long,
    private val output: AudioFile,
) : AudioFileStore {
    val deleted = mutableListOf<AudioFile>()

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult = AudioFileResult.Success(output)

    override suspend fun inspect(file: AudioFile): AudioFileInfoResult =
        AudioFileInfoResult.Success(
            AudioFileInfo(file, if (file == source) sourceSize else 0, 0),
        )

    override suspend fun delete(file: AudioFile): AudioOperationResult {
        deleted += file
        return AudioOperationResult.Accepted
    }

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ) = AudioCleanupResult(0, 0, 0)
}
