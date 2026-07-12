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
class NativeVoiceAnalyzerInstrumentedTest {
    @Test
    fun goldenLegacyWavMatchesFiveNativeResultsAndCleansWorkFiles() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val store = AndroidAudioFileStore(context)
            val wav = createLegacyGoldenWav(context, store)
            val resourceRoot = File(context.noBackupFilesDir, "voice-analysis/v1").apply { mkdirs() }
            File(resourceRoot, "rang").writeText("corrupt")
            File(resourceRoot, "tone.scale.model").writeText("corrupt")
            val analyzer =
                DefaultVoiceAnalyzer(
                    fileStore = store,
                    bindings = JniVoiceAnalysisBindings(),
                    toneFiles = AndroidToneAnalysisFiles(context),
                )

            val silence = analyzer.detectSilence(wav) as VoiceAnalysisResult.Success
            assertEquals(1, silence.value.legacyValue)
            assertTrue(silence.value.voiceDetected)
            assertEquals(135.14011716294561, success(analyzer.detectPitch(wav)).value, 1e-6)
            assertEquals(7.55, success(analyzer.detectDuration(wav)).value, 1e-9)
            assertEquals(84.90095880533617, success(analyzer.detectStrength(wav)).value, 1e-6)
            assertEquals(1, success(analyzer.detectTone(wav)).value)
            assertTrue(
                File(
                    resourceRoot,
                    "rang",
                ).readBytes().contentEquals(context.assets.open("audio/tone/rang").use { it.readBytes() }),
            )
            assertTrue(
                File(resourceRoot, "tone.scale.model")
                    .readBytes()
                    .contentEquals(context.assets.open("audio/tone/tone.scale.model").use { it.readBytes() }),
            )

            assertTrue(File(context.cacheDir, "voice-analysis").listFiles().orEmpty().isEmpty())
            assertEquals(AudioOperationResult.Accepted, store.delete(wav))
            assertFalse(File(wav.absolutePath).exists())
        }

    @Test
    fun invalidWavReturnsStructuredNativeError() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val store = AndroidAudioFileStore(context)
            val invalid =
                (
                    store.createTemporary(
                        AudioFilePurpose.AlgorithmIntermediate,
                        AudioContainer.Wav,
                    ) as AudioFileResult.Success
                ).file
            File(invalid.absolutePath).writeBytes(ByteArray(44) { 0x2A })
            val analyzer =
                DefaultVoiceAnalyzer(
                    fileStore = store,
                    bindings = JniVoiceAnalysisBindings(),
                    toneFiles = AndroidToneAnalysisFiles(context),
                )

            assertEquals(
                VoiceAnalysisResult.Failure(VoiceAnalysisError.InvalidWav, nativeCode = -1003),
                analyzer.detectPitch(invalid),
            )
            assertEquals(AudioOperationResult.Accepted, store.delete(invalid))
        }

    private suspend fun createLegacyGoldenWav(
        context: Context,
        store: AndroidAudioFileStore,
    ): AudioFile {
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
                    var index = 0
                    while (index < count) {
                        val first = buffer[index]
                        buffer[index] = buffer[index + 1]
                        buffer[index + 1] = first
                        index += 2
                    }
                    converted.write(buffer)
                }
            }
        File(target.absolutePath).outputStream().use { output ->
            output.write(
                createPcmWavHeader(
                    com.yuanyin.children.core.audio.PcmAudioFormat.SpeechAnalysis,
                    converted.size().toLong(),
                ),
            )
            converted.writeTo(output)
        }
        return target
    }

    private fun <T> success(result: VoiceAnalysisResult<T>): T = (result as VoiceAnalysisResult.Success).value
}
