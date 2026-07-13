package com.yuanyin.children.profile.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
class RealProfileDashboardInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturesRealProfileDashboard() {
        signInWithPrivateSyntheticAccount()
        composeRule.onAllNodesWithText("我的")[0].performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("个人资料").fetchSemanticsNodes().isNotEmpty()
        }

        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val summary = composeRule.onNodeWithTag("profile-summary").fetchSemanticsNode().boundsInRoot
        val actions = composeRule.onNodeWithTag("profile-actions").fetchSemanticsNode().boundsInRoot
        val density = composeRule.activity.resources.displayMetrics.density

        if (root.width >= 840f * density) {
            assertTrue("Expanded profile summary must be left of its actions", summary.right <= actions.left)
        } else {
            assertTrue("Compact profile summary must be above its actions", summary.bottom <= actions.top)
        }
        listOf("个人资料", "学习记录", "评估记录", "设置").forEach { label ->
            composeRule.onNodeWithTag("profile-action-$label").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("profile-logout").assertIsDisplayed()
        captureEvidence(privateEvidenceName())
    }

    private fun signInWithPrivateSyntheticAccount() {
        val arguments = InstrumentationRegistry.getArguments()
        val phone = arguments.getString("privatePhone").orEmpty()
        val password = arguments.getString("privatePassword").orEmpty()
        assumeTrue("Private synthetic credentials were not supplied", phone.isNotBlank() && password.isNotBlank())

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("我的").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        if (composeRule.onAllNodesWithText("我的").fetchSemanticsNodes().isNotEmpty()) return

        composeRule.onAllNodes(hasSetTextAction())[0].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(phone)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(password)
        composeRule.waitForIdle()
        val fields = composeRule.onAllNodes(hasSetTextAction())
        val enteredPhone = fields[0].fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        val enteredPassword = fields[1].fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertTrue("Phone field did not receive the private synthetic value", enteredPhone == phone)
        assertTrue(
            "Password field did not receive the private synthetic value",
            enteredPassword.isNotEmpty() && enteredPassword.length == password.length,
        )
        composeRule.onAllNodesWithText("登录")[0].performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("我的").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun privateEvidenceName(): String {
        val name = InstrumentationRegistry.getArguments().getString("privateEvidenceName").orEmpty()
        assumeTrue(
            "A supported public evidence file name was not supplied",
            name in setOf("p3.11-profile-phone.png", "p3.11-profile-tablet.png"),
        )
        return name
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
