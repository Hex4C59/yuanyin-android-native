package com.yuanyin.children.core.audio.analysis

import android.content.Context
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFileInfoResult
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.core.storage.TemporaryFileCleanupResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

internal class DefaultPlpExtractor(
    context: Context,
    private val fileStore: AudioFileStore,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) : PlpExtractor {
    private val root = File(context.cacheDir, PLP_DIRECTORY)
    private val mutex = Mutex()

    override suspend fun extract(wav: AudioFile): PlpExtractionResult =
        mutex.withLock {
            if (!wav.isAnalysisWav()) return@withLock failure(PlpExtractionError.InvalidWav)
            val info = fileStore.inspect(wav)
            if (info !is AudioFileInfoResult.Success || info.info.sizeBytes !in MIN_WAV_BYTES..MAX_WAV_BYTES) {
                return@withLock failure(PlpExtractionError.FileUnavailable)
            }
            try {
                withContext(dispatcher) {
                    check(root.mkdirs() || root.isDirectory)
                    cleanupExpired()
                    val encoded = HtkPlpEncoder.encode(File(wav.absolutePath).readBytes())
                    val id = idFactory()
                    val target = File(root, "plp-$id.plp").canonicalFile
                    check(target.parentFile == root.canonicalFile)
                    val partial = File(root, ".${target.name}.partial")
                    try {
                        partial.writeBytes(encoded.bytes)
                        check(partial.renameTo(target))
                    } finally {
                        partial.delete()
                    }
                    PlpExtractionResult.Success(
                        PlpFeatureFile(
                            id = id,
                            absolutePath = target.path.replace(File.separatorChar, '/'),
                            frameCount = encoded.frameCount,
                        ),
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: PlpEncodingException) {
                failure(failure.error)
            } catch (_: Throwable) {
                failure(PlpExtractionError.ProcessingFailure)
            }
        }

    override suspend fun delete(file: PlpFeatureFile): Boolean =
        withContext(dispatcher) {
            val owned = file.ownedFile() ?: return@withContext false
            !owned.exists() || owned.delete()
        }

    override suspend fun clearTemporary(): TemporaryFileCleanupResult =
        withContext(dispatcher) {
            if (!root.exists()) return@withContext TemporaryFileCleanupResult(0, 0)
            val files = root.listFiles() ?: return@withContext TemporaryFileCleanupResult(0, 1)
            var deletedFiles = 0
            var failedFiles = 0
            files.forEach { file ->
                if (file.isFile && file.delete()) {
                    deletedFiles += 1
                } else {
                    failedFiles += 1
                }
            }
            TemporaryFileCleanupResult(deletedFiles, failedFiles)
        }

    private fun PlpFeatureFile.ownedFile(): File? =
        try {
            File(absolutePath).canonicalFile.takeIf {
                it.parentFile == root.canonicalFile && it.name == "plp-$id.plp"
            }
        } catch (_: IOException) {
            null
        }

    private fun cleanupExpired() {
        val threshold = System.currentTimeMillis() - MAX_FILE_AGE_MILLIS
        root
            .listFiles()
            .orEmpty()
            .filter { it.isFile && it.lastModified() < threshold }
            .forEach(File::delete)
    }

    private fun failure(error: PlpExtractionError) = PlpExtractionResult.Failure(error)

    private companion object {
        const val PLP_DIRECTORY = "plp-features"
        const val MIN_WAV_BYTES = 44L
        const val MAX_WAV_BYTES = 44L + 32_000L * 10L
        const val MAX_FILE_AGE_MILLIS = 24 * 60 * 60 * 1000L
    }
}

internal data class EncodedPlp(
    val bytes: ByteArray,
    val frameCount: Int,
    val features: List<FloatArray>,
)

internal class PlpEncodingException(
    val error: PlpExtractionError,
) : IllegalArgumentException(error.name)

internal object HtkPlpEncoder {
    private const val SAMPLE_RATE = 16_000
    private const val CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16
    private const val FRAME_SIZE = 400
    private const val FRAME_SHIFT = 160
    private const val FFT_SIZE = 512
    private const val FILTER_COUNT = 24
    private const val LPC_ORDER = 12
    private const val CEPSTRUM_COUNT = 12
    private const val FEATURE_COUNT = 14
    private const val PREEMPHASIS = 0.97f
    private const val COMPRESSION_FACTOR = 0.3333333
    private const val CEPSTRAL_LIFTER = 22
    private const val CEPSTRAL_SCALE = 10f
    private const val ENERGY_SILENCE_FLOOR_DB = 50f
    private const val ENERGY_SCALE = 1f
    private const val HTK_SAMPLE_PERIOD = 100_000
    private const val HTK_PARAMETER_KIND = 0x344B
    private const val HTK_CRC_MODULUS = 36_897

    fun encode(wav: ByteArray): EncodedPlp {
        val samples = decodeWav(wav)
        if (samples.size < FRAME_SIZE) throw PlpEncodingException(PlpExtractionError.TooShort)
        val frameCount = 1 + (samples.size - FRAME_SIZE) / FRAME_SHIFT
        val filterBank = FilterBank()
        val features =
            List(frameCount) { frameIndex ->
                computeFrame(samples, frameIndex * FRAME_SHIFT, filterBank)
            }
        normaliseEnergy(features)
        return EncodedPlp(writeHtk(features), frameCount, features)
    }

    private fun decodeWav(bytes: ByteArray): FloatArray {
        if (bytes.size < 44 || bytes.ascii(0, 4) != "RIFF" || bytes.ascii(8, 4) != "WAVE") {
            throw PlpEncodingException(PlpExtractionError.InvalidWav)
        }
        var offset = 12
        var format: WavFormat? = null
        var dataOffset = -1
        var dataSize = -1
        while (offset + 8 <= bytes.size) {
            val id = bytes.ascii(offset, 4)
            val size = bytes.intLe(offset + 4)
            if (size < 0 || offset + 8L + size > bytes.size) {
                throw PlpEncodingException(PlpExtractionError.InvalidWav)
            }
            when (id) {
                "fmt " -> {
                    if (size < 16) throw PlpEncodingException(PlpExtractionError.InvalidWav)
                    format =
                        WavFormat(
                            audioFormat = bytes.shortLe(offset + 8),
                            channels = bytes.shortLe(offset + 10),
                            sampleRate = bytes.intLe(offset + 12),
                            bitsPerSample = bytes.shortLe(offset + 22),
                        )
                }
                "data" -> {
                    dataOffset = offset + 8
                    dataSize = size
                }
            }
            offset += 8 + size + (size and 1)
        }
        val actual = format ?: throw PlpEncodingException(PlpExtractionError.InvalidWav)
        if (actual != WavFormat(1, CHANNELS, SAMPLE_RATE, BITS_PER_SAMPLE)) {
            throw PlpEncodingException(PlpExtractionError.UnsupportedFormat)
        }
        if (dataOffset < 0 || dataSize <= 0 || dataSize % 2 != 0 || dataOffset + dataSize > bytes.size) {
            throw PlpEncodingException(PlpExtractionError.InvalidWav)
        }
        return FloatArray(dataSize / 2) { index -> bytes.shortLeSigned(dataOffset + index * 2).toFloat() }
    }

    private fun computeFrame(
        samples: FloatArray,
        offset: Int,
        filterBank: FilterBank,
    ): FloatArray {
        val frame = FloatArray(FFT_SIZE)
        var mean = 0f
        for (index in 0 until FRAME_SIZE) mean += samples[offset + index]
        mean /= FRAME_SIZE
        var rawEnergy = 0f
        for (index in 0 until FRAME_SIZE) {
            frame[index] = samples[offset + index] - mean
            rawEnergy += frame[index] * frame[index]
        }
        for (index in FRAME_SIZE - 1 downTo 1) frame[index] -= PREEMPHASIS * frame[index - 1]
        frame[0] *= 1f - PREEMPHASIS
        for (index in 0 until FRAME_SIZE) {
            frame[index] *= (0.54 - 0.46 * cos(2.0 * PI * index / (FRAME_SIZE - 1))).toFloat()
        }
        val real = frame
        val imaginary = FloatArray(FFT_SIZE)
        fft(real, imaginary)
        val auditory = filterBank.auditorySpectrum(real, imaginary)
        val autocorrelation = FloatArray(LPC_ORDER + 1)
        for (order in 0..LPC_ORDER) {
            var accumulator = auditory[0].toDouble()
            for (frequency in 1 until auditory.lastIndex) {
                accumulator += 2.0 * auditory[frequency] * cos(PI * order * frequency / auditory.lastIndex)
            }
            accumulator += auditory.last() * cos(PI * order)
            autocorrelation[order] = (accumulator / (2.0 * auditory.lastIndex)).toFloat()
        }
        val (lpc, gain) = durbin(autocorrelation)
        val cepstrum = FloatArray(CEPSTRUM_COUNT + 1)
        for (order in 1..CEPSTRUM_COUNT) {
            var sum = 0f
            for (index in 1 until order) sum += (order - index) * lpc[index] * cepstrum[order - index]
            cepstrum[order] = -(lpc[order] + sum / order)
        }
        val output = FloatArray(FEATURE_COUNT)
        for (index in 1..CEPSTRUM_COUNT) {
            val lifter = 1.0 + CEPSTRAL_LIFTER / 2.0 * sin(PI * index / CEPSTRAL_LIFTER)
            output[index - 1] = (cepstrum[index] * lifter * CEPSTRAL_SCALE).toFloat()
        }
        output[CEPSTRUM_COUNT] = (ln(max(gain, Float.MIN_VALUE).toDouble()) * CEPSTRAL_SCALE).toFloat()
        output[CEPSTRUM_COUNT + 1] = ln(max(rawEnergy, Float.MIN_VALUE).toDouble()).toFloat()
        return output
    }

    private fun normaliseEnergy(features: List<FloatArray>) {
        val energyIndex = FEATURE_COUNT - 1
        val maximum = features.maxOf { it[energyIndex] }
        val minimum = maximum - ENERGY_SILENCE_FLOOR_DB * ln(10.0).toFloat() / 10f
        features.forEach { frame ->
            frame[energyIndex] = 1f - (maximum - max(frame[energyIndex], minimum)) * ENERGY_SCALE
        }
    }

    private fun durbin(autocorrelation: FloatArray): Pair<FloatArray, Float> {
        val coefficients = FloatArray(LPC_ORDER + 1)
        var error = autocorrelation[0]
        if (!error.isFinite() || error <= 0f) throw PlpEncodingException(PlpExtractionError.ProcessingFailure)
        for (order in 1..LPC_ORDER) {
            var reflection = autocorrelation[order]
            for (index in 1 until order) reflection += coefficients[index] * autocorrelation[order - index]
            reflection /= error
            error *= 1f - reflection * reflection
            if (!error.isFinite() || error <= 0f) throw PlpEncodingException(PlpExtractionError.ProcessingFailure)
            val next = coefficients.copyOf()
            next[order] = -reflection
            for (index in 1 until order) next[index] = coefficients[index] - reflection * coefficients[order - index]
            for (index in 1..order) coefficients[index] = next[index]
        }
        return coefficients to error
    }

    private fun writeHtk(features: List<FloatArray>): ByteArray {
        val minimum = FloatArray(FEATURE_COUNT) { features.first()[it] }
        val maximum = minimum.copyOf()
        features.forEach { frame ->
            frame.forEachIndexed { index, value ->
                if (value < minimum[index]) minimum[index] = value
                if (value > maximum[index]) maximum[index] = value
            }
        }
        val scale = FloatArray(FEATURE_COUNT)
        val bias = FloatArray(FEATURE_COUNT)
        for (index in 0 until FEATURE_COUNT) {
            val range = maximum[index] - minimum[index]
            if (range == 0f) {
                scale[index] = 1f
                bias[index] = maximum[index]
            } else {
                scale[index] = 2f * 32767f / range
                bias[index] = (maximum[index] + minimum[index]) * 32767f / range
            }
        }
        val payloadBytes = ByteArrayOutputStream()
        DataOutputStream(payloadBytes).use { payload ->
            scale.forEach(payload::writeFloat)
            bias.forEach(payload::writeFloat)
            features.forEach { frame ->
                frame.forEachIndexed { index, value ->
                    val compressed = value * scale[index] - bias[index]
                    val rounded = if (compressed < 0f) (compressed - 0.5f).toInt() else (compressed + 0.5f).toInt()
                    check(rounded in -32767..32767)
                    payload.writeShort(rounded)
                }
            }
        }
        val payload = payloadBytes.toByteArray()
        var crc = 0L
        for (index in payload.indices step 2) {
            val word = ((payload[index].toInt() and 0xFF) shl 8) or (payload[index + 1].toInt() and 0xFF)
            crc = (crc * 65536L + word) % HTK_CRC_MODULUS
        }
        return ByteArrayOutputStream()
            .also { bytes ->
                DataOutputStream(bytes).use { output ->
                    output.writeInt(features.size + 4)
                    output.writeInt(HTK_SAMPLE_PERIOD)
                    output.writeShort(FEATURE_COUNT * 2)
                    output.writeShort(HTK_PARAMETER_KIND)
                    output.write(payload)
                    output.writeShort(crc.toInt())
                }
            }.toByteArray()
    }

    private fun fft(
        real: FloatArray,
        imaginary: FloatArray,
    ) {
        var target = 0
        for (index in real.indices) {
            if (target > index) {
                val realValue = real[index]
                real[index] = real[target]
                real[target] = realValue
                val imaginaryValue = imaginary[index]
                imaginary[index] = imaginary[target]
                imaginary[target] = imaginaryValue
            }
            var bit = FFT_SIZE shr 1
            while (bit > 0 && target and bit != 0) {
                target = target xor bit
                bit = bit shr 1
            }
            target = target xor bit
        }
        var length = 2
        while (length <= FFT_SIZE) {
            val angle = -2.0 * PI / length
            for (start in 0 until FFT_SIZE step length) {
                for (index in 0 until length / 2) {
                    val cosine = cos(angle * index)
                    val sine = sin(angle * index)
                    val even = start + index
                    val odd = even + length / 2
                    val realOdd = (cosine * real[odd] - sine * imaginary[odd]).toFloat()
                    val imaginaryOdd = (sine * real[odd] + cosine * imaginary[odd]).toFloat()
                    real[odd] = real[even] - realOdd
                    imaginary[odd] = imaginary[even] - imaginaryOdd
                    real[even] += realOdd
                    imaginary[even] += imaginaryOdd
                }
            }
            length = length shl 1
        }
    }

    private class FilterBank {
        private val centers = FloatArray(FILTER_COUNT + 1)
        private val lowerChannel = IntArray(FFT_SIZE / 2 + 1)
        private val lowerWeight = FloatArray(FFT_SIZE / 2 + 1)
        private val equalLoudness = FloatArray(FILTER_COUNT)

        init {
            val highestMel = mel(FFT_SIZE / 2 + 1)
            for (channel in 1..FILTER_COUNT + 1) centers[channel - 1] = channel * highestMel / (FILTER_COUNT + 1)
            var channel = 1
            for (bin in 1 until FFT_SIZE / 2) {
                val mel = mel(bin + 1)
                while (channel <= FILTER_COUNT + 1 && centers[channel - 1] < mel) channel++
                val lower = channel - 1
                lowerChannel[bin] = lower
                lowerWeight[bin] =
                    if (lower > 0) {
                        (centers[lower] - mel) / (centers[lower] - centers[lower - 1])
                    } else {
                        (centers[0] - mel) / centers[0]
                    }
            }
            for (index in 0 until FILTER_COUNT) {
                val hertz = 700f * (exp(centers[index].toDouble() / 1127.0) - 1.0).toFloat()
                val squared = hertz * hertz
                val first = squared / (squared + 160_000f)
                equalLoudness[index] = first * first * (squared + 1_440_000f) / (squared + 9_610_000f)
            }
        }

        fun auditorySpectrum(
            real: FloatArray,
            imaginary: FloatArray,
        ): FloatArray {
            val filters = FloatArray(FILTER_COUNT)
            for (bin in 1 until FFT_SIZE / 2) {
                val energy = real[bin] * real[bin] + imaginary[bin] * imaginary[bin]
                val lower = lowerChannel[bin]
                val weighted = lowerWeight[bin] * energy
                if (lower > 0) filters[lower - 1] += weighted
                if (lower < FILTER_COUNT) filters[lower] += energy - weighted
            }
            val auditory = FloatArray(FILTER_COUNT + 2)
            for (index in filters.indices) {
                auditory[index + 1] =
                    max(filters[index], 1f)
                        .times(equalLoudness[index])
                        .toDouble()
                        .pow(COMPRESSION_FACTOR)
                        .toFloat()
            }
            auditory[0] = auditory[1]
            auditory[auditory.lastIndex] = auditory[auditory.lastIndex - 1]
            return auditory
        }

        private fun mel(htkBin: Int): Float {
            val frequencyOver700 = (htkBin - 1) * SAMPLE_RATE.toDouble() / FFT_SIZE / 700.0
            return (1127.0 * ln(1.0 + frequencyOver700)).toFloat()
        }
    }

    private data class WavFormat(
        val audioFormat: Int,
        val channels: Int,
        val sampleRate: Int,
        val bitsPerSample: Int,
    )

    private fun ByteArray.ascii(
        offset: Int,
        count: Int,
    ): String = String(this, offset, count, Charsets.US_ASCII)

    private fun ByteArray.shortLe(offset: Int): Int =
        (this[offset].toInt() and 0xFF) or ((this[offset + 1].toInt() and 0xFF) shl 8)

    private fun ByteArray.shortLeSigned(offset: Int): Short = shortLe(offset).toShort()

    private fun ByteArray.intLe(offset: Int): Int =
        (this[offset].toInt() and 0xFF) or
            ((this[offset + 1].toInt() and 0xFF) shl 8) or
            ((this[offset + 2].toInt() and 0xFF) shl 16) or
            ((this[offset + 3].toInt() and 0xFF) shl 24)
}
