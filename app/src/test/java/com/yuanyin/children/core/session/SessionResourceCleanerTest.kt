package com.yuanyin.children.core.session

import com.yuanyin.children.core.audio.AudioCaptureConfiguration
import com.yuanyin.children.core.audio.AudioCaptureEvent
import com.yuanyin.children.core.audio.AudioCaptureState
import com.yuanyin.children.core.audio.AudioCleanupResult
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFile
import com.yuanyin.children.core.audio.AudioFileInfoResult
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioPlaybackEvent
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.AudioSource
import com.yuanyin.children.core.audio.LeveledAudioCapture
import com.yuanyin.children.core.audio.analysis.PlpExtractionResult
import com.yuanyin.children.core.audio.analysis.PlpExtractor
import com.yuanyin.children.core.audio.analysis.PlpFeatureFile
import com.yuanyin.children.core.storage.TemporaryFileCleanupResult
import com.yuanyin.children.profile.data.AvatarCrop
import com.yuanyin.children.profile.data.AvatarDraft
import com.yuanyin.children.profile.data.AvatarImageProcessor
import com.yuanyin.children.profile.data.AvatarImageResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionResourceCleanerTest {
    @Test
    fun `stops active media and clears only session temporary resources`() =
        runTest {
            val capture = FakeSessionCapture(AudioCaptureState.Starting)
            val playback =
                FakeSessionPlayback(
                    AudioPlaybackState.Preparing(AudioSource.Remote("https://emotionannotation.siat.ac.cn/audio.mp3")),
                )
            val files = FakeSessionAudioFileStore()
            val plp = FakeSessionPlpExtractor()
            val avatars = FakeSessionAvatarProcessor()
            val cleaner = DefaultSessionResourceCleaner(capture, playback, files, plp, avatars)

            assertTrue(cleaner.stopActiveMedia().isSuccessful)
            assertTrue(cleaner.clearTemporaryResources().isSuccessful)

            assertEquals(1, capture.cancelCalls)
            assertEquals(1, playback.stopCalls)
            assertEquals(
                setOf(AudioFilePurpose.Recording, AudioFilePurpose.AlgorithmIntermediate),
                files.clearedPurposes,
            )
            assertEquals(1, plp.clearCalls)
            assertEquals(1, avatars.clearCalls)
        }

    @Test
    fun `reports each failed resource without skipping later cleanup`() =
        runTest {
            val capture = FakeSessionCapture(AudioCaptureState.Recording(rawFile(), 1))
            val playback = FakeSessionPlayback(AudioPlaybackState.Idle)
            val files = FakeSessionAudioFileStore(failedFiles = 1)
            val plp = FakeSessionPlpExtractor(failedFiles = 2)
            val avatars = FakeSessionAvatarProcessor(failedFiles = 1)
            capture.cancelResult = AudioOperationResult.Failure(com.yuanyin.children.core.audio.AudioError.FileIo)
            val cleaner = DefaultSessionResourceCleaner(capture, playback, files, plp, avatars)

            val result =
                SessionCleanupResult(
                    cleaner.stopActiveMedia().failures + cleaner.clearTemporaryResources().failures,
                )

            assertEquals(
                setOf(
                    SessionCleanupFailure.AudioCapture,
                    SessionCleanupFailure.AudioFiles,
                    SessionCleanupFailure.PlpFiles,
                    SessionCleanupFailure.AvatarDrafts,
                ),
                result.failures,
            )
            assertEquals(1, plp.clearCalls)
            assertEquals(1, avatars.clearCalls)
        }

    private fun rawFile() =
        AudioFile(
            id = "session-recording",
            absolutePath = "/audio/session-recording.pcm",
            purpose = AudioFilePurpose.Recording,
            container = AudioContainer.RawPcm,
        )
}

private class FakeSessionCapture(
    initialState: AudioCaptureState,
) : LeveledAudioCapture {
    override val state = MutableStateFlow(initialState)
    override val events: Flow<AudioCaptureEvent> = MutableSharedFlow()
    override val inputLevelPercent = MutableStateFlow(0)
    override val inputLevelSamples: Flow<Int> = MutableSharedFlow()
    var cancelResult: AudioOperationResult = AudioOperationResult.Accepted
    var cancelCalls = 0

    override suspend fun start(
        target: AudioFile,
        configuration: AudioCaptureConfiguration,
    ) = AudioOperationResult.Accepted

    override suspend fun stop() = AudioOperationResult.Accepted

    override suspend fun cancel(): AudioOperationResult {
        cancelCalls += 1
        return cancelResult
    }

    override suspend fun interrupt(error: com.yuanyin.children.core.audio.AudioError) = AudioOperationResult.Accepted
}

private class FakeSessionPlayback(
    initialState: AudioPlaybackState,
) : AudioPlayback {
    override val state = MutableStateFlow(initialState)
    override val events: Flow<AudioPlaybackEvent> = MutableSharedFlow()
    var stopCalls = 0

    override suspend fun play(source: AudioSource) = AudioOperationResult.Accepted

    override suspend fun pause() = AudioOperationResult.Accepted

    override suspend fun resume() = AudioOperationResult.Accepted

    override suspend fun seekTo(positionMillis: Long) = AudioOperationResult.Accepted

    override suspend fun stop(): AudioOperationResult {
        stopCalls += 1
        return AudioOperationResult.Accepted
    }

    override suspend fun clearCache() = AudioOperationResult.Accepted

    override fun release() = Unit
}

private class FakeSessionAudioFileStore(
    private val failedFiles: Int = 0,
) : AudioFileStore {
    val clearedPurposes = mutableSetOf<AudioFilePurpose>()

    override suspend fun createTemporary(
        purpose: AudioFilePurpose,
        container: AudioContainer,
    ): AudioFileResult = error("Not used")

    override suspend fun inspect(file: AudioFile): AudioFileInfoResult = error("Not used")

    override suspend fun delete(file: AudioFile): AudioOperationResult = error("Not used")

    override suspend fun clearExpired(
        purpose: AudioFilePurpose,
        createdBeforeEpochMillis: Long,
    ): AudioCleanupResult {
        clearedPurposes += purpose
        return AudioCleanupResult(0, 0, failedFiles)
    }
}

private class FakeSessionPlpExtractor(
    private val failedFiles: Int = 0,
) : PlpExtractor {
    var clearCalls = 0

    override suspend fun extract(wav: AudioFile): PlpExtractionResult = error("Not used")

    override suspend fun delete(file: PlpFeatureFile): Boolean = error("Not used")

    override suspend fun clearTemporary(): TemporaryFileCleanupResult {
        clearCalls += 1
        return TemporaryFileCleanupResult(0, failedFiles)
    }
}

private class FakeSessionAvatarProcessor(
    private val failedFiles: Int = 0,
) : AvatarImageProcessor {
    var clearCalls = 0

    override suspend fun prepare(uri: String): AvatarImageResult<AvatarDraft> = error("Not used")

    override suspend fun crop(
        draft: AvatarDraft,
        crop: AvatarCrop,
    ): AvatarImageResult<ByteArray> = error("Not used")

    override suspend fun delete(draft: AvatarDraft) = Unit

    override suspend fun clearTemporary(): TemporaryFileCleanupResult {
        clearCalls += 1
        return TemporaryFileCleanupResult(0, failedFiles)
    }
}
