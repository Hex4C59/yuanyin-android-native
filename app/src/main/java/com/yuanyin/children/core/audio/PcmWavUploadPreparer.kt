package com.yuanyin.children.core.audio

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

interface WavUploadPreparer {
    suspend fun prepare(recording: AudioRecording): AudioFileResult
}

class PcmWavUploadPreparer(
    private val fileStore: AudioFileStore,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val inputFactory: (AudioFile) -> InputStream = { FileInputStream(it.absolutePath) },
    private val outputFactory: (AudioFile) -> OutputStream = { FileOutputStream(it.absolutePath) },
) : WavUploadPreparer {
    override suspend fun prepare(recording: AudioRecording): AudioFileResult =
        withContext(dispatcher) {
            if (
                recording.file.purpose != AudioFilePurpose.Recording ||
                recording.file.container != AudioContainer.RawPcm ||
                recording.format != PcmAudioFormat.SpeechAnalysis
            ) {
                return@withContext AudioFileResult.Failure(AudioError.UnsupportedFormat)
            }
            val sourceInfo = (fileStore.inspect(recording.file) as? AudioFileInfoResult.Success)?.info
            if (sourceInfo?.sizeBytes != recording.byteCount) {
                return@withContext AudioFileResult.Failure(AudioError.FileIo)
            }
            val output =
                when (
                    val created =
                        fileStore.createTemporary(
                            AudioFilePurpose.AlgorithmIntermediate,
                            AudioContainer.Wav,
                        )
                ) {
                    is AudioFileResult.Failure -> return@withContext created
                    is AudioFileResult.Success -> created.file
                }
            try {
                BufferedInputStream(inputFactory(recording.file)).use { input ->
                    BufferedOutputStream(outputFactory(output)).use { target ->
                        target.write(createPcmWavHeader(recording.format, recording.byteCount))
                        copyExactly(input, target, recording.byteCount)
                    }
                }
                AudioFileResult.Success(output)
            } catch (_: IOException) {
                fileStore.delete(output)
                AudioFileResult.Failure(AudioError.FileIo)
            }
        }

    private fun copyExactly(
        input: InputStream,
        output: OutputStream,
        byteCount: Long,
    ) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var remaining = byteCount
        while (remaining > 0) {
            val count = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (count < 0) throw IOException("PCM input ended early")
            output.write(buffer, 0, count)
            remaining -= count
        }
        if (input.read() != -1) throw IOException("PCM input exceeds the recorded byte count")
    }
}
