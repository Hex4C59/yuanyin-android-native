package com.yuanyin.children.ui

import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
import com.yuanyin.children.R
import com.yuanyin.children.YuanyinApplication
import com.yuanyin.children.rehab.model.RehabVowel
import com.yuanyin.children.ui.theme.YuanyinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class InternalMediaVideoInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val mediaVideoPlayerFactory
        get() = (composeRule.activity.application as YuanyinApplication).appContainer.mediaVideoPlayerFactory

    @Test
    fun allPublicRehabReferenceVideosReachEndedWithAudio() {
        signInWithPrivateSyntheticAccount()
        RehabVowel.entries.forEach { vowel ->
            val endedCount = AtomicInteger()
            val playbackError = AtomicReference<PlaybackException?>()
            composeRule.activity.setContent {
                CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                    YuanyinTheme {
                        Box(Modifier.fillMaxSize().padding(64.dp)) {
                            InternalMediaVideo(
                                videoUrl = vowel.referenceVideoUrl,
                                mediaDescription = "${vowel.displayLabel}元音公网示范视频",
                                modifier = Modifier.fillMaxSize(),
                                muted = false,
                                repeat = false,
                                showControls = true,
                                autoPlay = true,
                            )
                        }
                    }
                }
            }

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view)?.player != null
            }
            composeRule.runOnIdle {
                val player =
                    requireNotNull(
                        composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view).player,
                    )
                player.addListener(
                    object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_ENDED) endedCount.incrementAndGet()
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            playbackError.set(error)
                        }
                    },
                )
            }

            composeRule.waitUntil(timeoutMillis = 20_000) {
                endedCount.get() >= 1 || playbackError.get() != null
            }
            assertNull("${vowel.displayLabel}元音播放失败", playbackError.get())
            composeRule.runOnIdle {
                val player =
                    requireNotNull(
                        composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view).player,
                    )
                assertEquals(Player.STATE_ENDED, player.playbackState)
                assertTrue(player.currentTracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.isSelected })
                assertTrue(player.volume > 0f)
            }
        }
    }

    @Test
    fun publicRehabReferenceVideoCompletesAfterSeekAndReplayWithAudio() {
        signInWithPrivateSyntheticAccount()
        val endedCount = AtomicInteger()
        val lastSeekPositionMillis = AtomicLong(-1L)
        val playbackError = AtomicReference<PlaybackException?>()
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    Box(Modifier.fillMaxSize().padding(64.dp)) {
                        InternalMediaVideo(
                            videoUrl =
                                "https://emotionannotation.siat.ac.cn/lansys/local-media/ai/" +
                                    "reference_video_by_vowel/current_reference/a/" +
                                    "speaker00012_M_s1_stn00004_profile_trajectory_with_audio.mp4",
                            mediaDescription = "a元音公网示范视频",
                            modifier = Modifier.fillMaxSize(),
                            muted = false,
                            repeat = false,
                            showControls = true,
                            autoPlay = true,
                        )
                    }
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view)?.player != null
        }
        lateinit var player: Player
        composeRule.runOnIdle {
            player =
                requireNotNull(
                    composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view).player,
                )
            player.addListener(
                object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) endedCount.incrementAndGet()
                    }

                    override fun onPositionDiscontinuity(
                        oldPosition: Player.PositionInfo,
                        newPosition: Player.PositionInfo,
                        reason: Int,
                    ) {
                        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                            lastSeekPositionMillis.set(newPosition.positionMs)
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        playbackError.set(error)
                    }
                },
            )
        }

        composeRule.waitUntil(timeoutMillis = 20_000) {
            endedCount.get() >= 1 || playbackError.get() != null
        }
        assertNull(playbackError.get())
        composeRule.runOnIdle {
            assertEquals(Player.STATE_ENDED, player.playbackState)
            assertTrue(player.currentTracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.isSelected })
            assertTrue(player.volume > 0f)
            player.seekTo(600L)
            player.play()
        }

        composeRule.waitUntil(timeoutMillis = 20_000) {
            endedCount.get() >= 2 || playbackError.get() != null
        }
        assertNull(playbackError.get())
        assertTrue(lastSeekPositionMillis.get() in 550L..650L)
        composeRule.runOnIdle {
            assertEquals(Player.STATE_ENDED, player.playbackState)
            player.seekToDefaultPosition()
            player.play()
        }

        composeRule.waitUntil(timeoutMillis = 20_000) {
            endedCount.get() >= 3 || playbackError.get() != null
        }
        assertNull(playbackError.get())
        composeRule.runOnIdle {
            assertEquals(Player.STATE_ENDED, player.playbackState)
        }
    }

    @Test
    fun sharedVideoEntersAndExitsFullscreenWithoutLeavingTheScreen() {
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    Box(Modifier.fillMaxSize().padding(64.dp)) {
                        InternalMediaVideo(
                            videoUrl = "http://10.10.16.135:5000/lansys/local-media/fullscreen-test.mp4",
                            mediaDescription = "测试视频",
                            modifier = Modifier.fillMaxSize(),
                            autoPlay = false,
                            showControls = true,
                        )
                    }
                }
            }
        }

        val enterFullscreen = composeRule.onNodeWithContentDescription("全屏播放测试视频")
        enterFullscreen.assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("退出全屏播放测试视频").assertIsDisplayed()

        val fullscreenBounds = composeRule.onNodeWithTag("fullscreen-media-video").fetchSemanticsNode().boundsInRoot
        val displayMetrics = composeRule.activity.resources.displayMetrics
        assertTrue(
            "Fullscreen video must fill the window width",
            fullscreenBounds.width >= displayMetrics.widthPixels * 0.95f,
        )
        assertTrue(
            "Fullscreen video must fill the window height",
            fullscreenBounds.height >= displayMetrics.heightPixels * 0.95f,
        )

        composeRule.onNodeWithContentDescription("退出全屏播放测试视频").performClick()
        composeRule.onNodeWithTag("fullscreen-media-video").assertDoesNotExist()
        enterFullscreen.assertIsDisplayed().performClick()
        pressBack()
        composeRule.onNodeWithTag("fullscreen-media-video").assertDoesNotExist()
        enterFullscreen.assertIsDisplayed()
    }

    @Test
    fun singleVideoKeepsOnlyCenteredPlaybackAndSettingsInsideBottomControlBar() {
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    Box(Modifier.fillMaxSize().padding(64.dp)) {
                        InternalMediaVideo(
                            videoUrl = "http://10.10.16.135:5000/lansys/local-media/controller-test.mp4",
                            mediaDescription = "控制栏测试视频",
                            modifier = Modifier.fillMaxSize(),
                            autoPlay = false,
                            showControls = true,
                        )
                    }
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view) != null
        }
        composeRule.runOnIdle {
            composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view).showController()
        }

        val playerView = composeRule.activity.findViewById<PlayerView>(R.id.internal_media_player_view)
        val bottomBar = composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_bottom_bar)
        val playPause = composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_play_pause)
        val settings = composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_settings)

        val playerLocation = IntArray(2).also(playerView::getLocationOnScreen)
        val barLocation = IntArray(2).also(bottomBar::getLocationOnScreen)
        val barTop = barLocation[1]
        val barBottom = barTop + bottomBar.height
        assertTrue(
            "The control bar must stay in the lower half of the video",
            barTop > playerLocation[1] + playerView.height / 2,
        )
        listOf(playPause, settings).forEach { action ->
            val actionLocation = IntArray(2).also(action::getLocationOnScreen)
            val actionCenterY = actionLocation[1] + action.height / 2
            assertTrue("Playback action must be displayed", action.visibility == View.VISIBLE)
            assertTrue("Playback action must be inside the bottom bar", actionCenterY in barTop..barBottom)
        }
        val playLocation = IntArray(2).also(playPause::getLocationOnScreen)
        assertEquals(
            "Play/pause must stay at the horizontal center of the control bar",
            barLocation[0] + bottomBar.width / 2,
            playLocation[0] + playPause.width / 2,
        )
        assertNull(
            composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_rew_with_amount),
        )
        assertNull(
            composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_ffwd_with_amount),
        )
        assertNull(
            "The shared controller must not recreate center playback controls",
            composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_center_controls),
        )
        assertNull(
            "Single-video playback must not show a previous-item action",
            composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_prev),
        )
        assertNull(
            "Single-video playback must not show a next-item action",
            composeRule.activity.findViewById<View>(androidx.media3.ui.R.id.exo_next),
        )
    }

    private fun signInWithPrivateSyntheticAccount() {
        val arguments = InstrumentationRegistry.getArguments()
        val phone = arguments.getString("privatePhone").orEmpty()
        val password = arguments.getString("privatePassword").orEmpty()
        assumeTrue("Private synthetic credentials were not supplied", phone.isNotBlank() && password.isNotBlank())

        composeRule.waitUntil(timeoutMillis = 10_000) {
            !composeRule.activity.loginViewModel.uiState.value.isRestoringSession
        }
        if (composeRule.activity.loginViewModel.uiState.value.isAuthenticated) return
        composeRule.runOnUiThread {
            composeRule.activity.loginViewModel.updatePhoneNumber(phone)
            composeRule.activity.loginViewModel.updatePassword(password)
            composeRule.activity.loginViewModel.signIn()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.activity.loginViewModel.uiState.value.let {
                it.isAuthenticated || (!it.isSubmitting && it.message != null)
            }
        }
        val state = composeRule.activity.loginViewModel.uiState.value
        assertTrue("Synthetic sign-in failed: ${state.message}", state.isAuthenticated)
    }
}
