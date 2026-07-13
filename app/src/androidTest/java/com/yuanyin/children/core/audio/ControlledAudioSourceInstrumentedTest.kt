package com.yuanyin.children.core.audio

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ControlledAudioSourceInstrumentedTest {
    @Test
    fun playsPublicLoudnessSampleForExternalMicrophoneValidation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(
            "Controlled external audio source was not explicitly enabled",
            InstrumentationRegistry.getArguments().getString("enableControlledAudioSource") == "true",
        )
        val context = instrumentation.targetContext
        val audioManager = context.getSystemService(AudioManager::class.java)
        val originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val signalFile = File(context.cacheDir, "controlled-external-source.wav")
        instrumentation.context.assets.open("audio/matrix/strength-loud.wav").use { input ->
            signalFile.outputStream().use { output -> input.copyTo(output) }
        }
        val player =
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(signalFile.absolutePath)
                isLooping = true
                setVolume(1f, 1f)
                prepare()
            }
        try {
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                0,
            )
            player.start()
            SystemClock.sleep(45_000)
        } finally {
            runCatching { player.stop() }
            player.release()
            signalFile.delete()
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, originalVolume, 0)
        }
    }
}
