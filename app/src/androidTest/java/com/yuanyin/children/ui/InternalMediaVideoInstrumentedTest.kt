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
import androidx.media3.ui.PlayerView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.MainActivity
import com.yuanyin.children.R
import com.yuanyin.children.ui.theme.YuanyinTheme
import okhttp3.OkHttpClient
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InternalMediaVideoInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun sharedVideoEntersAndExitsFullscreenWithoutLeavingTheScreen() {
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalAuthenticatedMediaHttpClient provides OkHttpClient()) {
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
    fun singleVideoPlaybackActionsStayInsideTheBottomControlBar() {
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalAuthenticatedMediaHttpClient provides OkHttpClient()) {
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
        val playbackActions =
            listOf(
                androidx.media3.ui.R.id.exo_rew_with_amount,
                androidx.media3.ui.R.id.exo_play_pause,
                androidx.media3.ui.R.id.exo_ffwd_with_amount,
                androidx.media3.ui.R.id.exo_settings,
            ).map { viewId -> composeRule.activity.findViewById<View>(viewId) }

        val playerLocation = IntArray(2).also(playerView::getLocationOnScreen)
        val barLocation = IntArray(2).also(bottomBar::getLocationOnScreen)
        val barTop = barLocation[1]
        val barBottom = barTop + bottomBar.height
        assertTrue(
            "The control bar must stay in the lower half of the video",
            barTop > playerLocation[1] + playerView.height / 2,
        )
        playbackActions.forEach { action ->
            val actionLocation = IntArray(2).also(action::getLocationOnScreen)
            val actionCenterY = actionLocation[1] + action.height / 2
            assertTrue("Playback action must be displayed", action.visibility == View.VISIBLE)
            assertTrue("Playback action must be inside the bottom bar", actionCenterY in barTop..barBottom)
        }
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
}
