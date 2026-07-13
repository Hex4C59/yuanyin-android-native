package com.yuanyin.children.training.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
class RealTrainingFlowInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturesRealExpandedTrainingCatalogAndCourseContent() {
        signInWithPrivateSyntheticAccount()
        composeRule.waitForIdle()
        Thread.sleep(2_500)
        captureEvidence("p3.9-training-courses-tablet.png")
        openFirstCourseStages("听觉分辨")
        composeRule.waitForIdle()
        Thread.sleep(1_000)
        captureEvidence("p3.10-training-content-tablet.png")
    }

    @Test
    fun completesARealAuditoryDiscriminationStage() {
        signInWithPrivateSyntheticAccount()
        openFirstCourseStages("听觉分辨")
        composeRule.onNodeWithText("听觉分辨").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("播放全部示范音").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("停止示范音").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("下一题").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("2/2").fetchSemanticsNodes().isNotEmpty()
        }

        captureEvidence("p7.3a-real-auditory-tablet.png")

        composeRule.onNodeWithContentDescription("完成听觉分辨训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成听觉分辨训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithText("可学习").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun completesARealAuditoryIdentificationStage() {
        signInWithPrivateSyntheticAccount()
        openFirstCourseStages("听觉辨识")
        composeRule.onNodeWithText("听觉辨识").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/4").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }

        val correctAnswers = listOf("爬(pá)", "爸(bà)", "ɑ", "妈(mā)")
        correctAnswers.forEachIndexed { index, answer ->
            val page = index + 1
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("$page/4").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("播放题干音").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithContentDescription("停止题干音").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithContentDescription("播放题干音").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(answer).performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithContentDescription("正确反馈动画").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule
                    .onAllNodes(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.StateDescription,
                            "视频已开始播放",
                        ),
                    ).fetchSemanticsNodes()
                    .isNotEmpty()
            }

            if (page == 1) captureEvidence("p7.3b-real-identification-tablet.png")
            if (page < correctAnswers.size) {
                composeRule.onNodeWithContentDescription("下一题").performClick()
            }
        }

        composeRule.onNodeWithContentDescription("完成听觉辨识训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成听觉辨识训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithText("可学习").fetchSemanticsNodes().isNotEmpty()
        }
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

    private fun openFirstCourseStages(stageTitle: String) {
        if (composeRule.onAllNodesWithText(stageTitle).fetchSemanticsNodes().isEmpty()) {
            composeRule.onAllNodesWithText("1.【ɑ】基础训练")[0].performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(stageTitle).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun captureEvidence(fileName: String) {
        val output =
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                fileName,
            )
        FileOutputStream(output).use { stream ->
            composeRule
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
