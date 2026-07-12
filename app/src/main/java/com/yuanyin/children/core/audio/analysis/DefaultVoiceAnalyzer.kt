package com.yuanyin.children.core.audio.analysis

import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFileInfoResult
import com.yuanyin.children.core.audio.AudioFileStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

internal class DefaultVoiceAnalyzer(
    private val fileStore: AudioFileStore,
    private val bindings: NativeVoiceAnalysisBindings,
    private val toneFiles: ToneAnalysisFiles,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val wavValidator: (File) -> AnalysisWavValidationError? = ::validateAnalysisWav,
) : VoiceAnalyzer {
    private val mutex = Mutex()

    override suspend fun detectSilence(wav: AudioFile): VoiceAnalysisResult<SilenceDetection> =
        analyze(wav) { path ->
            val result = bindings.detectSilence(path)
            if (result.size != 4) return@analyze nativeFailure()
            val status = result[0].toInt()
            if (status != 0) return@analyze failure(status)
            runCatching {
                val legacyValue = result[1].toInt()
                VoiceAnalysisResult.Success(
                    SilenceDetection(
                        legacyValue = legacyValue,
                        voiceDetected = legacyValue == 1,
                        frontSeconds = result[2].toFloat(),
                        endSeconds = result[3].toFloat(),
                    ),
                )
            }.getOrElse { nativeFailure() }
        }

    override suspend fun detectPitch(wav: AudioFile): VoiceAnalysisResult<VoicePitchHz> =
        metric(wav, bindings::detectPitch, ::VoicePitchHz)

    override suspend fun detectDuration(wav: AudioFile): VoiceAnalysisResult<VoiceDurationSeconds> =
        metric(wav, bindings::detectDuration, ::VoiceDurationSeconds)

    override suspend fun detectStrength(wav: AudioFile): VoiceAnalysisResult<VoiceStrength> =
        metric(wav, bindings::detectStrength, ::VoiceStrength)

    override suspend fun detectTone(wav: AudioFile): VoiceAnalysisResult<VoiceTone> =
        analyze(wav) { path ->
            val resources = toneFiles.resources() ?: return@analyze modelFailure()
            val work = toneFiles.createWorkFiles() ?: return@analyze modelFailure()
            try {
                val result =
                    bindings.detectTone(
                        path = path,
                        rangePath = resources.range.absolutePath,
                        featurePath = work.feature.absolutePath,
                        scaledPath = work.scaled.absolutePath,
                        modelPath = resources.model.absolutePath,
                    )
                if (result.size != 2) return@analyze nativeFailure()
                if (result[0] != 0) return@analyze failure(result[0])
                runCatching { VoiceAnalysisResult.Success(VoiceTone(result[1])) }.getOrElse { nativeFailure() }
            } finally {
                work.cleanup()
            }
        }

    private suspend fun <T> metric(
        wav: AudioFile,
        detect: (String) -> DoubleArray,
        convert: (Double) -> T,
    ): VoiceAnalysisResult<T> =
        analyze(wav) { path ->
            val result = detect(path)
            if (result.size != 2) return@analyze nativeFailure()
            val status = result[0].toInt()
            if (status != 0) return@analyze failure(status)
            runCatching { VoiceAnalysisResult.Success(convert(result[1])) }.getOrElse { nativeFailure() }
        }

    private suspend fun <T> analyze(
        wav: AudioFile,
        block: suspend (String) -> VoiceAnalysisResult<T>,
    ): VoiceAnalysisResult<T> =
        mutex.withLock {
            if (!wav.isAnalysisWav()) return@withLock fileFailure()
            val info = fileStore.inspect(wav)
            if (info !is AudioFileInfoResult.Success || info.info.sizeBytes < 44) return@withLock fileFailure()
            when (wavValidator(File(wav.absolutePath))) {
                AnalysisWavValidationError.InvalidWav ->
                    return@withLock VoiceAnalysisResult.Failure(VoiceAnalysisError.InvalidWav)
                AnalysisWavValidationError.UnsupportedFormat ->
                    return@withLock VoiceAnalysisResult.Failure(VoiceAnalysisError.UnsupportedFormat)
                null -> Unit
            }
            try {
                withContext(dispatcher) { block(wav.absolutePath) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                nativeFailure()
            }
        }

    private fun <T> nativeFailure(): VoiceAnalysisResult<T> =
        VoiceAnalysisResult.Failure(VoiceAnalysisError.NativeFailure)

    private fun <T> fileFailure(): VoiceAnalysisResult<T> =
        VoiceAnalysisResult.Failure(VoiceAnalysisError.FileUnavailable)

    private fun <T> modelFailure(): VoiceAnalysisResult<T> =
        VoiceAnalysisResult.Failure(VoiceAnalysisError.ModelUnavailable)

    private fun <T> failure(code: Int): VoiceAnalysisResult<T> =
        VoiceAnalysisResult.Failure(
            error =
                when (code) {
                    -1002, -1003, -1004, -1005, -1006, -1014, -1015, -1017, -1018, -1020 ->
                        VoiceAnalysisError.InvalidWav
                    -1007, -1008, -1009, -1010, -1011, -1012, -1013, -1016 ->
                        VoiceAnalysisError.UnsupportedFormat
                    -1022, -1023, -1024, -1027, -1028, -1030, -1031 -> VoiceAnalysisError.TooShort
                    -1019, -1021, -1029 -> VoiceAnalysisError.FileUnavailable
                    else -> VoiceAnalysisError.NativeFailure
                },
            nativeCode = code,
        )
}
