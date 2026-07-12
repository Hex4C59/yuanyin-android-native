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

@RunWith(AndroidJUnit4::class)
class AndroidAudioFileStoreInstrumentedTest {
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
