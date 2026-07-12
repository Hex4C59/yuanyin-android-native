package com.yuanyin.children.core.audio.analysis

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.core.audio.AndroidAudioFileStore
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.PcmAudioFormat
import com.yuanyin.children.core.audio.createPcmWavHeader
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
class PlpExtractorInstrumentedTest {
    @Test
    fun localRewriteMatchesLegacyHtkFeatureMatrixAndCleansOutput() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val store = AndroidAudioFileStore(context)
            val wav = createLegacyGoldenWav(store)
            val extractor = DefaultPlpExtractor(context, store, idFactory = { "golden" })

            val result = extractor.extract(wav) as PlpExtractionResult.Success
            val output = File(result.file.absolutePath).readBytes()
            val reference =
                InstrumentationRegistry.getInstrumentation().context.assets.open("audio/legacy/reference.plp").use {
                    it.readBytes()
                }
            val actualFeatures = decodeCompressedHtk(output)
            val referenceFeatures = decodeCompressedHtk(reference)
            val metrics = comparePlp(referenceFeatures, actualFeatures)

            assertEquals(830, result.file.frameCount)
            assertEquals(14, result.file.dimensionCount)
            assertEquals(referenceFeatures.size, actualFeatures.size)
            assertTrue(
                "PLP drift: rmse=${metrics.rmse}, max=${metrics.maximum}, perDimension=${metrics.perDimension}",
                metrics.rmse < 1e-4 && metrics.maximum < 1e-3,
            )
            assertTrue(extractor.delete(result.file))
            assertFalse(File(result.file.absolutePath).exists())
            assertEquals(AudioOperationResult.Accepted, store.delete(wav))
        }

    private suspend fun createLegacyGoldenWav(store: AndroidAudioFileStore): AudioFile {
        val target =
            (
                store.createTemporary(
                    AudioFilePurpose.AlgorithmIntermediate,
                    AudioContainer.Wav,
                ) as AudioFileResult.Success
            ).file
        val converted = ByteArrayOutputStream()
        InstrumentationRegistry
            .getInstrumentation()
            .context.assets
            .open("audio/legacy/reference-big-endian.pcm")
            .use { input ->
                val buffer = ByteArray(4_096)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    for (index in 0 until count step 2) {
                        val first = buffer[index]
                        buffer[index] = buffer[index + 1]
                        buffer[index + 1] = first
                    }
                    converted.write(buffer)
                }
            }
        File(target.absolutePath).outputStream().use { output ->
            output.write(createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, converted.size().toLong()))
            converted.writeTo(output)
        }
        return target
    }
}
