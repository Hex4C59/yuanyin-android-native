package com.yuanyin.children.profile.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.closeSoftKeyboard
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
class RealLegacyProfileInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun loadsHistoricalProfileAndCompletesNickname() {
        val expectedNickname = privateArguments().third
        signInWithPrivateSyntheticAccount()
        openProfileDetail()

        composeRule.onAllNodesWithText("未设置").assertCountEquals(5)
        captureEvidence("p3.7-real-empty-profile-tablet.png")

        composeRule.onNodeWithText("昵称").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasSetTextAction())[0].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(expectedNickname)
        closeSoftKeyboard()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("确认").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("确认").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(expectedNickname).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(expectedNickname).assertIsDisplayed()
    }

    @Test
    fun readsBackCompletedNicknameFromBackend() {
        val expectedNickname = privateArguments().third
        signInWithPrivateSyntheticAccount()
        openProfileDetail()

        composeRule.onNodeWithText(expectedNickname).assertIsDisplayed()
        composeRule.onAllNodesWithText("未设置").assertCountEquals(4)
        captureEvidence("p3.7-real-completed-profile-tablet.png")
    }

    private fun signInWithPrivateSyntheticAccount() {
        val (phone, password) = privateArguments()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        composeRule.onAllNodes(hasSetTextAction())[0].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(phone)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(password)
        composeRule.onNodeWithText("登录").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("我的课程").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openProfileDetail() {
        composeRule.onAllNodesWithText("我的")[0].performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("个人资料").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("个人资料").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("昵称").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun privateArguments(): Triple<String, String, String> {
        val arguments = InstrumentationRegistry.getArguments()
        val phone = arguments.getString("privatePhone").orEmpty()
        val password = arguments.getString("privatePassword").orEmpty()
        val nickname = arguments.getString("privateExpectedNickname").orEmpty()
        assumeTrue(
            "Private synthetic profile fixture arguments were not supplied",
            phone.isNotBlank() && password.isNotBlank() && nickname.isNotBlank(),
        )
        return Triple(phone, password, nickname)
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
