package com.yuanyin.children.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AudioContractsTest {
    @Test
    fun `speech analysis format is explicit and stable`() {
        val format = PcmAudioFormat.SpeechAnalysis

        assertEquals(16_000, format.sampleRateHz)
        assertEquals(1, format.channelCount)
        assertEquals(PcmSampleEncoding.Signed16Bit, format.encoding)
        assertEquals(PcmEndianness.LittleEndian, format.endianness)
        assertEquals(2, format.bytesPerFrame)
        assertEquals(16_000, format.frameCount(32_000))
        assertEquals(1_000, format.durationMillis(32_000))
    }

    @Test
    fun `pcm byte count must contain complete frames`() {
        assertThrows(IllegalArgumentException::class.java) {
            PcmAudioFormat.SpeechAnalysis.frameCount(3)
        }
    }

    @Test
    fun `speech capture configuration writes bounded raw pcm`() {
        val configuration = AudioCaptureConfiguration.speechAnalysis(bufferSizeBytes = 4_096)

        assertEquals(PcmAudioFormat.SpeechAnalysis, configuration.format)
        assertEquals(AudioContainer.RawPcm, configuration.container)
        assertEquals(4_096, configuration.bufferSizeBytes)
        assertEquals(10_000, configuration.maxDurationMillis)
    }

    @Test
    fun `capture configuration rejects partial frames and implicit wav conversion`() {
        assertThrows(IllegalArgumentException::class.java) {
            AudioCaptureConfiguration.speechAnalysis(bufferSizeBytes = 3)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AudioCaptureConfiguration(
                format = PcmAudioFormat.SpeechAnalysis,
                container = AudioContainer.Wav,
                bufferSizeBytes = 4_096,
                maxDurationMillis = 10_000,
            )
        }
    }

    @Test
    fun `audio file requires opaque id and normalized absolute path`() {
        val file = recordingFile()

        assertEquals("recording_1", file.id)
        assertThrows(IllegalArgumentException::class.java) {
            file.copy(id = "recording/1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            file.copy(absolutePath = "/cache/audio/../token")
        }
        assertThrows(IllegalArgumentException::class.java) {
            file.copy(absolutePath = "cache/audio/recording.pcm")
        }
    }

    @Test
    fun `recording duration is derived from actual pcm bytes`() {
        val recording =
            AudioRecording.fromBytes(
                file = recordingFile(),
                format = PcmAudioFormat.SpeechAnalysis,
                byteCount = 320_000,
            )

        assertEquals(10_000, recording.durationMillis)
    }

    @Test
    fun `recording rejects mismatched duration and non pcm file`() {
        assertThrows(IllegalArgumentException::class.java) {
            AudioRecording.fromBytes(
                file = recordingFile(),
                format = PcmAudioFormat.SpeechAnalysis,
                byteCount = 0,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            AudioRecording(
                file = recordingFile(),
                format = PcmAudioFormat.SpeechAnalysis,
                byteCount = 32_000,
                durationMillis = 999,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            AudioRecording.fromBytes(
                file = recordingFile().copy(container = AudioContainer.Wav),
                format = PcmAudioFormat.SpeechAnalysis,
                byteCount = 32_000,
            )
        }
    }

    @Test
    fun `playback timeline rejects impossible positions`() {
        val source = AudioSource.Local(recordingFile())

        assertThrows(IllegalArgumentException::class.java) {
            AudioPlaybackState.Playing(source, positionMillis = -1, durationMillis = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AudioPlaybackState.Paused(source, positionMillis = 1_001, durationMillis = 1_000)
        }
    }

    @Test
    fun `cleanup counts and remote source are validated`() {
        assertThrows(IllegalArgumentException::class.java) {
            AudioCleanupResult(deletedFiles = -1, reclaimedBytes = 0, failedFiles = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AudioSource.Remote(" ")
        }
    }

    private fun recordingFile() =
        AudioFile(
            id = "recording_1",
            absolutePath = "/cache/audio/recording.pcm",
            purpose = AudioFilePurpose.Recording,
            container = AudioContainer.RawPcm,
        )
}
