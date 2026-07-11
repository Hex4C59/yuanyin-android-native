package com.yuanyin.children

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.auth.ui.LoginMessage
import com.yuanyin.children.auth.ui.LoginScreen
import com.yuanyin.children.auth.ui.LoginUiState
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import com.yuanyin.children.course.ui.CourseDetailScreen
import com.yuanyin.children.course.ui.CourseDetailUiState
import com.yuanyin.children.course.ui.CourseListScreen
import com.yuanyin.children.course.ui.CourseListUiState
import com.yuanyin.children.course.ui.CourseMessage
import com.yuanyin.children.news.model.NewsDetail
import com.yuanyin.children.news.model.NewsImage
import com.yuanyin.children.news.model.NewsSummary
import com.yuanyin.children.news.ui.NewsDetailScreen
import com.yuanyin.children.news.ui.NewsDetailUiState
import com.yuanyin.children.news.ui.NewsListScreen
import com.yuanyin.children.news.ui.NewsListUiState
import com.yuanyin.children.news.ui.NewsMessage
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
        mapOf(
            "训练" to "暂无训练计划",
            "康复" to "暂无康复项目",
            "课程" to "暂无课程",
            "资讯" to "暂无资讯",
            "我的" to "账户已登录",
        ).forEach { (label, emptyLabel) ->
            composeRule.onAllNodes(hasText(label) and hasClickAction())[0].performClick()
            composeRule.onAllNodesWithText(label).assertCountEquals(1)
            composeRule.onNodeWithText(emptyLabel).assertIsDisplayed()
        }
    }

    @Test
    fun showsBackendAccountModeAsNonInteractiveWidgetHeader() {
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(userMode = UserMode.Child)
            }
        }
        composeRule.onNodeWithText("儿童版").assertIsDisplayed()
        composeRule.onAllNodes(hasText("儿童版") and hasClickAction()).assertCountEquals(0)

        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(userMode = UserMode.Elder)
            }
        }
        composeRule.onNodeWithText("老人版").assertIsDisplayed()
        composeRule.onAllNodes(hasText("老人版") and hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun showsOnlyTheApprovedPasswordLoginScope() {
        showLoginScreen()

        composeRule.onNodeWithText("言语康复专家").assertIsDisplayed()
        composeRule.onNodeWithText("账号密码登录").assertIsDisplayed()
        composeRule.onNodeWithText("请输入手机号码").assertIsDisplayed()
        composeRule.onNodeWithText("请输入密码").assertIsDisplayed()
        composeRule.onNodeWithText("手机号码快速登录").assertDoesNotExist()
        composeRule.onNodeWithText("用户注册").assertDoesNotExist()
    }

    @Test
    fun displaysLegacyPhoneAndPasswordValidationMessages() {
        showLoginScreen(LoginUiState(isRestoringSession = false, message = LoginMessage.InvalidPhoneNumber))
        composeRule.onNodeWithText("请输入正确的手机号码。").assertIsDisplayed()

        showLoginScreen(LoginUiState(isRestoringSession = false, message = LoginMessage.InvalidPassword))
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

    @Test
    fun showsReadOnlyCourseCardsWithoutPurchaseControls() {
        var selectedCourseId: Int? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                CourseListScreen(
                    uiState =
                        CourseListUiState(
                            hasLoaded = true,
                            courses = listOf(CourseSummary(2001, "测试课程", "", 0.0, 3)),
                        ),
                    onRetry = {},
                    onCourseClick = { selectedCourseId = it },
                )
            }
        }

        composeRule.onNodeWithText("敬请期待").assertIsDisplayed()
        composeRule.onNodeWithText("找课程").assertIsDisplayed()
        composeRule.onNodeWithText("测试课程").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("￥0").assertIsDisplayed()
        composeRule.onNodeWithText("专题数：3").assertIsDisplayed()
        composeRule.onNodeWithText("直接购买").assertDoesNotExist()
        composeRule.onNodeWithText("全选").assertDoesNotExist()
        assertEquals(2001, selectedCourseId)
    }

    @Test
    fun showsCourseDetailAndBackWithoutPaymentEntry() {
        var backClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                CourseDetailScreen(
                    uiState =
                        CourseDetailUiState(
                            courseId = 2001,
                            course =
                                CourseDetail(
                                    id = 2001,
                                    title = "测试课程",
                                    imageUrl = "",
                                    description = "课程介绍内容",
                                    content = "课程训练内容",
                                    price = 12.0,
                                    createdAt = "2024-01-01",
                                ),
                        ),
                    onBack = { backClicks += 1 },
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("课程详情").assertIsDisplayed()
        composeRule.onNodeWithText("测试课程").assertIsDisplayed()
        composeRule.onNodeWithText("课程介绍内容").assertIsDisplayed()
        composeRule.onNodeWithText("课程训练内容").assertIsDisplayed()
        composeRule.onNodeWithText("￥12").assertIsDisplayed()
        composeRule.onNodeWithText("购买").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("返回").performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun showsCourseFailureWithExplicitRetry() {
        var retryClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                CourseListScreen(
                    uiState =
                        CourseListUiState(
                            hasLoaded = true,
                            message = CourseMessage.Offline,
                        ),
                    onRetry = { retryClicks += 1 },
                    onCourseClick = {},
                )
            }
        }

        composeRule.onNodeWithText("网络不可用，请确认设备已连接缘音内网。").assertIsDisplayed()
        composeRule.onNodeWithText("重试").performClick()
        assertEquals(1, retryClicks)
    }

    @Test
    fun showsWidgetStyleNewsCardAndOpensIt() {
        var selectedNewsId: Int? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                NewsListScreen(
                    uiState =
                        NewsListUiState(
                            hasLoaded = true,
                            news = listOf(NewsSummary(7, "测试资讯", "资讯摘要", "2024-01-01", "")),
                        ),
                    onRetry = {},
                    onNewsClick = { selectedNewsId = it },
                )
            }
        }

        composeRule.onNodeWithText("测试资讯", substring = true).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("资讯摘要").assertIsDisplayed()
        assertEquals(7, selectedNewsId)
    }

    @Test
    fun showsNewsDetailImagesQrCodeAndHelp() {
        composeRule.activity.setContent {
            YuanyinTheme {
                NewsDetailScreen(
                    uiState =
                        NewsDetailUiState(
                            newsId = 7,
                            news =
                                NewsDetail(
                                    id = 7,
                                    title = "测试资讯",
                                    content = "资讯正文",
                                    time = "2024-01-01",
                                    images = listOf(NewsImage("", "图片说明")),
                                ),
                        ),
                    onBack = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("资讯详情").assertIsDisplayed()
        composeRule.onNodeWithText("测试资讯").assertIsDisplayed()
        composeRule.onNodeWithText("资讯正文").assertIsDisplayed()
        composeRule.onNodeWithText("图片说明").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("缘音种声二维码").assertExists()
        composeRule.onNodeWithContentDescription("帮助").performClick()
        composeRule.onNodeWithText("联系人：张嘉玲").assertIsDisplayed()
        composeRule.onNodeWithText("联系电话：0755-86392177").assertIsDisplayed()
        composeRule.onNodeWithText("关闭").performClick()
        composeRule.onNodeWithText("联系人：张嘉玲").assertDoesNotExist()
    }

    @Test
    fun showsNewsFailureWithExplicitRetry() {
        var retryClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                NewsListScreen(
                    uiState = NewsListUiState(hasLoaded = true, message = NewsMessage.InvalidResponse),
                    onRetry = { retryClicks += 1 },
                    onNewsClick = {},
                )
            }
        }

        composeRule.onNodeWithText("服务器返回了无法识别的资讯数据。").assertIsDisplayed()
        composeRule.onNodeWithText("重试").performClick()
        assertEquals(1, retryClicks)
    }

    private fun showLoginScreen(uiState: LoginUiState = LoginUiState(isRestoringSession = false)) {
        composeRule.activity.setContent {
            YuanyinTheme {
                LoginScreen(
                    uiState = uiState,
                    onPhoneNumberChange = {},
                    onPasswordChange = {},
                    onTogglePasswordVisibility = {},
                    onSignIn = {},
                )
            }
        }
    }
}
