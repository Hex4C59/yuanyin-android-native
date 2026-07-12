package com.yuanyin.children.core.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import java.util.concurrent.Executor

fun interface AudioPermissionChecker {
    fun hasRecordPermission(): Boolean
}

class AndroidAudioPermissionChecker(
    private val context: Context,
) : AudioPermissionChecker {
    override fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
}

interface AudioRecordDriver {
    fun start()

    fun read(buffer: ByteArray): Int

    fun stop()

    fun release()
}

fun interface AudioRecordDriverFactory {
    fun create(
        configuration: AudioCaptureConfiguration,
        onInterrupted: (AudioError) -> Unit,
    ): AudioRecordDriver
}

class AndroidAudioRecordDriverFactory(
    private val context: Context,
    private val callbackExecutor: Executor,
) : AudioRecordDriverFactory {
    override fun create(
        configuration: AudioCaptureConfiguration,
        onInterrupted: (AudioError) -> Unit,
    ): AudioRecordDriver {
        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("Record audio permission was revoked")
        }
        val format = configuration.format
        require(format == PcmAudioFormat.SpeechAnalysis && configuration.container == AudioContainer.RawPcm)
        val platformBufferSize =
            AudioRecord.getMinBufferSize(
                format.sampleRateHz,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        check(platformBufferSize > 0) { "PCM capture is unavailable" }
        val audioRecord =
            AudioRecord
                .Builder()
                .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                .setAudioFormat(
                    AudioFormat
                        .Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(format.sampleRateHz)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build(),
                ).setBufferSizeInBytes(maxOf(platformBufferSize, configuration.bufferSizeBytes * 2))
                .build()
        check(audioRecord.state == AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            "AudioRecord initialization failed"
        }
        return AndroidAudioRecordDriver(audioRecord, callbackExecutor, onInterrupted)
    }
}

private class AndroidAudioRecordDriver(
    private val audioRecord: AudioRecord,
    callbackExecutor: Executor,
    private val onInterrupted: (AudioError) -> Unit,
) : AudioRecordDriver {
    private var routedDeviceId: Int? = null
    private val callback =
        object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: MutableList<android.media.AudioRecordingConfiguration>) {
                val configuration =
                    configs.firstOrNull { it.clientAudioSessionId == audioRecord.audioSessionId } ?: return
                if (configuration.isClientSilenced) {
                    onInterrupted(AudioError.Interrupted)
                    return
                }
                val newDeviceId = configuration.audioDevice?.id ?: return
                val oldDeviceId = routedDeviceId
                routedDeviceId = newDeviceId
                if (oldDeviceId != null && oldDeviceId != newDeviceId) {
                    onInterrupted(AudioError.InputDeviceChanged)
                }
            }
        }

    init {
        audioRecord.registerAudioRecordingCallback(callbackExecutor, callback)
    }

    override fun start() {
        audioRecord.startRecording()
        check(audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "AudioRecord did not start" }
    }

    override fun read(buffer: ByteArray): Int = audioRecord.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING)

    override fun stop() {
        if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
            audioRecord.stop()
        }
    }

    override fun release() {
        audioRecord.unregisterAudioRecordingCallback(callback)
        audioRecord.release()
    }
}
