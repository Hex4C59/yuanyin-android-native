package com.yuanyin.children.training.ui

import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.MainActivity
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import com.yuanyin.children.ui.theme.YuanyinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrainingScreensInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensStagesAndReturnsToOwnedCoursesOnCompactLayout() {
        val course = trainingCourse()
        var courseClicks = 0
        composeRule.activity.setContent {
            var stageState by remember { mutableStateOf(TrainingStageUiState()) }
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState = stageState,
                    expanded = false,
                    onCoursesVisible = {},
                    onCourseClick = {
                        courseClicks += 1
                        stageState =
                            TrainingStageUiState(
                                course = it,
                                catalog =
                                    TrainingStageCatalog(
                                        turn = "f9499c90-038f-4ee3-8567-407393234006",
                                        stages =
                                            listOf(
                                                TrainingStage(
                                                    id = 7,
                                                    title = "呼吸训练",
                                                    learnedTimes = 2,
                                                    isUnlocked = true,
                                                    totalParts = 4,
                                                    template = StageTemplate.BreathTraining,
                                                    lastCompletedAt = "2026-07-12",
                                                ),
                                            ),
                                    ),
                            )
                    },
                    onCourseBack = { stageState = TrainingStageUiState() },
                    onCourseRetry = {},
                    onStageRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("我的课程").assertIsDisplayed()
        composeRule.onNodeWithText("训练课程").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("呼吸训练").assertIsDisplayed()
        composeRule.onNodeWithText("可学习").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("已解锁").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回训练课程").performClick()
        composeRule.onNodeWithText("我的课程").assertIsDisplayed()
        assertEquals(1, courseClicks)
    }

    @Test
    fun displaysUnsupportedTemplateAsRetryableError() {
        val course = trainingCourse()
        var retries = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState =
                        TrainingStageUiState(
                            course = course,
                            message = TrainingMessage.UnsupportedTemplate,
                        ),
                    expanded = false,
                    onCoursesVisible = {},
                    onCourseClick = {},
                    onCourseBack = {},
                    onCourseRetry = {},
                    onStageRetry = { retries += 1 },
                )
            }
        }

        composeRule.onNodeWithText("课程包含当前版本不支持的训练类型。").assertIsDisplayed()
        composeRule.onNodeWithText("重试").performClick()
        assertEquals(1, retries)
    }

    private fun trainingCourse() =
        TrainingCourse(
            id = 2001,
            templateId = 31,
            title = "训练课程",
            imageUrl = "http://10.10.16.135/course.png",
            learnedStageCount = 1,
            totalStageCount = 3,
        )
}
