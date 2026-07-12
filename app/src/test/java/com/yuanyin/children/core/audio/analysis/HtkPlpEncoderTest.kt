package com.yuanyin.children.core.audio.analysis

import com.yuanyin.children.core.audio.PcmAudioFormat
import com.yuanyin.children.core.audio.createPcmWavHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class HtkPlpEncoderTest {
    @Test
    fun encodesDeterministicHtkCompressedPlpWithValidCrc() {
        val sampleCount = 16_000
        val pcm =
            ByteBuffer
                .allocate(sampleCount * 2)
                .order(ByteOrder.LITTLE_ENDIAN)
                .apply {
                    repeat(sampleCount) { index ->
                        putShort((sin(2.0 * PI * 220.0 * index / 16_000.0) * 8_000).toInt().toShort())
                    }
                }.array()
        val wav = createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, pcm.size.toLong()) + pcm

        val first = HtkPlpEncoder.encode(wav)
        val second = HtkPlpEncoder.encode(wav)
        val header = ByteBuffer.wrap(first.bytes).order(ByteOrder.BIG_ENDIAN)

        assertTrue(first.bytes.contentEquals(second.bytes))
        assertEquals(98, first.frameCount)
        assertEquals(102, header.int)
        assertEquals(100_000, header.int)
        assertEquals(28, header.short.toInt())
        assertEquals(0x344B, header.short.toInt())
        assertEquals(12 + 14 * 8 + 98 * 28 + 2, first.bytes.size)
        assertEquals(
            expectedCrc(first.bytes),
            ByteBuffer.wrap(first.bytes, first.bytes.size - 2, 2).short.toInt() and 0xFFFF,
        )
    }

    @Test
    fun rejectsUnsupportedAndShortWav() {
        val unsupported = createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, 800) + ByteArray(800)
        unsupported[24] = 0x40
        unsupported[25] = 0x1F
        assertEquals(
            PlpExtractionError.UnsupportedFormat,
            runCatching { HtkPlpEncoder.encode(unsupported) }.exceptionOrNull().asEncodingError(),
        )

        val short = createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, 200) + ByteArray(200)
        assertEquals(
            PlpExtractionError.TooShort,
            runCatching { HtkPlpEncoder.encode(short) }.exceptionOrNull().asEncodingError(),
        )
    }

    private fun expectedCrc(bytes: ByteArray): Int {
        var crc = 0L
        for (index in 12 until bytes.size - 2 step 2) {
            val word = ((bytes[index].toInt() and 0xFF) shl 8) or (bytes[index + 1].toInt() and 0xFF)
            crc = (crc * 65_536L + word) % 36_897L
        }
        return crc.toInt()
    }

    private fun Throwable?.asEncodingError(): PlpExtractionError? = (this as? PlpEncodingException)?.error
}
