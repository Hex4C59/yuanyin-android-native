package com.yuanyin.children.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.MainActivity
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationExercise
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import com.yuanyin.children.evaluation.ui.CognitiveUiState
import com.yuanyin.children.evaluation.ui.EvaluationCatalogUiState
import com.yuanyin.children.evaluation.ui.EvaluationScreen
import com.yuanyin.children.evaluation.ui.EvaluationStageUiState
import com.yuanyin.children.rehab.ui.RehabScreen
import com.yuanyin.children.rehab.ui.RehabUiState
import com.yuanyin.children.training.model.TrainingChoiceOption
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import com.yuanyin.children.training.ui.TrainingCatalogScreen
import com.yuanyin.children.training.ui.TrainingCourseUiState
import com.yuanyin.children.training.ui.TrainingQuestionUiState
import com.yuanyin.children.training.ui.TrainingStageUiState
import com.yuanyin.children.ui.theme.YuanyinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdaptiveContentLayoutsInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun speechEvaluationReflowsAcrossCompactMediumAndExpandedWidths() {
        val viewportWidth = mutableStateOf(388.dp)
        val template = evaluationTemplate()
        val exercise =
            EvaluationExercise(
                templateId = template.id,
                turn = "synthetic-turn",
                stage =
                    EvaluationStage(
                        id = template.id,
                        name = template.name,
                        imageUrl = TEST_MEDIA_URL,
                        totalParts = 1,
                        template = StageTemplate.SoundEvaluation,
                        evaluationCount = 0,
                        lastEvaluatedAt = "",
                    ),
                partId = template.id,
                instruction = "点击录音并持续发音",
                posterUrl = TEST_MEDIA_URL,
                sampleAudioUrl = TEST_MEDIA_URL,
            )

        composeRule.activity.setContent {
            AdaptiveViewport(viewportWidth) {
                EvaluationScreen(
                    catalogState = EvaluationCatalogUiState(hasLoaded = true),
                    stageState = EvaluationStageUiState(template = template, exercise = exercise),
                    cognitiveState = CognitiveUiState(),
                    onVisible = {},
                    onRetryCatalog = {},
                    onTemplateClick = {},
                    onTemplateBack = {},
                    onTemplateRetry = {},
                    onPlayEvaluationSample = {},
                    onStartEvaluationRecording = {},
                    onStopEvaluationRecording = {},
                    onEvaluationPermissionDenied = {},
                    onRetryEvaluationSubmission = {},
                    onCognitiveClick = {},
                    onCognitiveBack = {},
                    onCognitiveRetry = {},
                    onPreviousQuestion = {},
                    onNextQuestion = {},
                    onPlayTitleAudio = {},
                    onPlayQuestionAudio = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        listOf(388.dp, 720.dp).forEach { width ->
            resize(viewportWidth, width)
            val visual = bounds("evaluation-visual")
            val controls = bounds("evaluation-controls")
            assertTrue(
                "$width evaluation controls must stack below the visual: visual=$visual controls=$controls",
                visual.bottom <= controls.top + 1f,
            )
            assertInsideViewport(visual)
            assertInsideViewport(controls)
        }

        resize(viewportWidth, 960.dp)
        val visual = bounds("evaluation-visual")
        val controls = bounds("evaluation-controls")
        assertTrue("Expanded evaluation controls must be beside the visual", visual.right <= controls.left)
        assertInsideViewport(visual)
        assertInsideViewport(controls)
    }

    @Test
    fun cognitiveQuestionReflowsAcrossCompactMediumAndExpandedWidths() {
        val viewportWidth = mutableStateOf(388.dp)
        val group = CognitiveGroup(1, "合成认知评估", 3, 1, "仅用于布局回归")
        val question =
            CognitiveQuestion(
                id = 1,
                groupId = group.id,
                title = "合成认知题",
                type = "image",
                contentText = "请观察图片并回答问题",
                imageUrl = TEST_MEDIA_URL,
            )
        composeRule.activity.setContent {
            AdaptiveViewport(viewportWidth) {
                EvaluationScreen(
                    catalogState = EvaluationCatalogUiState(hasLoaded = true),
                    stageState = EvaluationStageUiState(),
                    cognitiveState =
                        CognitiveUiState(
                            group = group,
                            questionSet = CognitiveQuestionSet(group.id, group.name, 3, listOf(question)),
                        ),
                    onVisible = {},
                    onRetryCatalog = {},
                    onTemplateClick = {},
                    onTemplateBack = {},
                    onTemplateRetry = {},
                    onPlayEvaluationSample = {},
                    onStartEvaluationRecording = {},
                    onStopEvaluationRecording = {},
                    onEvaluationPermissionDenied = {},
                    onRetryEvaluationSubmission = {},
                    onCognitiveClick = {},
                    onCognitiveBack = {},
                    onCognitiveRetry = {},
                    onPreviousQuestion = {},
                    onNextQuestion = {},
                    onPlayTitleAudio = {},
                    onPlayQuestionAudio = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        listOf(388.dp, 720.dp).forEach { width ->
            resize(viewportWidth, width)
            val details = bounds("cognitive-details")
            val visual = bounds("cognitive-visual")
            assertTrue("$width cognitive visual must stack below details", details.bottom <= visual.top)
            assertInsideViewport(details)
            assertInsideViewport(visual)
        }

        resize(viewportWidth, 960.dp)
        val details = bounds("cognitive-details")
        val visual = bounds("cognitive-visual")
        assertTrue("Expanded cognitive visual must be beside details", details.right <= visual.left)
        assertInsideViewport(details)
        assertInsideViewport(visual)
    }

    @Test
    fun trainingChoicesUseOneColumnThenBoundedGridColumns() {
        val viewportWidth = mutableStateOf(388.dp)
        val course = trainingCourse()
        val stage = trainingStage(StageTemplate.AuditoryDiscrimination, "听觉分辨")
        val question =
            TrainingQuestion(
                partId = 1,
                page = 1,
                totalPages = 1,
                template = stage.template,
                content =
                    TrainingQuestionContent.Choice(
                        promptAudioUrl = TEST_MEDIA_URL,
                        options =
                            listOf(
                                TrainingChoiceOption(1, "选项一", TEST_MEDIA_URL, TEST_MEDIA_URL, null),
                                TrainingChoiceOption(2, "选项二", TEST_MEDIA_URL, TEST_MEDIA_URL, null),
                            ),
                    ),
            )
        composeRule.activity.setContent {
            AdaptiveViewport(viewportWidth) {
                TrainingQuestionHarness(course, stage, question)
            }
        }
        composeRule.onNodeWithText("知道了").performClick()

        resize(viewportWidth, 388.dp)
        val compactFirst = bounds("training-choice-1")
        val compactSecond = bounds("training-choice-2")
        assertTrue(
            "Compact training choices must use one column: first=$compactFirst second=$compactSecond",
            compactFirst.bottom <= compactSecond.top + 1f,
        )
        assertInsideViewport(compactFirst)
        assertInsideViewport(compactSecond)

        listOf(720.dp, 960.dp).forEach { width ->
            resize(viewportWidth, width)
            val first = bounds("training-choice-1")
            val second = bounds("training-choice-2")
            assertEquals("$width training choices must share a row", first.center.y, second.center.y, 2f)
            assertTrue("$width second training choice must be to the right", first.right <= second.left)
            assertTrue("$width training cards must remain bounded", first.width <= 360f * density + 1f)
            assertTrue("$width training cards must remain bounded", second.width <= 360f * density + 1f)
            assertInsideViewport(first)
            assertInsideViewport(second)
        }
    }

    @Test
    fun pronunciationAndRehabMediaSwitchFromStacksToRelatedPanes() {
        val viewportWidth = mutableStateOf(388.dp)
        val showRehab = mutableStateOf(false)
        val course = trainingCourse()
        val stage = trainingStage(StageTemplate.PronounceTraining, "发音训练")
        val question =
            TrainingQuestion(
                partId = 2,
                page = 1,
                totalPages = 1,
                template = stage.template,
                content =
                    TrainingQuestionContent.Guided(
                        title = "ba",
                        instruction = "观看示范后练习发音",
                        imageUrl = TEST_MEDIA_URL,
                        posterUrl = TEST_MEDIA_URL,
                        animationUrl = TEST_MEDIA_URL,
                        exampleAudioUrl = "",
                        successAudioUrl = "",
                        failedAudioUrl = "",
                    ),
            )
        composeRule.activity.setContent {
            AdaptiveViewport(viewportWidth) {
                if (showRehab.value) {
                    RehabScreen(
                        uiState = RehabUiState(),
                        onDemoCompleted = {},
                        onVowelSelected = {},
                        onNextVowel = {},
                        onRecord = {},
                        onStopRecording = {},
                        onPermissionDenied = {},
                        onRetryUpload = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    TrainingQuestionHarness(course, stage, question)
                }
            }
        }
        composeRule.onNodeWithText("知道了").performClick()

        listOf(388.dp, 620.dp).forEach { width ->
            resize(viewportWidth, width)
            val image = bounds("pronounce-image")
            val video = bounds("pronounce-video")
            assertTrue("$width pronunciation video must stack below its image", image.bottom <= video.top)
        }
        resize(viewportWidth, 960.dp)
        val expandedImage = bounds("pronounce-image")
        val expandedVideo = bounds("pronounce-video")
        assertEquals(expandedImage.center.y, expandedVideo.center.y, 2f)
        assertTrue("Expanded pronunciation media must use related panes", expandedImage.right <= expandedVideo.left)

        composeRule.runOnIdle { showRehab.value = true }
        listOf(388.dp, 720.dp).forEach { width ->
            resize(viewportWidth, width)
            val demo = composeRule.onNodeWithText("标准示范").fetchSemanticsNode().boundsInRoot
            val result = composeRule.onNodeWithText("我的发音轨迹").fetchSemanticsNode().boundsInRoot
            assertTrue("$width rehab result must stack below the demo", demo.bottom <= result.top)
        }
        resize(viewportWidth, 960.dp)
        val expandedDemo = composeRule.onNodeWithText("标准示范").fetchSemanticsNode().boundsInRoot
        val expandedResult = composeRule.onNodeWithText("我的发音轨迹").fetchSemanticsNode().boundsInRoot
        assertEquals(expandedDemo.center.y, expandedResult.center.y, 2f)
        assertTrue("Expanded rehab result must be beside the demo", expandedDemo.right <= expandedResult.left)
    }

    @Composable
    private fun AdaptiveViewport(
        width: MutableState<Dp>,
        content: @Composable () -> Unit,
    ) {
        YuanyinTheme {
            Box(
                Modifier
                    .width(width.value)
                    .height(VIEWPORT_HEIGHT)
                    .testTag(VIEWPORT_TAG),
            ) {
                content()
            }
        }
    }

    @Composable
    private fun TrainingQuestionHarness(
        course: TrainingCourse,
        stage: TrainingStage,
        question: TrainingQuestion,
    ) {
        TrainingCatalogScreen(
            courseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
            stageState =
                TrainingStageUiState(
                    course = course,
                    catalog = TrainingStageCatalog("synthetic-turn", listOf(stage)),
                ),
            questionState =
                TrainingQuestionUiState(
                    course = course,
                    stage = stage,
                    question = question,
                ),
            expanded = true,
            onCoursesVisible = {},
            onCourseClick = {},
            onCourseBack = {},
            onCourseRetry = {},
            onStageRetry = {},
            modifier = Modifier.fillMaxSize(),
        )
    }

    private fun resize(
        widthState: MutableState<Dp>,
        width: Dp,
    ) {
        composeRule.runOnIdle { widthState.value = width }
        composeRule.waitForIdle()
    }

    private fun bounds(tag: String): Rect = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun assertInsideViewport(rect: Rect) {
        val viewport = bounds(VIEWPORT_TAG)
        assertTrue("Content starts outside the viewport: $rect in $viewport", rect.left >= viewport.left - 1f)
        assertTrue("Content ends outside the viewport: $rect in $viewport", rect.right <= viewport.right + 1f)
        assertTrue("Content starts above the viewport: $rect in $viewport", rect.top >= viewport.top - 1f)
        assertTrue("Content ends below the viewport: $rect in $viewport", rect.bottom <= viewport.bottom + 1f)
    }

    private fun evaluationTemplate() = EvaluationTemplate(1, "声强评估", TEST_MEDIA_URL, false)

    private fun trainingCourse() = TrainingCourse(1, 1, "合成训练课程", TEST_MEDIA_URL, 0, 1)

    private fun trainingStage(
        template: StageTemplate,
        title: String,
    ) = TrainingStage(1, title, 0, true, 1, template, "")

    private val density: Float
        get() = composeRule.activity.resources.displayMetrics.density

    private companion object {
        val VIEWPORT_HEIGHT = 720.dp
        const val VIEWPORT_TAG = "adaptive-test-viewport"
        const val TEST_MEDIA_URL = "https://emotionannotation.siat.ac.cn/lansys/synthetic-layout-fixture"
    }
}
