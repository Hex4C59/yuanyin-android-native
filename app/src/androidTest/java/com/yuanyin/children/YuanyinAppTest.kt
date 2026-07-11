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
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.auth.ui.LoginMessage
import com.yuanyin.children.auth.ui.LoginScreen
import com.yuanyin.children.auth.ui.LoginUiState
import com.yuanyin.children.ui.YuanyinMainShell
import com.yuanyin.children.ui.theme.YuanyinTheme
import org.junit.Assert.assertEquals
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

    @Test
    fun validatesLegacyPhoneAndPasswordRulesBeforeSubmitting() {
        composeRule.onNodeWithText("请输入手机号码").performTextInput("123")
        composeRule.onNodeWithText("请输入密码").performTextInput("abc123")
        composeRule.onNodeWithText("登录").performClick()
        composeRule.onNodeWithText("请输入正确的手机号码。").assertIsDisplayed()

        composeRule.onNodeWithText("请输入手机号码").performTextReplacement("13800138000")
        composeRule.onNodeWithText("请输入密码").performTextReplacement("password")
        composeRule.onNodeWithText("登录").performClick()
        composeRule
            .onNodeWithText("请输入正确的密码。密码应为6-16位数字和字母的组合。")
            .assertIsDisplayed()
    }

    @Test
    fun exposesExplicitLogoutFromProfileDestination() {
        var logoutClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(onLogout = { logoutClicks += 1 })
            }
        }

        composeRule.onAllNodes(hasText("我的") and hasClickAction())[0].performClick()
        composeRule.onNodeWithText("账户已登录").assertIsDisplayed()
        composeRule.onNodeWithText("退出登录").assertIsDisplayed().performClick()

        assertEquals(1, logoutClicks)
    }

    @Test
    fun displaysDistinctAuthenticationFailureStates() {
        val cases =
            listOf(
                LoginMessage.InvalidCredentials to "用户未注册或提供的登录信息不正确。",
                LoginMessage.Offline to "网络不可用，请确认设备已连接缘音内网。",
                LoginMessage.Timeout to "服务器连接超时，请稍后重试。",
                LoginMessage.InvalidResponse to "服务器返回了无法识别的数据。",
            )

        cases.forEach { (message, expectedText) ->
            composeRule.activity.setContent {
                YuanyinTheme {
                    LoginScreen(
                        uiState = LoginUiState(isRestoringSession = false, message = message),
                        onPhoneNumberChange = {},
                        onPasswordChange = {},
                        onTogglePasswordVisibility = {},
                        onSignIn = {},
                    )
                }
            }
            composeRule.onNodeWithText(expectedText).assertIsDisplayed()
        }
    }
}
