package com.yuanyin.children.core.audio

import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

data class ResolvedAudioSource(
    val uri: String,
    val generatedFile: AudioFile? = null,
)

sealed interface AudioSourceResolutionResult {
    data class Success(
        val source: ResolvedAudioSource,
    ) : AudioSourceResolutionResult

    data class Failure(
        val error: AudioError,
    ) : AudioSourceResolutionResult
}

interface AudioSourceResolver {
    suspend fun resolve(source: AudioSource): AudioSourceResolutionResult

    suspend fun cleanup(source: ResolvedAudioSource)
}

class DefaultAudioSourceResolver(
    private val fileStore: AudioFileStore,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AudioSourceResolver {
    override suspend fun resolve(source: AudioSource): AudioSourceResolutionResult =
        when (source) {
            is AudioSource.Remote -> resolveRemote(source)
            is AudioSource.Local -> resolveLocal(source.file)
        }

    override suspend fun cleanup(source: ResolvedAudioSource) {
        source.generatedFile?.let { fileStore.delete(it) }
    }

    private fun resolveRemote(source: AudioSource.Remote): AudioSourceResolutionResult {
        val approved =
            source.url.approvedInternalMediaUrlOrNull()
                ?: return AudioSourceResolutionResult.Failure(AudioError.UnsupportedFormat)
        return AudioSourceResolutionResult.Success(ResolvedAudioSource(approved))
    }

    private suspend fun resolveLocal(file: AudioFile): AudioSourceResolutionResult =
        withContext(dispatcher) {
            val info =
                (fileStore.inspect(file) as? AudioFileInfoResult.Success)?.info
                    ?: return@withContext AudioSourceResolutionResult.Failure(AudioError.FileIo)
            if (info.sizeBytes <= 0) return@withContext AudioSourceResolutionResult.Failure(AudioError.FileIo)
            when (file.container) {
                AudioContainer.Wav -> resolveWav(file)
                AudioContainer.RawPcm -> resolveRawPcm(file, info.sizeBytes)
            }
        }

    private fun resolveWav(file: AudioFile): AudioSourceResolutionResult =
        try {
            val header = ByteArray(12)
            val count = FileInputStream(file.absolutePath).use { it.read(header) }
            if (count != header.size || !header.hasWavSignature()) {
                AudioSourceResolutionResult.Failure(AudioError.UnsupportedFormat)
            } else {
                AudioSourceResolutionResult.Success(ResolvedAudioSource(File(file.absolutePath).toURI().toString()))
            }
        } catch (_: IOException) {
            AudioSourceResolutionResult.Failure(AudioError.FileIo)
        }

    private suspend fun resolveRawPcm(
        file: AudioFile,
        byteCount: Long,
    ): AudioSourceResolutionResult {
        val format = PcmAudioFormat.SpeechAnalysis
        if (byteCount % format.bytesPerFrame != 0L || byteCount > MAX_WAV_DATA_BYTES) {
            return AudioSourceResolutionResult.Failure(AudioError.UnsupportedFormat)
        }
        val generated =
            when (val result = fileStore.createTemporary(AudioFilePurpose.PlaybackCache, AudioContainer.Wav)) {
                is AudioFileResult.Failure -> return AudioSourceResolutionResult.Failure(result.error)
                is AudioFileResult.Success -> result.file
            }
        return try {
            BufferedInputStream(FileInputStream(file.absolutePath)).use { input ->
                BufferedOutputStream(FileOutputStream(generated.absolutePath)).use { output ->
                    output.write(createPcmWavHeader(format, byteCount))
                    input.copyTo(output)
                }
            }
            AudioSourceResolutionResult.Success(
                ResolvedAudioSource(
                    uri = File(generated.absolutePath).toURI().toString(),
                    generatedFile = generated,
                ),
            )
        } catch (_: IOException) {
            fileStore.delete(generated)
            AudioSourceResolutionResult.Failure(AudioError.FileIo)
        }
    }

    private fun ByteArray.hasWavSignature(): Boolean =
        copyOfRange(0, 4).contentEquals("RIFF".toByteArray()) &&
            copyOfRange(8, 12).contentEquals("WAVE".toByteArray())

    private companion object {
        const val MAX_WAV_DATA_BYTES = 0xFFFF_FFFFL - 36
    }
}

internal fun createPcmWavHeader(
    format: PcmAudioFormat,
    dataByteCount: Long,
): ByteArray {
    require(format.encoding == PcmSampleEncoding.Signed16Bit)
    require(format.endianness == PcmEndianness.LittleEndian)
    require(dataByteCount > 0 && dataByteCount <= 0xFFFF_FFFFL - 36)
    require(dataByteCount % format.bytesPerFrame == 0L)
    return java.io.ByteArrayOutputStream(44).use { bytes ->
        bytes.writeAscii("RIFF")
        bytes.writeLittleEndianInt(dataByteCount + 36)
        bytes.writeAscii("WAVE")
        bytes.writeAscii("fmt ")
        bytes.writeLittleEndianInt(16)
        bytes.writeLittleEndianShort(1)
        bytes.writeLittleEndianShort(format.channelCount)
        bytes.writeLittleEndianInt(format.sampleRateHz.toLong())
        bytes.writeLittleEndianInt(format.sampleRateHz.toLong() * format.bytesPerFrame)
        bytes.writeLittleEndianShort(format.bytesPerFrame)
        bytes.writeLittleEndianShort(format.encoding.bytesPerSample * 8)
        bytes.writeAscii("data")
        bytes.writeLittleEndianInt(dataByteCount)
        bytes.toByteArray()
    }
}

private fun OutputStream.writeAscii(value: String) {
    write(value.toByteArray(Charsets.US_ASCII))
}

private fun OutputStream.writeLittleEndianShort(value: Int) {
    write(value and 0xFF)
    write(value ushr 8 and 0xFF)
}

private fun OutputStream.writeLittleEndianInt(value: Long) {
    write((value and 0xFF).toInt())
    write((value ushr 8 and 0xFF).toInt())
    write((value ushr 16 and 0xFF).toInt())
    write((value ushr 24 and 0xFF).toInt())
}
