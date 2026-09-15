package com.yuanyin.children.core.audio.analysis

import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.PcmAudioFormat
import com.yuanyin.children.core.audio.createPcmWavHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AudioFormatBoundaryTest {
    @Test
    fun `analysis accepts declared wav content even when the filename says pcm`() {
        val file = File.createTempFile("analysis-wav-", ".pcm")
        try {
            val pcm = ByteArray(800) { index -> index.toByte() }
            file.writeBytes(createPcmWavHeader(PcmAudioFormat.SpeechAnalysis, pcm.size.toLong()) + pcm)

            assertNull(validateAnalysisWav(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `analysis rejects raw pcm even when the filename says wav`() {
        val file = File.createTempFile("analysis-pcm-", ".wav")
        try {
            file.writeBytes(ByteArray(800) { index -> index.toByte() })

            assertEquals(AnalysisWavValidationError.InvalidWav, validateAnalysisWav(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `declared container does not come from the filename extension`() {
        val wavNamedPcm =
            AudioFile(
                "wav_named_pcm",
                "/cache/audio/input.pcm",
                AudioFilePurpose.Recording,
                AudioContainer.Wav,
            )
        val pcmNamedWav =
            AudioFile(
                "pcm_named_wav",
                "/cache/audio/input.wav",
                AudioFilePurpose.Recording,
                AudioContainer.RawPcm,
            )

        assertTrue(wavNamedPcm.isAnalysisWav())
        assertFalse(pcmNamedWav.isAnalysisWav())
    }
}
