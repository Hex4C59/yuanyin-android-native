package com.yuanyin.children.core.audio

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAudioPlaybackTest {
    @Test
    fun `preload stays silent and a matching tap reuses preparation exactly once`() =
        runTest {
            val fixture = fixture()
            val source = AudioSource.Remote("https://emotionannotation.siat.ac.cn/lansys/local-media/one.mp3")
            assertEquals(AudioOperationResult.Accepted, fixture.playback.preload(source))
            fixture.engine.listener?.onReady()
            assertEquals(AudioPlaybackState.Preloading(source), fixture.playback.state.value)
            assertEquals(0, fixture.engine.playCalls)
            fixture.playback.play(source)
            assertEquals(1, fixture.engine.prepares)
            assertEquals(1, fixture.engine.playCalls)
            assertEquals(AudioPlaybackState.Preparing(source), fixture.playback.state.value)
            fixture.engine.listener?.onPlayingChanged(true)
            assertTrue(fixture.playback.state.value is AudioPlaybackState.Playing)
            assertEquals(AudioOperationResult.Failure(AudioError.Busy), fixture.playback.preload(source))
            fixture.playback.stop()
        }

    @Test
    fun `a failed preload retries on tap and never replaces a different selected source`() =
        runTest {
            val fixture = fixture()
            val source = AudioSource.Remote("https://emotionannotation.siat.ac.cn/lansys/local-media/one.mp3")
            fixture.playback.preload(source)
            fixture.engine.listener?.onError(AudioError.Network)
            runCurrent()
            assertEquals(AudioPlaybackState.Idle, fixture.playback.state.value)
            fixture.playback.play(source)
            assertEquals(2, fixture.engine.prepares)
            fixture.playback.stop()
            fixture.playback.preload(source)
            fixture.playback.play(fixture.source)
            assertEquals("file:///resolved.wav", fixture.engine.preparedUri)
            assertEquals(2, fixture.engine.playCalls)
            fixture.playback.stop()
        }

    @Test
    fun `cancelling a warming question releases its source without starting playback`() =
        runTest {
            val fixture = fixture()
            val source = AudioSource.Remote("https://emotionannotation.siat.ac.cn/lansys/local-media/one.mp3")
            fixture.engine.waitForWarmUp = true
            val preload = async { fixture.playback.preload(source) }
            runCurrent()
            assertEquals(AudioPlaybackState.Preloading(source), fixture.playback.state.value)
            preload.cancel()
            runCurrent()
            assertEquals(AudioPlaybackState.Idle, fixture.playback.state.value)
            assertTrue(preload.isCancelled)
            assertEquals(0, fixture.engine.prepares)
            assertEquals(0, fixture.engine.playCalls)
            assertEquals(1, fixture.engine.stopCalls)
        }

    @Test
    fun `preload respects resolver and is discarded on background and cache clear`() =
        runTest {
            val source = AudioSource.Remote("https://emotionannotation.siat.ac.cn/lansys/local-media/one.mp3")
            val invalid = fixture(resolveError = AudioError.UnsupportedFormat)
            assertEquals(AudioOperationResult.Failure(AudioError.UnsupportedFormat), invalid.playback.preload(source))
            assertEquals(0, invalid.engine.prepares)
            val fixture = fixture()
            fixture.playback.preload(source)
            VisibleAudioPlaybackBoundary(fixture.playback, this).onStop(unusedLifecycleOwner())
            runCurrent()
            assertEquals(AudioPlaybackState.Idle, fixture.playback.state.value)
            assertEquals(1, fixture.engine.stopCalls)
            fixture.playback.preload(source)
            fixture.playback.clearCache()
            assertEquals(2, fixture.engine.stopCalls)
            assertEquals(0, fixture.engine.playCalls)
        }

    @Test
    fun `play resolves source and follows ready playing pause resume and seek`() =
        runTest {
            val fixture = fixture()

            assertEquals(AudioOperationResult.Accepted, fixture.playback.play(fixture.source))
            assertEquals(AudioPlaybackState.Preparing(fixture.source), fixture.playback.state.value)
            assertEquals("file:///resolved.wav", fixture.engine.preparedUri)

            fixture.engine.duration = 2_000
            fixture.engine.position = 250
            fixture.engine.listener?.onReady()
            fixture.engine.listener?.onPlayingChanged(true)
            assertEquals(AudioPlaybackState.Playing(fixture.source, 250, 2_000), fixture.playback.state.value)

            assertEquals(AudioOperationResult.Accepted, fixture.playback.pause())
            assertEquals(AudioPlaybackState.Paused(fixture.source, 250, 2_000), fixture.playback.state.value)
            assertEquals(AudioOperationResult.Accepted, fixture.playback.seekTo(1_000))
            assertEquals(1_000, fixture.engine.position)
            assertEquals(AudioOperationResult.Accepted, fixture.playback.resume())
            assertTrue(fixture.playback.state.value is AudioPlaybackState.Playing)
            fixture.playback.stop()
        }

    @Test
    fun `completion emits event and removes generated playback file`() =
        runTest {
            val fixture = fixture(generated = true)
            val event = async { fixture.playback.events.first() }
            runCurrent()
            fixture.playback.play(fixture.source)

            fixture.engine.listener?.onCompleted()
            runCurrent()

            assertEquals(AudioPlaybackEvent.Completed(fixture.source), event.await())
            assertEquals(AudioPlaybackState.Idle, fixture.playback.state.value)
            assertEquals(listOf("generated"), fixture.resolver.cleanedIds)
        }

    @Test
    fun `audio focus interruption pauses and emits reason`() =
        runTest {
            val fixture = fixture()
            val event = async { fixture.playback.events.first() }
            runCurrent()
            fixture.playback.play(fixture.source)
            fixture.engine.listener?.onPlayingChanged(true)

            fixture.engine.listener?.onInterrupted(AudioError.AudioFocusDenied)

            assertEquals(
                AudioPlaybackEvent.Interrupted(fixture.source, AudioError.AudioFocusDenied),
                event.await(),
            )
            assertTrue(fixture.playback.state.value is AudioPlaybackState.Paused)
            fixture.playback.stop()
        }

    @Test
    fun `engine failure cleans generated source and exposes recoverable failure`() =
        runTest {
            val fixture = fixture(generated = true)
            fixture.playback.play(fixture.source)

            fixture.engine.listener?.onError(AudioError.UnsupportedFormat)
            runCurrent()

            assertEquals(
                AudioPlaybackState.Failed(fixture.source, AudioError.UnsupportedFormat),
                fixture.playback.state.value,
            )
            assertEquals(listOf("generated"), fixture.resolver.cleanedIds)
            assertEquals(AudioOperationResult.Accepted, fixture.playback.play(fixture.source))
            fixture.playback.stop()
        }

    @Test
    fun `new playback replaces previous source and cache clear stops playback`() =
        runTest {
            val fixture = fixture(generated = true)
            val replacement = AudioSource.Remote("https://emotionannotation.siat.ac.cn/replacement.wav")
            fixture.playback.play(fixture.source)

            fixture.playback.play(replacement)

            assertEquals(listOf("generated"), fixture.resolver.cleanedIds)
            assertEquals(1, fixture.engine.stopCalls)
            assertEquals(AudioOperationResult.Accepted, fixture.playback.clearCache())
            assertEquals(1, fixture.engine.clearCacheCalls)
            assertEquals(AudioPlaybackState.Idle, fixture.playback.state.value)
        }

    @Test
    fun `resolver failure rejects source without preparing engine`() =
        runTest {
            val fixture = fixture(resolveError = AudioError.UnsupportedFormat)

            assertEquals(
                AudioOperationResult.Failure(AudioError.UnsupportedFormat),
                fixture.playback.play(fixture.source),
            )
            assertEquals(
                AudioPlaybackState.Failed(fixture.source, AudioError.UnsupportedFormat),
                fixture.playback.state.value,
            )
            assertEquals(null, fixture.engine.preparedUri)
        }

    @Test
    fun `visible lifecycle boundary pauses active playback`() =
        runTest {
            val fixture = fixture()
            fixture.playback.play(fixture.source)
            fixture.engine.listener?.onPlayingChanged(true)
            val boundary = VisibleAudioPlaybackBoundary(fixture.playback, this)

            boundary.onStop(unusedLifecycleOwner())
            runCurrent()

            assertEquals(1, fixture.engine.pauseCalls)
            assertTrue(fixture.playback.state.value is AudioPlaybackState.Paused)
        }

    private fun TestScope.fixture(
        generated: Boolean = false,
        resolveError: AudioError? = null,
    ): PlaybackFixture {
        val source = AudioSource.Local(audioFile("source", AudioContainer.Wav))
        val resolver = FakeAudioSourceResolver(resolveError, generated)
        val engine = FakePlaybackEngine()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val playback = DefaultAudioPlayback(resolver, engine, backgroundScope, dispatcher)
        return PlaybackFixture(playback, resolver, engine, source)
    }

    private fun unusedLifecycleOwner() =
        object : LifecycleOwner {
            override val lifecycle: Lifecycle
                get() = error("Not used")
        }
}

private data class PlaybackFixture(
    val playback: DefaultAudioPlayback,
    val resolver: FakeAudioSourceResolver,
    val engine: FakePlaybackEngine,
    val source: AudioSource,
)

private class FakeAudioSourceResolver(
    private val error: AudioError?,
    private val generated: Boolean,
) : AudioSourceResolver {
    val cleanedIds = mutableListOf<String>()

    override suspend fun resolve(source: AudioSource): AudioSourceResolutionResult =
        error?.let(AudioSourceResolutionResult::Failure)
            ?: AudioSourceResolutionResult.Success(
                ResolvedAudioSource(
                    uri = if (source is AudioSource.Remote) source.url else "file:///resolved.wav",
                    generatedFile = audioFile("generated", AudioContainer.Wav).takeIf { generated },
                ),
            )

    override suspend fun cleanup(source: ResolvedAudioSource) {
        source.generatedFile?.let { cleanedIds += it.id }
    }
}

private class FakePlaybackEngine : PlaybackEngine {
    override var listener: PlaybackEngine.Listener? = null
    override var positionMillis: Long
        get() = position
        set(value) {
            position = value
        }
    override var durationMillis: Long?
        get() = duration
        set(value) {
            duration = value
        }
    var position = 0L
    var duration: Long? = null
    var preparedUri: String? = null
    var pauseCalls = 0
    var stopCalls = 0
    var clearCacheCalls = 0

    var prepares = 0
    var playCalls = 0
    var waitForWarmUp = false

    override suspend fun warmUp() {
        if (waitForWarmUp) awaitCancellation()
    }

    override fun prepare(uri: String) {
        prepares += 1
        preparedUri = uri
    }

    override fun pause() {
        pauseCalls += 1
    }

    override fun play() {
        playCalls += 1
    }

    override fun seekTo(positionMillis: Long) {
        position = positionMillis
    }

    override fun stop() {
        stopCalls += 1
    }

    override fun clearCache() {
        clearCacheCalls += 1
    }

    override fun release() = Unit
}

private fun audioFile(
    id: String,
    container: AudioContainer,
) = AudioFile(id, "/cache/audio/$id.${container.name.lowercase()}", AudioFilePurpose.PlaybackCache, container)
