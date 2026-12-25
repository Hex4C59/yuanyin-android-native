package com.yuanyin.children.ui

import androidx.media3.common.C
import androidx.media3.common.Player
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

@OptIn(ExperimentalCoroutinesApi::class)
class InternalMediaVideoCutoffTest {
    @Test
    fun waitsThroughBufferingAndStopsWhenMediaPositionReachesTarget() =
        runTest {
            val state =
                FakePlaybackState(
                    playbackState = Player.STATE_BUFFERING,
                    isPlaying = false,
                    duration = C.TIME_UNSET,
                    currentPosition = 0L,
                )
            val cutoff =
                async {
                    awaitMediaPlaybackCutoff(
                        player = state.asPlayer(),
                        maxPlaybackDurationMillis = 1_500L,
                        playbackSpeed = 1f,
                        pollIntervalMillis = 25L,
                    )
                }

            advanceTimeBy(5_000L)
            runCurrent()
            assertFalse("Buffering must not trigger wall-clock cutoff", cutoff.isCompleted)

            state.playbackState = Player.STATE_READY
            state.isPlaying = true
            state.duration = 6_000L
            state.currentPosition = 900L
            advanceTimeBy(100L)
            runCurrent()
            assertFalse("Cutoff must wait until media position reaches target", cutoff.isCompleted)

            state.currentPosition = 1_500L
            advanceTimeBy(25L)
            runCurrent()
            assertTrue(cutoff.isCompleted)
            assertEquals(true, cutoff.await())
        }

    @Test
    fun stopsAtShorterMediaDurationOnceDurationBecomesKnown() =
        runTest {
            val state =
                FakePlaybackState(
                    playbackState = Player.STATE_READY,
                    isPlaying = true,
                    duration = C.TIME_UNSET,
                    currentPosition = 400L,
                )
            val cutoff =
                async {
                    awaitMediaPlaybackCutoff(
                        player = state.asPlayer(),
                        maxPlaybackDurationMillis = 4_000L,
                        playbackSpeed = 0.3f,
                        pollIntervalMillis = 25L,
                    )
                }

            advanceTimeBy(100L)
            runCurrent()
            assertFalse(cutoff.isCompleted)

            state.duration = 1_200L
            state.currentPosition = 1_200L
            advanceTimeBy(25L)
            runCurrent()
            assertTrue(cutoff.isCompleted)
            assertEquals(true, cutoff.await())
        }

    @Test
    fun returnsFalseWhenPlayerReachesEndedBeforeCutoff() =
        runTest {
            val state =
                FakePlaybackState(
                    playbackState = Player.STATE_READY,
                    isPlaying = true,
                    duration = 5_000L,
                    currentPosition = 500L,
                )
            val cutoff =
                async {
                    awaitMediaPlaybackCutoff(
                        player = state.asPlayer(),
                        maxPlaybackDurationMillis = 3_000L,
                        playbackSpeed = 1f,
                        pollIntervalMillis = 25L,
                    )
                }

            advanceTimeBy(100L)
            runCurrent()
            assertFalse(cutoff.isCompleted)

            state.playbackState = Player.STATE_ENDED
            state.isPlaying = false
            advanceTimeBy(25L)
            runCurrent()
            assertTrue(cutoff.isCompleted)
            assertEquals(false, cutoff.await())
        }
}

private class FakePlaybackState(
    var playbackState: Int,
    var isPlaying: Boolean,
    var duration: Long,
    var currentPosition: Long,
) {
    fun asPlayer(): Player =
        Proxy.newProxyInstance(
            Player::class.java.classLoader,
            arrayOf(Player::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "getPlaybackState" -> playbackState
                "isPlaying" -> isPlaying
                "getDuration" -> duration
                "getCurrentPosition" -> currentPosition
                else -> error("Unexpected Player call: ${method.name}")
            }
        } as Player
}
