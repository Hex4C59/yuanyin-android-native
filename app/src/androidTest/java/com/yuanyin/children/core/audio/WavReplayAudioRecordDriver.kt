package com.yuanyin.children.core.audio

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

/**
 * Feeds pre-recorded 16 kHz mono 16-bit PCM WAV samples through [DefaultAudioCapture]
 * so instrumented E2E tests exercise the full recording, DSP, upload, and UI pipeline
 * without requiring live microphone speech.
 */
class WavReplayAudioController(
    private val testContext: Context = InstrumentationRegistry.getInstrumentation().context,
    private val chunkDelayMillis: Long = 20L,
) {
    @Volatile
    private var nextSample: ReplaySample? = null

    @Volatile
    private var activeSession: ActiveReplaySession? = null

    fun setNextAsset(assetPath: String) {
        val wavBytes = testContext.assets.open(assetPath).use { it.readBytes() }
        nextSample = ReplaySample(extractSpeechPcm16(wavBytes))
    }

    fun setNextFile(file: File) {
        nextSample = ReplaySample(extractSpeechPcm16(file.readBytes()))
    }

    fun createFactory(): AudioRecordDriverFactory =
        AudioRecordDriverFactory { configuration, _ ->
            require(
                configuration.format == PcmAudioFormat.SpeechAnalysis &&
                    configuration.container == AudioContainer.RawPcm,
            ) {
                "Unsupported capture configuration for WAV replay: $configuration"
            }
            val sample =
                requireNotNull(nextSample) {
                    "No WAV sample configured before starting replay recording"
                }
            val session = ActiveReplaySession(sample, chunkDelayMillis)
            activeSession = session
            session
        }

    fun awaitSampleConsumed(timeoutMillis: Long = 10_000L): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        var session = activeSession
        while (session == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(10L)
            session = activeSession
        }
        val current = session ?: return false
        val remaining = (deadline - System.currentTimeMillis()).coerceAtLeast(1L)
        return current.sampleConsumedLatch.await(remaining, TimeUnit.MILLISECONDS)
    }

    fun clearSession() {
        activeSession = null
    }
}

private class ReplaySample(
    val pcmBytes: ByteArray,
)

private class ActiveReplaySession(
    private val sample: ReplaySample,
    private val chunkDelayMillis: Long,
) : AudioRecordDriver {
    val sampleConsumedLatch = CountDownLatch(1)
    private val running = AtomicBoolean(false)
    private var offset = 0

    override fun start() {
        offset = 0
        running.set(true)
    }

    override fun read(buffer: ByteArray): Int {
        if (!running.get()) {
            throw IllegalStateException("Replay driver stopped")
        }
        if (chunkDelayMillis > 0L) {
            try {
                Thread.sleep(chunkDelayMillis)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IllegalStateException("Replay driver interrupted")
            }
        }
        if (!running.get()) {
            throw IllegalStateException("Replay driver stopped")
        }
        val remaining = sample.pcmBytes.size - offset
        return if (remaining > 0) {
            val count = min(buffer.size, remaining)
            System.arraycopy(sample.pcmBytes, offset, buffer, 0, count)
            offset += count
            if (offset >= sample.pcmBytes.size) {
                sampleConsumedLatch.countDown()
            }
            count
        } else {
            sampleConsumedLatch.countDown()
            buffer.fill(0)
            buffer.size
        }
    }

    override fun stop() {
        running.set(false)
    }

    override fun release() {
        running.set(false)
        sampleConsumedLatch.countDown()
    }
}

internal fun extractSpeechPcm16(wavBytes: ByteArray): ByteArray {
    require(wavBytes.size >= 44) { "WAV payload too short: ${wavBytes.size} bytes" }
    val header = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)
    require(
        wavBytes[0] == 'R'.code.toByte() &&
            wavBytes[1] == 'I'.code.toByte() &&
            wavBytes[2] == 'F'.code.toByte() &&
            wavBytes[3] == 'F'.code.toByte() &&
            wavBytes[8] == 'W'.code.toByte() &&
            wavBytes[9] == 'A'.code.toByte() &&
            wavBytes[10] == 'V'.code.toByte() &&
            wavBytes[11] == 'E'.code.toByte(),
    ) {
        "Invalid RIFF/WAVE header"
    }

    var cursor = 12
    var audioFormat = -1
    var channels = -1
    var sampleRate = -1
    var bitsPerSample = -1
    var dataOffset = -1
    var dataSize = -1

    while (cursor + 8 <= wavBytes.size) {
        val chunkId = String(wavBytes, cursor, 4, Charsets.US_ASCII)
        val chunkSize = header.getInt(cursor + 4)
        val payloadStart = cursor + 8
        require(chunkSize >= 0 && payloadStart + chunkSize <= wavBytes.size) {
            "Malformed WAV chunk '$chunkId' size=$chunkSize"
        }
        when (chunkId) {
            "fmt " -> {
                require(chunkSize >= 16) { "WAV fmt chunk too small: $chunkSize" }
                audioFormat = header.getShort(payloadStart).toInt() and 0xFFFF
                channels = header.getShort(payloadStart + 2).toInt() and 0xFFFF
                sampleRate = header.getInt(payloadStart + 4)
                bitsPerSample = header.getShort(payloadStart + 14).toInt() and 0xFFFF
            }
            "data" -> {
                dataOffset = payloadStart
                dataSize = chunkSize
            }
        }
        cursor = payloadStart + chunkSize + (chunkSize and 1)
    }

    require(audioFormat == 1 && channels == 1 && sampleRate == 16_000 && bitsPerSample == 16) {
        "Expected 16 kHz mono 16-bit PCM WAV, got fmt=$audioFormat ch=$channels sr=$sampleRate bps=$bitsPerSample"
    }
    require(dataOffset >= 0 && dataSize > 0) { "WAV data chunk missing or empty" }
    return wavBytes.copyOfRange(dataOffset, dataOffset + dataSize)
}
