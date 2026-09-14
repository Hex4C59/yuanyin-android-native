package com.yuanyin.children.core.audio

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class AndroidAudioFileStoreInstrumentedTest {
    @Test
    fun rawPcmIsWrappedAsTemporaryWavAndCleanedAfterPlayback() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            val store = AndroidAudioFileStore(context)
            val raw =
                (
                    store.createTemporary(
                        AudioFilePurpose.Recording,
                        AudioContainer.RawPcm,
                    ) as AudioFileResult.Success
                ).file
            File(raw.absolutePath).writeBytes(ByteArray(32_000) { index -> (index % 127).toByte() })
            val resolver = DefaultAudioSourceResolver(store)

            val resolved = resolver.resolve(AudioSource.Local(raw)) as AudioSourceResolutionResult.Success
            val generated = checkNotNull(resolved.source.generatedFile)
            val wav = File(generated.absolutePath)
            val bytes = wav.readBytes()
            assertEquals(32_044, bytes.size)
            assertEquals("RIFF", bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII))
            assertEquals(32_000, ByteBuffer.wrap(bytes, 40, 4).order(ByteOrder.LITTLE_ENDIAN).int)
            assertTrue(bytes.copyOfRange(44, bytes.size).contentEquals(File(raw.absolutePath).readBytes()))

            resolver.cleanup(resolved.source)
            assertFalse(wav.exists())
            assertEquals(AudioOperationResult.Accepted, store.delete(raw))
        }

    @Test
    fun temporaryFileIsPrivateInspectableAndCleanedByPurpose() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            val id = "p52_${System.nanoTime()}"
            val store = AndroidAudioFileStore(context, clock = { 10_000L }, idFactory = { id })

            val created =
                store.createTemporary(AudioFilePurpose.Recording, AudioContainer.RawPcm) as AudioFileResult.Success
            val localFile = File(created.file.absolutePath)
            assertTrue(localFile.canonicalPath.startsWith(File(context.cacheDir, "audio").canonicalPath))
            assertTrue(localFile.name.endsWith(".pcm"))
            localFile.writeBytes(ByteArray(32_000) { 7 })
            localFile.setLastModified(100L)

            val inspected = store.inspect(created.file) as AudioFileInfoResult.Success
            assertEquals(32_000, inspected.info.sizeBytes)
            val cleanup = store.clearExpired(AudioFilePurpose.Recording, createdBeforeEpochMillis = 1_000L)
            assertEquals(AudioCleanupResult(deletedFiles = 1, reclaimedBytes = 32_000, failedFiles = 0), cleanup)
            assertFalse(localFile.exists())
        }

    @Test
    fun sessionCleanupDeletesRecordingAndAlgorithmFilesButKeepsPlaybackCache() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            val store = AndroidAudioFileStore(context)
            val recording =
                store.createTemporary(AudioFilePurpose.Recording, AudioContainer.RawPcm) as AudioFileResult.Success
            val algorithm =
                store.createTemporary(AudioFilePurpose.AlgorithmIntermediate, AudioContainer.Wav) as
                    AudioFileResult.Success
            val playback =
                store.createTemporary(AudioFilePurpose.PlaybackCache, AudioContainer.Wav) as AudioFileResult.Success
            listOf(recording.file, algorithm.file, playback.file).forEach { file ->
                File(file.absolutePath).writeBytes(ByteArray(64) { 1 })
            }

            val result =
                store.clearTemporary(
                    setOf(AudioFilePurpose.Recording, AudioFilePurpose.AlgorithmIntermediate),
                )

            assertEquals(2, result.deletedFiles)
            assertEquals(0, result.failedFiles)
            assertFalse(File(recording.file.absolutePath).exists())
            assertFalse(File(algorithm.file.absolutePath).exists())
            assertTrue(File(playback.file.absolutePath).exists())
            assertEquals(AudioOperationResult.Accepted, store.delete(playback.file))
        }

    @Test
    fun deleteRejectsFileOutsideOwnedAudioDirectory() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            val outside = File(context.cacheDir, "outside.pcm").apply { writeBytes(byteArrayOf(1, 2)) }
            val store = AndroidAudioFileStore(context)
            val foreignFile =
                AudioFile(
                    id = "outside",
                    absolutePath = outside.absolutePath,
                    purpose = AudioFilePurpose.Recording,
                    container = AudioContainer.RawPcm,
                )

            assertEquals(AudioOperationResult.Failure(AudioError.FileIo), store.delete(foreignFile))
            assertTrue(outside.exists())
            assertTrue(outside.delete())
        }
}
