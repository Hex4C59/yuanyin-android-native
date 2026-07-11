package com.yuanyin.children

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.ui.YuanyinMainShell
import com.yuanyin.children.ui.theme.YuanyinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class YuanyinAppTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun switchesAcrossAllFiveTopLevelDestinations() {
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell()
            }
        }
        listOf("训练", "康复", "课程", "资讯", "我的").forEach { label ->
            composeRule.onAllNodes(hasText(label) and hasClickAction())[0].performClick()
            composeRule.onAllNodesWithText(label).assertCountEquals(2)
        }
    }

    @Test
    fun showsOnlyTheApprovedPasswordLoginScope() {
        composeRule.onNodeWithText("言语康复专家").assertIsDisplayed()
        composeRule.onNodeWithText("账号密码登录").assertIsDisplayed()
        composeRule.onNodeWithText("请输入手机号码").assertIsDisplayed()
        composeRule.onNodeWithText("请输入密码").assertIsDisplayed()
        composeRule.onNodeWithText("手机号码快速登录").assertDoesNotExist()
        composeRule.onNodeWithText("用户注册").assertDoesNotExist()
    }
}
