package com.yuanyin.children.ui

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
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.MainActivity
import com.yuanyin.children.ui.theme.YuanyinTheme
import okhttp3.OkHttpClient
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
}
