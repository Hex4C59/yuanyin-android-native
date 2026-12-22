package com.yuanyin.children.rehab.ui

import android.Manifest
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
import com.yuanyin.children.YuanyinApplication
import com.yuanyin.children.ui.TopLevelDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class RealRehabFlowInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun recordsAndRendersARealVowelTrajectory() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.onAllNodes(hasText("康复") and hasClickAction())[0].performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("元音康复").fetchSemanticsNodes().isNotEmpty()
        }
        playReferenceDemo()
        waitForDemoCompletion()

        clearNetworkLog()
        composeRule.onNodeWithText("开始录音").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("录音中，3秒后自动停止").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 190_000) {
            runCatching {
                composeRule.onNodeWithText("回看本次录音").assertIsEnabled()
                true
            }.getOrDefault(false)
        }
        assertEquals(1, loggedPostCount())
        assertTrue(audioDirectory().listFiles().orEmpty().any { it.extension == "wav" })
        composeRule.onNodeWithText("回看本次录音").performClick()
        composeRule.onNode(hasContentDescription("正常参考与本次录音的完整舌体动画")).assertExists()

        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "p7.5c-real-a-trajectory.png",
        )
    }

    @Test
    fun loggingOutDuringRealRecordingCancelsWithoutUploadAndClearsSessionFiles() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.onAllNodes(hasText("康复") and hasClickAction())[0].performClick()
        playReferenceDemo()
        waitForDemoCompletion()

        val audioDirectory = audioDirectory()
        audioDirectory.listFiles().orEmpty().forEach(File::delete)
        createSessionCleanupSentinels()
        clearNetworkLog()
        composeRule.onNodeWithText("开始录音").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("录音中，3秒后自动停止").fetchSemanticsNodes().isNotEmpty()
        }
        SystemClock.sleep(1_000)
        composeRule.runOnUiThread { composeRule.activity.requestLogout() }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            sessionTemporaryDirectoriesAreEmpty() && isSignedOutAndNetworkIdle()
        }

        assertTrue(sessionTemporaryDirectoriesAreEmpty())
        assertEquals(1, loggedPostCount())
    }

    @Test
    fun loggingOutDuringRealUploadCancelsAndCleansLocalAudio() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.onAllNodes(hasText("康复") and hasClickAction())[0].performClick()
        playReferenceDemo()
        waitForDemoCompletion()

        val audioDirectory = audioDirectory()
        audioDirectory.listFiles().orEmpty().forEach(File::delete)
        clearNetworkLog()
        composeRule.onNodeWithText("开始录音").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("录音中，3秒后自动停止").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("正在生成本次舌运动").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.runOnUiThread { composeRule.activity.requestLogout() }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            audioDirectory.listFiles().orEmpty().isEmpty() &&
                isSignedOutAndNetworkIdle() &&
                loggedPostCount() == 2
        }

        assertTrue(audioDirectory.listFiles().orEmpty().isEmpty())
        assertEquals(2, loggedPostCount())
    }

    private fun signInWithPrivateSyntheticAccount() {
        assumeTrue(
            "Rehabilitation is temporarily hidden in the client",
            TopLevelDestination.Rehabilitation in TopLevelDestination.visible,
        )
        val arguments = InstrumentationRegistry.getArguments()
        val phone = arguments.getString("privatePhone").orEmpty()
        val password = arguments.getString("privatePassword").orEmpty()
        assumeTrue("Private synthetic credentials were not supplied", phone.isNotBlank() && password.isNotBlank())

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("我的课程").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        if (composeRule.onAllNodesWithText("我的课程").fetchSemanticsNodes().isNotEmpty()) return
        composeRule.onAllNodes(hasSetTextAction())[0].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(phone)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(password)
        composeRule.onNodeWithText("登录").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("我的课程").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun captureEvidence(fileName: String) {
        val output =
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                fileName,
            )
        FileOutputStream(output).use { stream ->
            InstrumentationRegistry
                .getInstrumentation()
                .uiAutomation
                .takeScreenshot()
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    private fun playReferenceDemo() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("播放标准示范").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("播放标准示范").performClick()
    }

    private fun waitForDemoCompletion() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            runCatching {
                composeRule.onNodeWithText("开始录音").assertIsEnabled()
                true
            }.getOrDefault(false)
        }
    }

    private fun clearNetworkLog() {
        readShellOutput("logcat -c")
    }

    private fun loggedPostCount(): Int =
        readShellOutput("logcat -d -s YuanyinNetwork:D *:S")
            .lineSequence()
            .count { it.contains("POST ->") }

    private fun audioDirectory(): File =
        File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "audio")

    private fun createSessionCleanupSentinels() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        File(cache, "plp-features").apply { mkdirs() }.resolve("r023-sentinel.plp").writeBytes(byteArrayOf(1))
        File(cache, "avatar-draft").apply { mkdirs() }.resolve("r023-sentinel.jpg").writeBytes(byteArrayOf(1))
    }

    private fun sessionTemporaryDirectoriesAreEmpty(): Boolean {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        return audioDirectory().listFiles().orEmpty().isEmpty() &&
            File(cache, "plp-features").listFiles().orEmpty().isEmpty() &&
            File(cache, "avatar-draft").listFiles().orEmpty().isEmpty()
    }

    private fun isSignedOutAndNetworkIdle(): Boolean {
        val dispatcher =
            (composeRule.activity.application as YuanyinApplication)
                .appContainer
                .authenticatedHttpClient
                .dispatcher
        return !composeRule.activity.loginViewModel.uiState.value.isAuthenticated &&
            dispatcher.runningCallsCount() == 0 &&
            dispatcher.queuedCallsCount() == 0
    }

    private fun readShellOutput(command: String): String =
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
            .use { descriptor ->
                ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
            }
}
