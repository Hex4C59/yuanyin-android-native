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
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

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
            val metrics = compare(referenceFeatures, actualFeatures)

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

    private fun decodeCompressedHtk(bytes: ByteArray): List<FloatArray> {
        val input = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val frames = input.int - 4
        assertEquals(100_000, input.int)
        val sampleSize = input.short.toInt() and 0xFFFF
        assertEquals(0x344B, input.short.toInt() and 0xFFFF)
        val dimensions = sampleSize / 2
        val scale = FloatArray(dimensions) { input.float }
        val bias = FloatArray(dimensions) { input.float }
        return List(frames) {
            FloatArray(dimensions) { dimension ->
                (input.short + bias[dimension]) / scale[dimension]
            }
        }
    }

    private fun compare(
        expected: List<FloatArray>,
        actual: List<FloatArray>,
    ): ComparisonMetrics {
        val squared = DoubleArray(expected.first().size)
        var maximum = 0.0
        expected.indices.forEach { frame ->
            expected[frame].indices.forEach { dimension ->
                val difference = (expected[frame][dimension] - actual[frame][dimension]).toDouble()
                squared[dimension] += difference * difference
                maximum = maxOf(maximum, kotlin.math.abs(difference))
            }
        }
        val perDimension = squared.map { sqrt(it / expected.size) }
        return ComparisonMetrics(
            rmse = sqrt(squared.sum() / (expected.size * expected.first().size)),
            maximum = maximum,
            perDimension = perDimension,
        )
    }

    private data class ComparisonMetrics(
        val rmse: Double,
        val maximum: Double,
        val perDimension: List<Double>,
    )
}
