package com.yuanyin.children.core.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PcmWavHeaderTest {
    @Test
    fun `header describes canonical speech pcm without changing sample bytes`() {
        val header = createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, 32_000)

        assertEquals(44, header.size)
        assertArrayEquals("RIFF".toByteArray(), header.copyOfRange(0, 4))
        assertEquals(32_036, header.littleEndianInt(4))
        assertArrayEquals("WAVEfmt ".toByteArray(), header.copyOfRange(8, 16))
        assertEquals(1, header.littleEndianShort(20))
        assertEquals(1, header.littleEndianShort(22))
        assertEquals(16_000, header.littleEndianInt(24))
        assertEquals(32_000, header.littleEndianInt(28))
        assertEquals(2, header.littleEndianShort(32))
        assertEquals(16, header.littleEndianShort(34))
        assertArrayEquals("data".toByteArray(), header.copyOfRange(36, 40))
        assertEquals(32_000, header.littleEndianInt(40))
    }

    @Test
    fun `header rejects empty partial-frame and oversized pcm`() {
        assertThrows(IllegalArgumentException::class.java) {
            createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, 3)
        }
        assertThrows(IllegalArgumentException::class.java) {
            createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, 0xFFFF_FFFFL)
        }
    }

    @Test
    fun `remote resolver only accepts current internal host`() =
        kotlinx.coroutines.test.runTest {
            val resolver = DefaultAudioSourceResolver(UnusedFileStore)

            assertTrueSuccess(resolver.resolve(AudioSource.Remote("https://emotionannotation.siat.ac.cn/audio/a.wav")))
            assertEquals(
                AudioSourceResolutionResult.Failure(AudioError.UnsupportedFormat),
                resolver.resolve(AudioSource.Remote("https://10.10.16.135/audio/a.wav")),
            )
            assertEquals(
                AudioSourceResolutionResult.Failure(AudioError.UnsupportedFormat),
                resolver.resolve(AudioSource.Remote("http://example.com/audio/a.wav")),
            )
        }

    private fun assertTrueSuccess(result: AudioSourceResolutionResult) {
        check(result is AudioSourceResolutionResult.Success)
    }

    private fun ByteArray.littleEndianInt(offset: Int): Int =
        ByteBuffer.wrap(this, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun ByteArray.littleEndianShort(offset: Int): Int =
        ByteBuffer
            .wrap(this, offset, 2)
            .order(ByteOrder.LITTLE_ENDIAN)
            .short
            .toInt()
}

private data object UnusedFileStore : AudioFileStore {
    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult = error("Not used")

    override suspend fun inspect(file: AudioFile): AudioFileInfoResult = error("Not used")

    override suspend fun delete(file: AudioFile): AudioOperationResult = error("Not used")

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ): AudioCleanupResult = error("Not used")
}
