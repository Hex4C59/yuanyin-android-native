package com.yuanyin.children.training.ui

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
import com.yuanyin.children.core.media.Media3VideoPlayerFactory
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.SpokenExercise
import com.yuanyin.children.training.model.TrainingChoiceFeedback
import com.yuanyin.children.training.model.TrainingChoiceOption
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingFeedbackMedia
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import com.yuanyin.children.ui.LocalMediaVideoPlayerFactory
import com.yuanyin.children.ui.theme.YuanyinTheme
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class TrainingScreensInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val mediaVideoPlayerFactory by lazy {
        Media3VideoPlayerFactory(composeRule.activity, OkHttpClient())
    }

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
        composeRule.onNodeWithText("已练 2 次").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("已解锁").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("刷新训练阶段").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("返回训练课程").performClick()
        composeRule.onNodeWithText("我的课程").assertIsDisplayed()
        assertEquals(1, courseClicks)
    }

    @Test
    fun expandedCourseContentReplacesCatalogAndUsesFullWidth() {
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 7,
                title = "呼吸训练",
                learnedTimes = 2,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.BreathTraining,
                lastCompletedAt = "2026-07-12",
            )
        val unlearnedStage =
            TrainingStage(
                id = 8,
                title = "词语训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.WordLearning,
                lastCompletedAt = "",
            )
        val lockedStage =
            TrainingStage(
                id = 9,
                title = "音节发音",
                learnedTimes = 0,
                isUnlocked = false,
                totalParts = 4,
                template = StageTemplate.SyllablePronunciation,
                lastCompletedAt = "",
            )
        composeRule.activity.setContent {
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState =
                        TrainingStageUiState(
                            course = course,
                            catalog =
                                TrainingStageCatalog(
                                    "f9499c90-038f-4ee3-8567-407393234006",
                                    listOf(stage, unlearnedStage, lockedStage),
                                ),
                        ),
                    expanded = true,
                    onCoursesVisible = {},
                    onCourseClick = {},
                    onCourseBack = {},
                    onCourseRetry = {},
                    onStageRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("我的课程").assertDoesNotExist()
        composeRule.onNodeWithTag("training-course-card-${course.id}").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("刷新训练阶段").assertDoesNotExist()
        composeRule.onNodeWithTag("training-stage-row-${stage.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("training-stage-row-${unlearnedStage.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("training-stage-row-${lockedStage.id}").assertIsDisplayed()
        composeRule.onNodeWithText("已练 2 次").assertIsDisplayed()
        composeRule.onNodeWithText("建议学习").assertIsDisplayed()
        composeRule.onNodeWithText("未解锁").assertIsDisplayed()
        composeRule.onNodeWithTag("training-stage-continue").assertIsDisplayed()
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val stageRow = composeRule.onNodeWithTag("training-stage-row-${stage.id}").fetchSemanticsNode().boundsInRoot
        assertTrue("Stage card must fit inside root width", stageRow.width > 0f && stageRow.right <= root.right + 1f)
    }

    @Test
    fun expandedCatalogOpensStagesOnlyAfterCourseSelection() {
        val course = trainingCourse()
        val catalog =
            TrainingStageCatalog(
                "f9499c90-038f-4ee3-8567-407393234006",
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
            )
        var courseClicks = 0
        var courseBacks = 0
        composeRule.activity.setContent {
            var stageState by remember { mutableStateOf(TrainingStageUiState()) }
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState = stageState,
                    expanded = true,
                    onCoursesVisible = {},
                    onCourseClick = {
                        courseClicks += 1
                        stageState = TrainingStageUiState(course = it, catalog = catalog)
                    },
                    onCourseBack = {
                        courseBacks += 1
                        stageState = TrainingStageUiState()
                    },
                    onCourseRetry = {},
                    onStageRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("我的课程").assertIsDisplayed()
        composeRule.onNodeWithTag("training-course-card-${course.id}").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("我的课程").assertDoesNotExist()
        composeRule.onNodeWithTag("training-course-card-${course.id}").assertDoesNotExist()
        composeRule.onNodeWithText("呼吸训练").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回训练课程").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("我的课程").assertIsDisplayed()
        composeRule.onNodeWithTag("training-course-card-${course.id}").assertIsDisplayed()
        assertEquals(1, courseClicks)
        assertEquals(1, courseBacks)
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

    @Test
    fun browsesQuestionAndKeepsPagingControlsBounded() {
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 7,
                title = "呼吸训练",
                learnedTimes = 2,
                isUnlocked = true,
                totalParts = 2,
                template = StageTemplate.BreathTraining,
                lastCompletedAt = "",
            )
        var previous = 0
        var next = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState =
                        TrainingStageUiState(
                            course = course,
                            catalog = TrainingStageCatalog("f9499c90-038f-4ee3-8567-407393234006", listOf(stage)),
                        ),
                    questionState =
                        TrainingQuestionUiState(
                            course = course,
                            stage = stage,
                            requestedPage = 1,
                            question =
                                TrainingQuestion(
                                    91,
                                    1,
                                    2,
                                    StageTemplate.BreathTraining,
                                    TrainingQuestionContent.Guided(
                                        title = "点击录音按钮，吹灭蜡烛",
                                        instruction = "",
                                        imageUrl = "",
                                        posterUrl =
                                            "http://10.10.16.135:5000/lansys/local-media/assets/common/image/blow.png",
                                        animationUrl = "http://10.10.16.135/action.webm",
                                        exampleAudioUrl = "",
                                        successAudioUrl = "",
                                        failedAudioUrl = "",
                                    ),
                                ),
                        ),
                    expanded = true,
                    onCoursesVisible = {},
                    onCourseClick = {},
                    onCourseBack = {},
                    onCourseRetry = {},
                    onStageRetry = {},
                    onQuestionPrevious = { previous += 1 },
                    onQuestionNext = { next += 1 },
                )
            }
        }

        composeRule.onNodeWithText("点击录音按钮，吹灭蜡烛").assertIsDisplayed()
        composeRule.onNodeWithText("1/2").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("上一题").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("下一题").performClick()
        assertEquals(0, previous)
        assertEquals(1, next)

        Thread.sleep(1_500)
        val output =
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                "p7.2b-question-tablet.png",
            )
        FileOutputStream(output).use { stream ->
            composeRule
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    @Test
    fun breathTrainingGatesRecordingAndKeepsControlsBounded() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 19,
                title = "呼吸训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.BreathTraining,
                lastCompletedAt = "",
            )
        var promptClicks = 0
        var recordClicks = 0
        var stopClicks = 0
        var completionClicks = 0
        val practiceState = mutableStateOf(TrainingPracticeUiState())
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog = TrainingStageCatalog("f9499c90-038f-4ee3-8567-407393234006", listOf(stage)),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 391,
                                        page = 1,
                                        totalPages = 1,
                                        template = StageTemplate.BreathTraining,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "点击录音按钮，吹灭蜡烛",
                                                instruction = "",
                                                imageUrl = "",
                                                posterUrl =
                                                    "http://10.10.16.135:5000/lansys/local-media/assets/common/image/blow.png",
                                                animationUrl = "http://10.10.16.135/action.webm",
                                                exampleAudioUrl = "http://10.10.16.135/prompt.mp3",
                                                successAudioUrl = "http://10.10.16.135/success.mp3",
                                                failedAudioUrl = "",
                                            ),
                                    ),
                                practice = practiceState.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onTogglePracticePrompt = {
                            promptClicks += 1
                            practiceState.value = practiceState.value.copy(isPromptCompleted = true)
                        },
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practiceState.value =
                                practiceState.value.copy(isRecording = true, inputLevelPercent = 62)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practiceState.value =
                                practiceState.value.copy(isRecording = false, hasRecorded = true)
                        },
                        onCompletePracticeTraining = { completionClicks += 1 },
                    )
                }
            }
        }

        composeRule.onNodeWithText("帮助").assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        assertGuidedContentLayout(4f / 3f)
        composeRule.onNodeWithText("第 1 题").assertDoesNotExist()
        Thread.sleep(1_500)
        captureRoot("p7-training-guided-breath-tablet.png")
        composeRule.onNodeWithContentDescription("开始呼吸录音").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("播放呼吸提示音").performClick()
        assertEquals(1, promptClicks)
        composeRule.onNodeWithContentDescription("开始呼吸录音").assertIsEnabled().performClick()
        assertEquals(1, recordClicks)
        composeRule.onNodeWithText("录音中，最长10秒").assertIsDisplayed()
        composeRule.runOnIdle {
            practiceState.value = practiceState.value.copy(breathTriggered = true)
        }
        composeRule.onNodeWithContentDescription("呼吸训练达标动画").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("停止呼吸录音").assertIsDisplayed().performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithContentDescription("呼吸训练达标动画").assertIsDisplayed()
        composeRule.onNodeWithText("已达到训练标准").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("完成呼吸训练").performClick()
        assertEquals(1, completionClicks)
    }

    @Test
    fun durationTrainingShowsFiveSecondAnalysisFeedbackAndBoundedControls() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 21,
                title = "音长训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.DurationTraining,
                lastCompletedAt = "",
            )
        val practice = mutableStateOf(TrainingPracticeUiState())
        var promptClicks = 0
        var guideClicks = 0
        var recordClicks = 0
        var stopClicks = 0
        var completionClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog =
                                    TrainingStageCatalog(
                                        "f9499c90-038f-4ee3-8567-407393234006",
                                        listOf(stage),
                                    ),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 73,
                                        page = 1,
                                        totalPages = 1,
                                        template = StageTemplate.DurationTraining,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "请尽可能持续发音/a:/，点击图片播放标准音",
                                                instruction = "",
                                                imageUrl = "",
                                                posterUrl =
                                                    "http://10.10.16.135:5000/lansys/local-media/assets/common/image/tree.png",
                                                animationUrl =
                                                    "http://10.10.16.135:5000/lansys/local-media/assets/common/video/apptree.webm",
                                                exampleAudioUrl =
                                                    "http://10.10.16.135:5000/lansys/local-media/assets/common/audio/a.mp3",
                                                successAudioUrl = "",
                                                failedAudioUrl = "",
                                                guideAudioUrl =
                                                    "http://10.10.16.135:5000/lansys/local-media/assets/common/audio/child-course-yinchang-a_5.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onTogglePracticePrompt = {
                            promptClicks += 1
                            practice.value = practice.value.copy(isPromptCompleted = true)
                        },
                        onPlayPracticeGuide = { guideClicks += 1 },
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practice.value = practice.value.copy(isRecording = true, inputLevelPercent = 58)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                        onCompletePracticeTraining = { completionClicks += 1 },
                    )
                }
            }
        }

        composeRule
            .onNodeWithText("录音结束后，树的生长时间会反馈本次发音的音长。", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        composeRule.onNodeWithContentDescription("播放5秒音长示范").assertDoesNotExist()
        composeRule.onNodeWithText("第 1 题").assertDoesNotExist()
        composeRule.onNodeWithText("请尽可能持续发音 /a:/").assertIsDisplayed()
        composeRule.onNodeWithText("点击图片播放标准音").assertIsDisplayed()
        assertGuidedContentLayout(16f / 9f)
        composeRule.onNodeWithTag("guided-media").assertIsNotEnabled()
        Thread.sleep(1_500)
        val output =
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                "p7.3d-duration-layout-tablet.png",
            )
        FileOutputStream(output).use { stream ->
            composeRule
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        composeRule.onNodeWithContentDescription("开始音长录音").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("播放音长提示音").performClick()
        assertEquals(1, promptClicks)
        composeRule.onNodeWithTag("guided-media").assertIsEnabled().performClick()
        assertEquals(1, guideClicks)
        composeRule.onNodeWithContentDescription("开始音长录音").assertIsEnabled().performClick()
        assertEquals(1, recordClicks)
        composeRule.onNodeWithText("录音中，最长5秒").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("停止音长录音").performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithText("正在分析音长...").assertIsDisplayed()

        composeRule.runOnIdle {
            practice.value =
                practice.value.copy(
                    isAnalyzing = false,
                    hasRecorded = true,
                    durationSeconds = 1.8,
                    durationFeedbackSequence = 1,
                )
        }
        composeRule.onNodeWithText("检测音长 1.8 秒").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("音长训练反馈动画").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("完成音长训练").performClick()
        assertEquals(1, completionClicks)
    }

    @Test
    fun pitchControlShowsGuideAudioRecordingAndCompletionControls() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 9002,
                title = "音高控制训练",
                learnedTimes = 1,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.PitchControl,
                lastCompletedAt = "",
            )
        val practice = mutableStateOf(TrainingPracticeUiState(isPromptCompleted = true))
        var promptClicks = 0
        var guideClicks = 0
        var recordClicks = 0
        var stopClicks = 0
        var completionClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog =
                                    TrainingStageCatalog(
                                        "f9499c90-038f-4ee3-8567-407393234006",
                                        listOf(stage),
                                    ),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 9002,
                                        page = 1,
                                        totalPages = 1,
                                        template = StageTemplate.PitchControl,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "点击录音按钮并发音ɑ",
                                                instruction = "",
                                                imageUrl = "",
                                                posterUrl = "http://10.10.16.135/pitch.png",
                                                animationUrl = "http://10.10.16.135/pitch.webm",
                                                exampleAudioUrl = "http://10.10.16.135/prompt.mp3",
                                                successAudioUrl = "",
                                                failedAudioUrl = "",
                                                guideAudioUrl = "http://10.10.16.135/guide.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onTogglePracticePrompt = { promptClicks += 1 },
                        onPlayPracticeGuide = { guideClicks += 1 },
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practice.value = practice.value.copy(isRecording = true, inputLevelPercent = 62)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                        onCompletePracticeTraining = { completionClicks += 1 },
                    )
                }
            }
        }

        composeRule.onNodeWithText("点击录音按钮并发音 ɑ").assertIsDisplayed()
        composeRule.onNodeWithText("点击麦克风并发音 ba").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("音高控制训练帮助").performClick()
        composeRule.onNodeWithText("点击录音按钮并发音 ɑ。", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        composeRule.onNodeWithContentDescription("重播音高提示音").performClick()
        assertEquals(1, promptClicks)
        composeRule.onNodeWithTag("guided-media").assertIsEnabled().performClick()
        assertEquals(1, guideClicks)
        composeRule.onNodeWithContentDescription("开始音高录音").assertIsEnabled().performClick()
        assertEquals(1, recordClicks)
        composeRule.onNodeWithText("录音中，最长10秒").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("停止音高录音").performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithText("正在分析音高...").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("完成音高控制训练").assertIsNotEnabled()

        composeRule.runOnIdle {
            practice.value =
                practice.value.copy(
                    isAnalyzing = false,
                    hasRecorded = true,
                    pitchHz = 236.36,
                    pitchFeedbackSeconds = 2.0,
                    pitchFeedbackSequence = 1,
                )
        }
        composeRule.onNodeWithText("检测音高 236.4 Hz").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("音高控制反馈动画").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("完成音高控制训练").assertIsEnabled().performClick()
        assertEquals(1, completionClicks)
    }

    @Test
    fun toneTrainingShowsPromptGuideRecordingAndNativeFeedbackControls() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 5,
                title = "声调训练",
                learnedTimes = 1,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.ToneTraining,
                lastCompletedAt = "",
            )
        val practice = mutableStateOf(TrainingPracticeUiState(isPromptCompleted = true))
        var promptClicks = 0
        var guideClicks = 0
        var recordClicks = 0
        var stopClicks = 0
        var nextClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog =
                                    TrainingStageCatalog(
                                        "f9499c90-038f-4ee3-8567-407393234006",
                                        listOf(stage),
                                    ),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 8,
                                        page = 1,
                                        totalPages = 4,
                                        template = StageTemplate.ToneTraining,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "点击录音按钮，按照画面中的拼音提示发音",
                                                instruction = "",
                                                imageUrl = "",
                                                posterUrl = "http://10.10.16.135/tone.png",
                                                animationUrl = "http://10.10.16.135/tone.webm",
                                                exampleAudioUrl = "http://10.10.16.135/tone-prompt.mp3",
                                                successAudioUrl = "http://10.10.16.135/success.mp3",
                                                failedAudioUrl = "http://10.10.16.135/failed.mp3",
                                                guideAudioUrl = "http://10.10.16.135/tone-guide.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onQuestionNext = { nextClicks += 1 },
                        onTogglePracticePrompt = { promptClicks += 1 },
                        onPlayPracticeGuide = { guideClicks += 1 },
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practice.value = practice.value.copy(isRecording = true, inputLevelPercent = 64)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("重播声调提示音").performClick()
        assertEquals(1, promptClicks)
        composeRule.onNodeWithTag("guided-media").assertIsEnabled().performClick()
        assertEquals(1, guideClicks)
        composeRule.onNodeWithContentDescription("开始声调录音").assertIsEnabled().performClick()
        assertEquals(1, recordClicks)
        composeRule.onNodeWithContentDescription("停止声调录音").performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithText("正在分析声调...").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("下一题").assertIsNotEnabled()

        composeRule.runOnIdle {
            practice.value =
                practice.value.copy(
                    isAnalyzing = false,
                    hasRecorded = true,
                    detectedTone = 1,
                    isToneCorrect = true,
                    toneFeedbackSequence = 1,
                )
        }
        composeRule.onNodeWithText("检测为第一声，发音正确").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("声调训练正确反馈动画").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("下一题").assertIsEnabled().performClick()
        assertEquals(1, nextClicks)
    }

    @Test
    fun newBreathOneUsesManualGuideVideoSilenceGateAndLocalPlaybackControls() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 9001,
                title = "呼吸训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.NewBreathOneTraining,
                lastCompletedAt = "",
            )
        val practice = mutableStateOf(TrainingPracticeUiState(isPromptCompleted = true))
        var recordClicks = 0
        var stopClicks = 0
        var playbackClicks = 0
        var completionClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog = TrainingStageCatalog("f9499c90-038f-4ee3-8567-407393234006", listOf(stage)),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 9001,
                                        page = 1,
                                        totalPages = 1,
                                        template = StageTemplate.NewBreathOneTraining,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "点击图片，根据视频指导开始动作",
                                                instruction = "全身放松，一手放腹",
                                                imageUrl = "",
                                                posterUrl =
                                                    "http://10.10.16.135:5000/lansys/local-media/course/elder/breathing/smooth_breathing_one_hand.png",
                                                animationUrl = "http://10.10.16.135/guide.mp4",
                                                exampleAudioUrl = "",
                                                successAudioUrl = "http://10.10.16.135/success.mp3",
                                                failedAudioUrl = "http://10.10.16.135/failed.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practice.value = practice.value.copy(isRecording = true)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                        onTogglePracticeRecordingPlayback = {
                            playbackClicks += 1
                            practice.value =
                                practice.value.copy(
                                    isRecordingPlaybackPlaying =
                                        !practice.value.isRecordingPlaybackPlaying,
                                )
                        },
                        onCompletePracticeTraining = { completionClicks += 1 },
                    )
                }
            }
        }

        composeRule
            .onNodeWithText("录音结束后会先检测有效声音", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        assertGuidedContentLayout(16f / 9f)
        composeRule.onNodeWithText("第 1 题").assertDoesNotExist()
        Thread.sleep(1_500)
        captureRoot("p7-training-guided-new-breath-tablet.png")
        composeRule.onNodeWithContentDescription("播放呼吸提示音").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("播放动作指导视频").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("呼吸动作指导视频").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("完成呼吸动作训练").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("开始呼吸动作录音").assertIsEnabled().performClick()
        assertEquals(1, recordClicks)
        composeRule.onNodeWithText("录音中，最长10秒").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("停止呼吸动作录音").performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithText("正在检测有效声音...").assertIsDisplayed()

        composeRule.runOnIdle {
            practice.value =
                practice.value.copy(
                    isAnalyzing = false,
                    hasRecorded = true,
                )
        }
        composeRule.onNodeWithText("录音有效，可播放确认").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("播放本地录音").assertIsEnabled().performClick()
        assertEquals(1, playbackClicks)
        composeRule.onNodeWithContentDescription("停止本地录音").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("完成呼吸动作训练").assertIsEnabled().performClick()
        assertEquals(1, completionClicks)
    }

    @Test
    fun newBreathTwoRequiresValidRecordingOnEachPageBeforeNextOrCompletion() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 26,
                title = "深呼吸训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 2,
                template = StageTemplate.NewBreathTwoTraining,
                lastCompletedAt = "",
            )
        val page = mutableStateOf(1)
        val practice = mutableStateOf(TrainingPracticeUiState(isPromptCompleted = true))
        var nextClicks = 0
        var completionClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog =
                                    TrainingStageCatalog(
                                        "f9499c90-038f-4ee3-8567-407393234006",
                                        listOf(stage),
                                    ),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page.value,
                                question =
                                    TrainingQuestion(
                                        partId = 84 + page.value,
                                        page = page.value,
                                        totalPages = 2,
                                        template = StageTemplate.NewBreathTwoTraining,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "点击图片，根据视频指导开始动作",
                                                instruction =
                                                    if (page.value == 1) {
                                                        "全身放松，双手下垂"
                                                    } else {
                                                        "全身放松，一手按腹"
                                                    },
                                                imageUrl = "",
                                                posterUrl = "http://10.10.16.135/deep-${page.value}.png",
                                                animationUrl = "http://10.10.16.135/deep-${page.value}.mp4",
                                                exampleAudioUrl = "",
                                                successAudioUrl = "http://10.10.16.135/success.mp3",
                                                failedAudioUrl = "http://10.10.16.135/failed.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onQuestionNext = {
                            nextClicks += 1
                            page.value = 2
                            practice.value = TrainingPracticeUiState(isPromptCompleted = true)
                        },
                        onStartPracticeRecording = {
                            practice.value = practice.value.copy(isRecording = true)
                        },
                        onStopPracticeRecording = {
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                        onCompletePracticeTraining = { completionClicks += 1 },
                    )
                }
            }
        }

        composeRule.onNodeWithText("知道了").performClick()
        assertGuidedContentLayout(16f / 9f)
        composeRule.onNodeWithContentDescription("播放动作指导视频").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("下一题").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("开始呼吸动作录音").performClick()
        composeRule.onNodeWithContentDescription("停止呼吸动作录音").performClick()
        composeRule.onNodeWithText("正在检测有效声音...").assertIsDisplayed()
        composeRule.runOnIdle {
            practice.value =
                practice.value.copy(
                    isAnalyzing = false,
                    hasRecorded = true,
                )
        }
        composeRule.onNodeWithContentDescription("下一题").assertIsEnabled().performClick()
        assertEquals(1, nextClicks)
        composeRule.onNodeWithText("2/2").assertIsDisplayed()
        assertGuidedContentLayout(16f / 9f)
        composeRule.onNodeWithText("第 2 题").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("完成深呼吸训练").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("播放动作指导视频").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("开始呼吸动作录音").performClick()
        composeRule.onNodeWithContentDescription("停止呼吸动作录音").performClick()
        composeRule.runOnIdle {
            practice.value =
                practice.value.copy(
                    isAnalyzing = false,
                    hasRecorded = true,
                )
        }
        composeRule.onNodeWithText("录音有效，可播放确认").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("完成深呼吸训练").assertIsEnabled().performClick()
        assertEquals(1, completionClicks)
    }

    @Test
    fun pronounceUsesManualVoicedGuideTenSecondRecordingLocalPlaybackAndFreshPageGate() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 20,
                title = "发音训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.PronounceTraining,
                lastCompletedAt = "",
            )
        val practice = mutableStateOf(TrainingPracticeUiState(isPromptCompleted = true))
        var recordClicks = 0
        var stopClicks = 0
        var playbackClicks = 0
        var nextClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog =
                                    TrainingStageCatalog(
                                        "f9499c90-038f-4ee3-8567-407393234006",
                                        listOf(stage),
                                    ),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 69,
                                        page = 1,
                                        totalPages = 4,
                                        template = StageTemplate.PronounceTraining,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "ɑ",
                                                instruction = "ɑ：发音时，嘴唇自然张大，舌放平，声带颤动。",
                                                imageUrl = "http://10.10.16.135/pronounce.png",
                                                posterUrl = "http://10.10.16.135/preview.png",
                                                animationUrl = "http://10.10.16.135/pronounce.webm",
                                                exampleAudioUrl = "",
                                                successAudioUrl = "http://10.10.16.135/success.mp3",
                                                failedAudioUrl = "http://10.10.16.135/failed.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onQuestionNext = { nextClicks += 1 },
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practice.value = practice.value.copy(isRecording = true)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                        onTogglePracticeRecordingPlayback = {
                            playbackClicks += 1
                            practice.value =
                                practice.value.copy(
                                    isRecordingPlaybackPlaying = !practice.value.isRecordingPlaybackPlaying,
                                )
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithText("根据带声发音指导视频学习", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        composeRule.onNodeWithText("发音 ɑ").assertIsDisplayed()
        composeRule.onNodeWithText("嘴唇自然张大", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("播放发音指导视频").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("发音指导视频").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("下一题").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("开始发音录音").assertIsEnabled().performClick()
        assertEquals(1, recordClicks)
        composeRule.onNodeWithText("录音中，最长10秒").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("停止发音录音").performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithText("正在检测有效声音...").assertIsDisplayed()
        composeRule.runOnIdle {
            practice.value = practice.value.copy(isAnalyzing = false, hasRecorded = true)
        }
        composeRule.onNodeWithText("录音有效，可播放确认").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("播放本地录音").assertIsEnabled().performClick()
        assertEquals(1, playbackClicks)
        composeRule.onNodeWithContentDescription("下一题").assertIsEnabled().performClick()
        assertEquals(1, nextClicks)
    }

    @Test
    fun syllablePronunciationUsesVoicedGuideRecordingPlaybackAndFreshPageGate() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 6,
                title = "音节发音训练",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.SyllablePronunciation,
                lastCompletedAt = "",
            )
        val practice = mutableStateOf(TrainingPracticeUiState(isPromptCompleted = true))
        var recordClicks = 0
        var stopClicks = 0
        var playbackClicks = 0
        var nextClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog = TrainingStageCatalog("syllable-turn", listOf(stage)),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 12,
                                        page = 1,
                                        totalPages = 4,
                                        template = StageTemplate.SyllablePronunciation,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "bá",
                                                instruction = "拔：先紧闭双唇，使小团气流突破双唇阻碍。",
                                                imageUrl = "http://10.10.16.135/syllable_ba.png",
                                                posterUrl = "http://10.10.16.135/preview.png",
                                                animationUrl = "http://10.10.16.135/ba.webm",
                                                exampleAudioUrl = "",
                                                successAudioUrl = "http://10.10.16.135/success.mp3",
                                                failedAudioUrl = "http://10.10.16.135/failed.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onQuestionNext = { nextClicks += 1 },
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practice.value = practice.value.copy(isRecording = true)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                        onTogglePracticeRecordingPlayback = {
                            playbackClicks += 1
                            practice.value =
                                practice.value.copy(
                                    isRecordingPlaybackPlaying = !practice.value.isRecordingPlaybackPlaying,
                                )
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithText("根据带声音节指导视频学习", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        composeRule.onNodeWithText("音节 bá").assertIsDisplayed()
        composeRule.onNodeWithText("先紧闭双唇", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("播放音节指导视频").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("音节指导视频").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("全屏播放音节指导视频").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("下一题").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("开始音节录音").assertIsEnabled().performClick()
        assertEquals(1, recordClicks)
        composeRule.onNodeWithText("录音中，最长10秒").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("停止音节录音").performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithText("正在检测有效声音...").assertIsDisplayed()
        composeRule.runOnIdle {
            practice.value = practice.value.copy(isAnalyzing = false, hasRecorded = true)
        }
        composeRule.onNodeWithText("录音有效，可播放确认").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("播放本地录音").assertIsEnabled().performClick()
        assertEquals(1, playbackClicks)
        composeRule.onNodeWithContentDescription("下一题").assertIsEnabled().performClick()
        assertEquals(1, nextClicks)
    }

    @Test
    fun spokenExercisesUseTheirOwnHelpRecordingAndCompletionControls() {
        val course = trainingCourse().copy(id = 9000, templateId = 9000)
        val state = mutableStateOf(TrainingQuestionUiState())
        composeRule.activity.setContent {
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState = TrainingStageUiState(course = course),
                    questionState = state.value,
                    expanded = false,
                    onCoursesVisible = {},
                    onCourseClick = {},
                    onCourseBack = {},
                    onCourseRetry = {},
                    onStageRetry = {},
                )
            }
        }

        fun checkExercise(
            id: Int,
            template: StageTemplate,
            label: String,
            content: TrainingQuestionContent.Spoken,
        ) {
            val stage = TrainingStage(id, "${label}训练", 0, true, 1, template, "")
            val practice = TrainingPracticeUiState(isPromptCompleted = true)
            composeRule.runOnIdle {
                state.value =
                    TrainingQuestionUiState(
                        course = course,
                        stage = stage,
                        question = TrainingQuestion(id, 1, 1, template, content),
                        practice = practice,
                    )
            }
            composeRule.onNodeWithText("${content.instruction}\n\n录音将在", substring = true).assertIsDisplayed()
            composeRule.onNodeWithText("知道了").performClick()
            composeRule.onNodeWithText(content.phrase).assertIsDisplayed()
            composeRule.onNodeWithText(content.instruction).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("开始${label}录音").assertIsEnabled()
            composeRule.onNodeWithContentDescription("播放本地录音").assertIsNotEnabled()
            composeRule.onNodeWithContentDescription("完成${label}训练").assertIsNotEnabled()
            val strength = if (content.exercise == SpokenExercise.Strength) 38.5 else null
            composeRule.runOnIdle {
                state.value = state.value.copy(practice = practice.copy(hasRecorded = true, strength = strength))
            }
            if (strength != null) composeRule.onNodeWithText("本次声强读数 38.5").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("播放本地录音").assertIsEnabled()
            composeRule.onNodeWithContentDescription("完成${label}训练").assertIsEnabled()
        }

        checkExercise(
            9004,
            StageTemplate.DurationTraining,
            "声强",
            TrainingQuestionContent.Spoken(SpokenExercise.Strength, "/a/", "以舒适音量持续发音。"),
        )
        checkExercise(
            9008,
            StageTemplate.WordLearning,
            "句子",
            TrainingQuestionContent.Spoken(SpokenExercise.Sentence, "今天天气很好。", "朗读完整句子。"),
        )
        checkExercise(
            9009,
            StageTemplate.SyllablePronunciation,
            "轮转发音",
            TrainingQuestionContent.Spoken(SpokenExercise.Rotation, "pa-ta-ka", "连续、清晰地朗读。"),
        )
    }

    @Test
    fun wordLearningUsesManualStandardAudioRecordingPlaybackAndFreshPageGate() {
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 7,
                title = "词语学习",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 4,
                template = StageTemplate.WordLearning,
                lastCompletedAt = "",
            )
        val practice = mutableStateOf(TrainingPracticeUiState())
        var standardAudioClicks = 0
        var recordClicks = 0
        var stopClicks = 0
        var playbackClicks = 0
        var nextClicks = 0
        composeRule.activity.setContent {
            CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
                YuanyinTheme {
                    TrainingCatalogScreen(
                        courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                        stageState =
                            TrainingStageUiState(
                                course = course,
                                catalog = TrainingStageCatalog("word-turn", listOf(stage)),
                            ),
                        questionState =
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = 1,
                                question =
                                    TrainingQuestion(
                                        partId = 17,
                                        page = 1,
                                        totalPages = 4,
                                        template = StageTemplate.WordLearning,
                                        content =
                                            TrainingQuestionContent.Guided(
                                                title = "点击录音按钮，朗读图片右侧词语",
                                                instruction = "bá luó bo\n拔 萝 卜",
                                                imageUrl = "http://10.10.16.135/baluobo.png",
                                                posterUrl = "",
                                                animationUrl = "http://10.10.16.135/word.webm",
                                                exampleAudioUrl = "http://10.10.16.135/baluobo.mp3",
                                                successAudioUrl = "http://10.10.16.135/success.mp3",
                                                failedAudioUrl = "http://10.10.16.135/failed.mp3",
                                            ),
                                    ),
                                practice = practice.value,
                            ),
                        expanded = true,
                        onCoursesVisible = {},
                        onCourseClick = {},
                        onCourseBack = {},
                        onCourseRetry = {},
                        onStageRetry = {},
                        onQuestionNext = { nextClicks += 1 },
                        onTogglePracticePrompt = { standardAudioClicks += 1 },
                        onStartPracticeRecording = {
                            recordClicks += 1
                            practice.value = practice.value.copy(isRecording = true)
                        },
                        onStopPracticeRecording = {
                            stopClicks += 1
                            practice.value = practice.value.copy(isRecording = false, isAnalyzing = true)
                        },
                        onTogglePracticeRecordingPlayback = {
                            playbackClicks += 1
                            practice.value =
                                practice.value.copy(
                                    isRecordingPlaybackPlaying = !practice.value.isRecordingPlaybackPlaying,
                                )
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithText("点击图片或文字播放标准发音", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        composeRule.onNodeWithText("bá luó bo", substring = true).assertIsDisplayed()
        assertQuestionActions("上一题", "播放词语标准音", "播放本地录音", "开始词语录音", "下一题")
        composeRule.onNodeWithContentDescription("播放词语标准音").assertIsEnabled().performClick()
        assertEquals(1, standardAudioClicks)
        composeRule.onNodeWithContentDescription("下一题").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("开始词语录音").assertIsEnabled().performTouchInput {
            click(center.copy(y = height - 4.dp.toPx()))
        }
        assertEquals(1, recordClicks)
        composeRule.onNodeWithText("录音中，最长10秒").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("停止词语录音").performClick()
        assertEquals(1, stopClicks)
        composeRule.onNodeWithText("正在检测有效声音...").assertIsDisplayed()
        composeRule.runOnIdle {
            practice.value = practice.value.copy(isAnalyzing = false, hasRecorded = true)
        }
        composeRule.onNodeWithText("录音有效，可播放确认").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("播放本地录音").assertIsEnabled().performClick()
        assertEquals(1, playbackClicks)
        composeRule.onNodeWithContentDescription("下一题").assertIsEnabled().performClick()
        assertEquals(1, nextClicks)
    }

    @Test
    fun auditoryDiscriminationPreservesHelpPlaybackAndCompletionControls() {
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 17,
                title = "听觉分辨",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 2,
                template = StageTemplate.AuditoryDiscrimination,
                lastCompletedAt = "",
            )
        var choiceUrl = ""
        var sequenceClicks = 0
        var completionClicks = 0
        composeRule.activity.setContent {
            var playback by remember { mutableStateOf(TrainingPlaybackUiState()) }
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState =
                        TrainingStageUiState(
                            course = course,
                            catalog = TrainingStageCatalog("f9499c90-038f-4ee3-8567-407393234006", listOf(stage)),
                        ),
                    questionState =
                        TrainingQuestionUiState(
                            course = course,
                            stage = stage,
                            requestedPage = 2,
                            question =
                                TrainingQuestion(
                                    partId = 192,
                                    page = 2,
                                    totalPages = 2,
                                    template = StageTemplate.AuditoryDiscrimination,
                                    content =
                                        TrainingQuestionContent.Choice(
                                            promptAudioUrl = "",
                                            options =
                                                listOf(
                                                    TrainingChoiceOption(
                                                        0,
                                                        "啊",
                                                        "http://10.10.16.135/one.png",
                                                        "http://10.10.16.135/one.mp3",
                                                        null,
                                                    ),
                                                    TrainingChoiceOption(
                                                        1,
                                                        "喔",
                                                        "http://10.10.16.135/two.png",
                                                        "http://10.10.16.135/two.mp3",
                                                        null,
                                                    ),
                                                ),
                                        ),
                                ),
                        ),
                    playbackState = playback,
                    expanded = true,
                    onCoursesVisible = {},
                    onCourseClick = {},
                    onCourseBack = {},
                    onCourseRetry = {},
                    onStageRetry = {},
                    onChoiceAudioClick = { choiceUrl = it },
                    onToggleSequence = {
                        sequenceClicks += 1
                        playback =
                            if (playback.isActive) {
                                TrainingPlaybackUiState()
                            } else {
                                TrainingPlaybackUiState(
                                    activeUrl = "http://10.10.16.135/one.mp3",
                                    isActive = true,
                                    isSequence = true,
                                    isPreparing = true,
                                )
                            }
                    },
                    onCompleteAuditoryChoice = { completionClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("帮助").assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val questionBounds =
            composeRule.onNodeWithTag("training-question-screen").fetchSemanticsNode().boundsInRoot
        assertEquals(rootBounds.left, questionBounds.left, 1f)
        assertEquals(rootBounds.right, questionBounds.right, 1f)
        val firstChoiceBounds = composeRule.onNodeWithTag("training-choice-0").fetchSemanticsNode().boundsInRoot
        val secondChoiceBounds = composeRule.onNodeWithTag("training-choice-1").fetchSemanticsNode().boundsInRoot
        assertTrue(firstChoiceBounds.width > rootBounds.width * 0.2f)
        assertTrue(secondChoiceBounds.width > rootBounds.width * 0.2f)
        assertEquals(
            rootBounds.center.x - firstChoiceBounds.center.x,
            secondChoiceBounds.center.x - rootBounds.center.x,
            rootBounds.width * 0.03f,
        )
        val sequenceBounds =
            composeRule.onNodeWithContentDescription("播放全部示范音").fetchSemanticsNode().boundsInRoot
        assertEquals(rootBounds.center.x, sequenceBounds.center.x, rootBounds.width * 0.03f)
        assertQuestionActions("上一题", "播放全部示范音", "完成听觉分辨训练")
        captureRoot("training-question-controls.png")
        composeRule.onNodeWithText("第 2 题").assertDoesNotExist()
        composeRule.onNodeWithText("2/2").assertIsDisplayed()
        composeRule.onNodeWithText("啊").performClick()
        assertEquals("http://10.10.16.135/one.mp3", choiceUrl)
        composeRule.onNodeWithContentDescription("播放全部示范音").performTouchInput {
            click(center.copy(y = height - 4.dp.toPx()))
        }
        composeRule.onNodeWithTag("auditory-sequence-buffering", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("停止示范音").assertIsDisplayed().performTouchInput {
            click(center.copy(y = 4.dp.toPx()))
        }
        composeRule.onNodeWithTag("auditory-sequence-buffering", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("完成听觉分辨训练").performClick()
        assertEquals(2, sequenceClicks)
        assertEquals(1, completionClicks)
    }

    @Test
    fun auditoryIdentificationRequiresPromptBeforeChoiceAndUsesDedicatedCompletionControl() {
        val course = trainingCourse()
        val stage =
            TrainingStage(
                id = 18,
                title = "听觉辨识",
                learnedTimes = 0,
                isUnlocked = true,
                totalParts = 1,
                template = StageTemplate.AuditoryIdentification,
                lastCompletedAt = "",
            )
        var promptClicks = 0
        var selectedOptionId: Int? = null
        var completionClicks = 0
        composeRule.activity.setContent {
            var identification by remember { mutableStateOf(TrainingIdentificationUiState()) }
            YuanyinTheme {
                TrainingCatalogScreen(
                    courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    stageState =
                        TrainingStageUiState(
                            course = course,
                            catalog = TrainingStageCatalog("f9499c90-038f-4ee3-8567-407393234006", listOf(stage)),
                        ),
                    questionState =
                        TrainingQuestionUiState(
                            course = course,
                            stage = stage,
                            requestedPage = 1,
                            question = identificationQuestion(),
                            identification = identification,
                        ),
                    expanded = true,
                    onCoursesVisible = {},
                    onCourseClick = {},
                    onCourseBack = {},
                    onCourseRetry = {},
                    onStageRetry = {},
                    onToggleIdentificationPrompt = {
                        promptClicks += 1
                        identification = TrainingIdentificationUiState(isSelectionEnabled = true)
                    },
                    onIdentificationChoice = { optionId ->
                        selectedOptionId = optionId
                        identification =
                            identification.copy(
                                isSelectionEnabled = false,
                                selectedOptionId = optionId,
                            )
                    },
                    onCompleteAuditoryChoice = { completionClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("帮助").assertIsDisplayed()
        composeRule
            .onNodeWithText("应用会先播放该图片对应的发音，再播放正确或错误提示音。", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("知道了").performClick()
        composeRule.onNodeWithText("坡").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("播放题干音").performClick()
        assertEquals(1, promptClicks)
        composeRule.onNodeWithText("坡").assertIsEnabled().performClick()
        assertEquals(0, selectedOptionId)
        composeRule.onNodeWithContentDescription("完成听觉辨识训练").performClick()
        assertEquals(1, completionClicks)
    }

    private fun identificationQuestion() =
        TrainingQuestion(
            partId = 947,
            page = 1,
            totalPages = 1,
            template = StageTemplate.AuditoryIdentification,
            content =
                TrainingQuestionContent.Choice(
                    promptAudioUrl = "http://10.10.16.135/prompt.mp3",
                    options =
                        listOf(
                            TrainingChoiceOption(
                                0,
                                "坡",
                                "http://10.10.16.135/po.png",
                                "http://10.10.16.135/po.mp3",
                                false,
                            ),
                            TrainingChoiceOption(
                                1,
                                "趴",
                                "http://10.10.16.135/pa.png",
                                "http://10.10.16.135/pa.mp3",
                                true,
                            ),
                        ),
                    feedback =
                        TrainingChoiceFeedback(
                            success =
                                TrainingFeedbackMedia(
                                    "http://10.10.16.135/success.mp3",
                                    "http://10.10.16.135/success.webm",
                                    "http://10.10.16.135/success.png",
                                ),
                            failed =
                                TrainingFeedbackMedia(
                                    "http://10.10.16.135/failed.mp3",
                                    "http://10.10.16.135/failed.webm",
                                    "",
                                ),
                        ),
                ),
        )

    private fun assertQuestionActions(vararg descriptions: String) {
        val density = composeRule.activity.resources.displayMetrics.density
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val large = root.width >= 600 * density && root.height >= 480 * density
        val target = (if (large) 68 else 48) * density
        val clearance = (if (large) 40 else 20) * density
        val buttons =
            descriptions.map { description ->
                composeRule
                    .onNodeWithContentDescription(description)
                    .assertIsDisplayed()
                    .fetchSemanticsNode()
                    .boundsInRoot
            }
        buttons.forEachIndexed { index, bounds ->
            assertTrue(descriptions[index], bounds.width >= target - 1 && bounds.height >= target - 1)
            assertTrue(descriptions[index], root.bottom - bounds.bottom >= clearance - 1)
            assertTrue(descriptions[index], buttons.take(index).none { it.overlaps(bounds) })
        }
    }

    private fun assertGuidedContentLayout(expectedAspectRatio: Float) {
        val instructionBounds =
            composeRule.onNodeWithTag("guided-instruction-block").fetchSemanticsNode().boundsInRoot
        val mediaBounds = composeRule.onNodeWithTag("guided-media").fetchSemanticsNode().boundsInRoot
        assertEquals(instructionBounds.center.x, mediaBounds.center.x, mediaBounds.width * 0.03f)
        assertTrue(instructionBounds.bottom < mediaBounds.top)
        assertEquals(expectedAspectRatio, mediaBounds.width / mediaBounds.height, 0.05f)
    }

    private fun captureRoot(fileName: String) {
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
