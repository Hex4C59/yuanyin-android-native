package com.yuanyin.children.core.audio.analysis

import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.core.audio.AndroidAudioFileStore
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioOperationResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AudioGoldenMatrixInstrumentedTest {
    @Test
    fun deterministicMatrixMatchesLegacyArm64MetricsAndPlp() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val assets = InstrumentationRegistry.getInstrumentation().context.assets
            val cases =
                assets.open("audio/matrix/legacy-results.tsv").bufferedReader().useLines { lines ->
                    lines
                        .drop(1)
                        .filter(String::isNotBlank)
                        .map(::parseCase)
                        .toList()
                }
            val store = AndroidAudioFileStore(context)
            val bindings = JniVoiceAnalysisBindings()
            val toneFiles = AndroidToneAnalysisFiles(context)
            val resources = requireNotNull(toneFiles.resources())
            var worstPlpName = ""
            var worstPlpRmse = 0.0
            var worstPlpMaximum = 0.0

            assertEquals(21, cases.size)
            cases.forEach { case ->
                val wav = createManagedWav(store, case.name)
                try {
                    val silence = bindings.detectSilence(wav.absolutePath)
                    assertEquals("${case.name} silence status", 0.0, silence[0], 0.0)
                    val expectedSilence = if (case.name == "silence") 0.0 else case.silence.toDouble()
                    assertEquals("${case.name} silence", expectedSilence, silence[1], 0.0)

                    val pitch = bindings.detectPitch(wav.absolutePath)
                    if (case.pitch == null) {
                        assertEquals("${case.name} no-pitch status", -1030.0, pitch[0], 0.0)
                    } else {
                        assertEquals("${case.name} pitch status", 0.0, pitch[0], 0.0)
                        assertEquals("${case.name} pitch", case.pitch, pitch[1], 1e-6)
                    }
                    assertMetric(case.name, "duration", case.duration, bindings.detectDuration(wav.absolutePath), 1e-9)
                    val strength = bindings.detectStrength(wav.absolutePath)
                    if (case.pitch == null) {
                        assertEquals("${case.name} no-strength status", -1031.0, strength[0], 0.0)
                    } else {
                        assertMetric(case.name, "strength", case.strength, strength, 1e-6)
                    }

                    val work = requireNotNull(toneFiles.createWorkFiles())
                    try {
                        val tone =
                            bindings.detectTone(
                                path = wav.absolutePath,
                                rangePath = resources.range.absolutePath,
                                featurePath = work.feature.absolutePath,
                                scaledPath = work.scaled.absolutePath,
                                modelPath = resources.model.absolutePath,
                            )
                        if (case.pitch == null) {
                            assertEquals("${case.name} no-tone status", -1030, tone[0])
                        } else {
                            assertEquals("${case.name} tone status", 0, tone[0])
                            assertEquals("${case.name} tone", case.tone, tone[1])
                        }
                    } finally {
                        work.cleanup()
                    }

                    val actualPlp = HtkPlpEncoder.encode(File(wav.absolutePath).readBytes())
                    val referencePlp = assets.open("audio/matrix-plp/${case.name}.plp").use { it.readBytes() }
                    val metrics = comparePlp(decodeCompressedHtk(referencePlp), actualPlp.features)
                    if (metrics.rmse > worstPlpRmse) {
                        worstPlpName = case.name
                        worstPlpRmse = metrics.rmse
                    }
                    worstPlpMaximum = maxOf(worstPlpMaximum, metrics.maximum)
                } finally {
                    assertEquals(AudioOperationResult.Accepted, store.delete(wav))
                }
            }
            Log.i(
                "AudioGoldenMatrix",
                "PLP worst=$worstPlpName rmse=$worstPlpRmse maximum=$worstPlpMaximum",
            )
            assertTrue(
                "PLP matrix drift: worst=$worstPlpName rmse=$worstPlpRmse maximum=$worstPlpMaximum",
                worstPlpRmse < 1.5e-4 && worstPlpMaximum < 5e-4,
            )
            assertTrue(File(context.cacheDir, "voice-analysis").listFiles().orEmpty().isEmpty())
        }

    @Test
    fun exceptionalFilesReturnStructuredFailuresAndLeaveNoOutput() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val store = AndroidAudioFileStore(context)
            val analyzer =
                DefaultVoiceAnalyzer(
                    fileStore = store,
                    bindings = JniVoiceAnalysisBindings(),
                    toneFiles = AndroidToneAnalysisFiles(context),
                )
            val extractor = DefaultPlpExtractor(context, store)
            val valid =
                InstrumentationRegistry
                    .getInstrumentation()
                    .context.assets
                    .open(
                        "audio/matrix/duration-short.wav",
                    ).use {
                        it.readBytes()
                    }
            val cases =
                listOf(
                    ExceptionalCase(
                        "corrupt",
                        ByteArray(44) { 0x2A },
                        VoiceAnalysisError.InvalidWav,
                        PlpExtractionError.InvalidWav,
                    ),
                    ExceptionalCase(
                        "wrong-rate",
                        valid.copyOf().apply {
                            writeLittleEndian(24, 8_000, 4)
                            writeLittleEndian(28, 16_000, 4)
                        },
                        VoiceAnalysisError.UnsupportedFormat,
                        PlpExtractionError.UnsupportedFormat,
                    ),
                    ExceptionalCase(
                        "stereo",
                        valid.copyOf().apply {
                            writeLittleEndian(22, 2, 2)
                            writeLittleEndian(28, 64_000, 4)
                            writeLittleEndian(32, 4, 2)
                        },
                        VoiceAnalysisError.UnsupportedFormat,
                        PlpExtractionError.UnsupportedFormat,
                    ),
                    ExceptionalCase(
                        "too-short",
                        valid.copyOf(44 + 200).apply {
                            writeLittleEndian(4, size - 8, 4)
                            writeLittleEndian(40, size - 44, 4)
                        },
                        VoiceAnalysisError.TooShort,
                        PlpExtractionError.TooShort,
                    ),
                )

            val missing = createManagedFile(store, valid)
            assertEquals(AudioOperationResult.Accepted, store.delete(missing))
            assertEquals(
                VoiceAnalysisResult.Failure(VoiceAnalysisError.FileUnavailable),
                analyzer.detectPitch(missing),
            )
            assertEquals(
                PlpExtractionResult.Failure(PlpExtractionError.FileUnavailable),
                extractor.extract(missing),
            )

            cases.forEach { case ->
                val wav = createManagedFile(store, case.bytes)
                try {
                    val analysis = analyzer.detectPitch(wav)
                    assertTrue(
                        "${case.name} analysis: $analysis",
                        analysis is VoiceAnalysisResult.Failure && analysis.error == case.analysisError,
                    )
                    assertEquals(
                        "${case.name} PLP",
                        PlpExtractionResult.Failure(case.plpError),
                        extractor.extract(wav),
                    )
                } finally {
                    assertEquals(AudioOperationResult.Accepted, store.delete(wav))
                }
            }
            assertTrue(File(context.cacheDir, "plp-features").listFiles().orEmpty().isEmpty())
            assertTrue(File(context.cacheDir, "voice-analysis").listFiles().orEmpty().isEmpty())
        }

    private suspend fun createManagedWav(
        store: AndroidAudioFileStore,
        name: String,
    ): AudioFile =
        createManagedFile(
            store,
            InstrumentationRegistry.getInstrumentation().context.assets.open("audio/matrix/$name.wav").use {
                it.readBytes()
            },
        )

    private suspend fun createManagedFile(
        store: AndroidAudioFileStore,
        bytes: ByteArray,
    ): AudioFile {
        val file =
            (
                store.createTemporary(
                    AudioFilePurpose.AlgorithmIntermediate,
                    AudioContainer.Wav,
                ) as AudioFileResult.Success
            ).file
        File(file.absolutePath).writeBytes(bytes)
        return file
    }

    private fun ByteArray.writeLittleEndian(
        offset: Int,
        value: Int,
        count: Int,
    ) {
        repeat(count) { index -> this[offset + index] = (value ushr (8 * index)).toByte() }
    }

    private fun assertMetric(
        sample: String,
        metric: String,
        expected: Double,
        actual: DoubleArray,
        tolerance: Double,
    ) {
        assertEquals("$sample $metric status", 0.0, actual[0], 0.0)
        assertEquals("$sample $metric", expected, actual[1], tolerance)
    }

    private fun parseCase(line: String): GoldenCase {
        val values = line.split('\t')
        require(values.size == 9 && values[1] == "0")
        return GoldenCase(
            name = values[0],
            silence = values[2].toInt(),
            pitch = values[3].toDouble().takeUnless(Double::isNaN),
            duration = values[4].toDouble(),
            strength = values[5].toDouble(),
            tone = values[6].toInt(),
        )
    }

    private data class GoldenCase(
        val name: String,
        val silence: Int,
        val pitch: Double?,
        val duration: Double,
        val strength: Double,
        val tone: Int,
    )

    private data class ExceptionalCase(
        val name: String,
        val bytes: ByteArray,
        val analysisError: VoiceAnalysisError,
        val plpError: PlpExtractionError,
    )
}
