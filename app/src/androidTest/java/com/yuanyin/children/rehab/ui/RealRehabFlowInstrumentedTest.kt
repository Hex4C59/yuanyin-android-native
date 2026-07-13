package com.yuanyin.children.rehab.ui

import android.Manifest
import android.graphics.Bitmap
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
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
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("示范已完成").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("开始录音").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("录音中，5秒后自动停止").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 190_000) {
            composeRule
                .onAllNodes(hasContentDescription("a元音发音轨迹"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        captureEvidence("p7.5b-real-a-trajectory-tablet.png")
    }

    private fun signInWithPrivateSyntheticAccount() {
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
}
