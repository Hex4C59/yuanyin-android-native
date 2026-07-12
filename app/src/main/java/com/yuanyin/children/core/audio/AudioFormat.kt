package com.yuanyin.children.core.audio

enum class PcmSampleEncoding(
    val bytesPerSample: Int,
) {
    Signed16Bit(2),
}

enum class PcmEndianness {
    LittleEndian,
    BigEndian,
}

enum class AudioContainer {
    RawPcm,
    Wav,
}

data class PcmAudioFormat(
    val sampleRateHz: Int,
    val channelCount: Int,
    val encoding: PcmSampleEncoding,
    val endianness: PcmEndianness,
) {
    init {
        require(sampleRateHz in 8_000..192_000) { "Unsupported sample rate" }
        require(channelCount in 1..2) { "Unsupported channel count" }
    }

    val bytesPerFrame: Int = channelCount * encoding.bytesPerSample

    fun frameCount(byteCount: Long): Long {
        require(byteCount >= 0 && byteCount % bytesPerFrame == 0L) { "PCM bytes must contain complete frames" }
        return byteCount / bytesPerFrame
    }

    fun durationMillis(byteCount: Long): Long = frameCount(byteCount) * 1_000 / sampleRateHz

    companion object {
        val SpeechAnalysis =
            PcmAudioFormat(
                sampleRateHz = 16_000,
                channelCount = 1,
                encoding = PcmSampleEncoding.Signed16Bit,
                endianness = PcmEndianness.LittleEndian,
            )
    }
}

data class AudioCaptureConfiguration(
    val format: PcmAudioFormat,
    val container: AudioContainer,
    val bufferSizeBytes: Int,
    val maxDurationMillis: Long,
) {
    init {
        require(bufferSizeBytes > 0 && bufferSizeBytes % format.bytesPerFrame == 0) {
            "Buffer size must contain complete PCM frames"
        }
        require(maxDurationMillis in 100..60_000) { "Capture duration is outside the supported range" }
        require(container == AudioContainer.RawPcm) { "P5 capture writes explicit raw PCM before conversion" }
    }

    companion object {
        fun speechAnalysis(bufferSizeBytes: Int): AudioCaptureConfiguration =
            AudioCaptureConfiguration(
                format = PcmAudioFormat.SpeechAnalysis,
                container = AudioContainer.RawPcm,
                bufferSizeBytes = bufferSizeBytes,
                maxDurationMillis = 10_000,
            )
    }
}
