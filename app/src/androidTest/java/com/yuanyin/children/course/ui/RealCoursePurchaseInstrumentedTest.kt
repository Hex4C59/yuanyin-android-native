package com.yuanyin.children.course.ui

import android.graphics.Bitmap
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class RealCoursePurchaseInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun purchasesARealFreeCourseAndShowsItInTraining() {
        val arguments = InstrumentationRegistry.getArguments()
        val courseTitle = arguments.getString("purchaseCourseTitle").orEmpty()
        assumeTrue("A course selected from the pre-purchase baseline was not supplied", courseTitle.isNotBlank())

        signInWithPrivateSyntheticAccount()
        composeRule.onNodeWithContentDescription("课程").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(courseTitle).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(courseTitle).performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("直接购买").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("直接购买").performClick()
        composeRule.onNodeWithText("当前为免费领取，不会产生扣款。").assertExists()
        composeRule.onNodeWithText("确认领取").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("购买成功").fetchSemanticsNodes().isNotEmpty()
        }
        arguments.getString("evidenceName")?.let(::captureEvidence)
        composeRule.onNodeWithText("知道了").performClick()

        composeRule.onNodeWithContentDescription("训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(courseTitle).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "Purchased course was not visible in training",
            composeRule.onAllNodesWithText(courseTitle).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    private fun signInWithPrivateSyntheticAccount() {
        val arguments = InstrumentationRegistry.getArguments()
        val phone = arguments.getString("privatePhone").orEmpty()
        val password = arguments.getString("privatePassword").orEmpty()
        assumeTrue("Private synthetic credentials were not supplied", phone.isNotBlank() && password.isNotBlank())

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("训练").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        if (composeRule.onAllNodesWithContentDescription("训练").fetchSemanticsNodes().isNotEmpty()) return

        composeRule.onAllNodes(hasSetTextAction())[0].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(phone)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(password)
        composeRule.onNodeWithText("登录").performClick()
        val signInErrors =
            listOf(
                "请输入正确的手机号码。",
                "请输入正确的密码。密码应为6-16位数字和字母的组合。",
                "用户未注册或提供的登录信息不正确。",
                "网络不可用，请确认设备已连接缘音内网。",
                "服务器连接超时，请稍后重试。",
                "服务器返回了无法识别的数据。",
                "登录失败，请稍后重试。",
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("训练").fetchSemanticsNodes().isNotEmpty() ||
                signInErrors.any { message ->
                    composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
                }
        }
        val visibleError =
            signInErrors.firstOrNull { message ->
                composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
            }
        assertTrue("Synthetic sign-in failed: $visibleError", visibleError == null)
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
