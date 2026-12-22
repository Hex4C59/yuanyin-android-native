package com.yuanyin.children

import android.graphics.Bitmap
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.ui.PlayerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.auth.ui.LoginMessage
import com.yuanyin.children.auth.ui.LoginScreen
import com.yuanyin.children.auth.ui.LoginUiState
import com.yuanyin.children.core.media.Media3VideoPlayerFactory
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import com.yuanyin.children.course.ui.CourseDetailScreen
import com.yuanyin.children.course.ui.CourseDetailUiState
import com.yuanyin.children.course.ui.CourseListScreen
import com.yuanyin.children.course.ui.CourseListUiState
import com.yuanyin.children.course.ui.CourseMessage
import com.yuanyin.children.course.ui.CoursePurchaseMessage
import com.yuanyin.children.course.ui.CoursePurchaseUiState
import com.yuanyin.children.course.ui.ExpandedCourseBrowser
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationExercise
import com.yuanyin.children.evaluation.model.EvaluationPromptOption
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import com.yuanyin.children.evaluation.ui.CognitiveUiState
import com.yuanyin.children.evaluation.ui.EvaluationCatalogUiState
import com.yuanyin.children.evaluation.ui.EvaluationStageUiState
import com.yuanyin.children.history.model.EvaluationHistoryItem
import com.yuanyin.children.history.model.LearningHistoryItem
import com.yuanyin.children.history.ui.EvaluationHistoryScreen
import com.yuanyin.children.history.ui.EvaluationHistoryUiState
import com.yuanyin.children.history.ui.HistoryMessage
import com.yuanyin.children.history.ui.LearningHistoryScreen
import com.yuanyin.children.history.ui.LearningHistoryUiState
import com.yuanyin.children.news.model.NewsDetail
import com.yuanyin.children.news.model.NewsImage
import com.yuanyin.children.news.model.NewsSummary
import com.yuanyin.children.news.ui.ExpandedNewsBrowser
import com.yuanyin.children.news.ui.NewsDetailScreen
import com.yuanyin.children.news.ui.NewsDetailUiState
import com.yuanyin.children.news.ui.NewsListScreen
import com.yuanyin.children.news.ui.NewsListUiState
import com.yuanyin.children.news.ui.NewsMessage
import com.yuanyin.children.profile.data.AvatarCrop
import com.yuanyin.children.profile.data.AvatarDraft
import com.yuanyin.children.profile.data.RegionNode
import com.yuanyin.children.profile.model.UserProfile
import com.yuanyin.children.profile.ui.AvatarDraftUiState
import com.yuanyin.children.profile.ui.AvatarEditScreen
import com.yuanyin.children.profile.ui.BirthdayEditScreen
import com.yuanyin.children.profile.ui.BurdenTypeEditScreen
import com.yuanyin.children.profile.ui.NicknameEditScreen
import com.yuanyin.children.profile.ui.ProfileDetailScreen
import com.yuanyin.children.profile.ui.ProfileEditMessage
import com.yuanyin.children.profile.ui.ProfileEditUiState
import com.yuanyin.children.profile.ui.ProfileHomeScreen
import com.yuanyin.children.profile.ui.ProfileUiState
import com.yuanyin.children.profile.ui.ProvinceEditScreen
import com.yuanyin.children.profile.ui.RegionUiState
import com.yuanyin.children.profile.ui.SexEditScreen
import com.yuanyin.children.rehab.ui.RehabUiState
import com.yuanyin.children.settings.ui.AboutScreen
import com.yuanyin.children.settings.ui.SettingsScreen
import com.yuanyin.children.settings.ui.SettingsUiState
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.model.TrainingStageCatalog
import com.yuanyin.children.training.ui.TrainingCourseUiState
import com.yuanyin.children.training.ui.TrainingQuestionUiState
import com.yuanyin.children.training.ui.TrainingStageUiState
import com.yuanyin.children.ui.LocalMediaVideoPlayerFactory
import com.yuanyin.children.ui.TopLevelDestination
import com.yuanyin.children.ui.YuanyinLayout
import com.yuanyin.children.ui.YuanyinMainShell
import com.yuanyin.children.ui.theme.YuanyinTheme
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class YuanyinAppTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val mediaVideoPlayerFactory by lazy {
        Media3VideoPlayerFactory(composeRule.activity, OkHttpClient())
    }

    @Test
    fun switchesAcrossFourTopLevelDestinationsWithoutRehabilitation() {
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(rehabUiState = RehabUiState())
            }
        }
        mapOf(
            "训练" to "暂无训练计划",
            "课程" to "暂无课程",
            "资讯" to "暂无资讯",
            "我的" to "账户已登录",
        ).forEach { (label, emptyLabel) ->
            composeRule.onAllNodes(hasText(label) and hasClickAction())[0].performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                runCatching {
                    composeRule
                        .onNodeWithContentDescription(label)
                        .fetchSemanticsNode()
                        .config[SemanticsProperties.Selected]
                }.getOrDefault(false)
            }
            composeRule.onNodeWithContentDescription(label).assertIsSelected()
            composeRule.onAllNodesWithText(label).assertCountEquals(2)
            composeRule.onNodeWithText(emptyLabel).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("康复").assertDoesNotExist()
            composeRule.onNodeWithText("康复").assertDoesNotExist()
            composeRule.onNodeWithTag("rehab-screen").assertDoesNotExist()
        }
    }

    @Test
    fun restoresFormerRehabilitationDestinationToTraining() {
        val mounted = mutableStateOf(true)
        val destinations = mutableStateOf<List<TopLevelDestination>>(TopLevelDestination.entries)
        composeRule.activity.setContent {
            YuanyinTheme {
                val holder = rememberSaveableStateHolder()
                if (mounted.value) {
                    holder.SaveableStateProvider("shell") {
                        YuanyinMainShell(
                            visibleDestinations = destinations.value,
                            rehabUiState = RehabUiState(),
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithContentDescription("康复").performClick()
        composeRule.onNodeWithTag("rehab-screen").assertIsDisplayed()
        composeRule.runOnIdle { mounted.value = false }
        composeRule.onNodeWithTag("rehab-screen").assertDoesNotExist()
        composeRule.runOnIdle {
            destinations.value = TopLevelDestination.visible
            mounted.value = true
        }
        composeRule.onNodeWithContentDescription("训练").assertIsSelected()
        composeRule.onNodeWithText("暂无训练计划").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("康复").assertDoesNotExist()
        composeRule.onNodeWithTag("rehab-screen").assertDoesNotExist()
    }

    @Test
    fun opensSystemEvaluationAndHidesBottomNavigationInsideCognitiveQuestions() {
        val group = CognitiveGroup(4, "MoCA", 10, 2, "量表总分30分")
        val questionSet =
            CognitiveQuestionSet(
                groupId = 4,
                groupName = "MoCA",
                estimatedMinutes = 10,
                questions = listOf(CognitiveQuestion(1, 4, "按序连线", "text", contentText = "请按顺序连线")),
            )
        val cognitiveState = mutableStateOf(CognitiveUiState())
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    userMode = UserMode.Elder,
                    trainingCourseState = TrainingCourseUiState(hasLoaded = true),
                    trainingStageState = TrainingStageUiState(),
                    evaluationCatalogState =
                        EvaluationCatalogUiState(
                            hasLoaded = true,
                            templates =
                                listOf(
                                    EvaluationTemplate(
                                        9401,
                                        "声强评估",
                                        "https://emotionannotation.siat.ac.cn/lansys/local-media/evaluation.png",
                                        false,
                                    ),
                                ),
                            cognitiveGroups = listOf(group),
                        ),
                    evaluationStageState = EvaluationStageUiState(),
                    cognitiveState = cognitiveState.value,
                    onCognitiveGroupClick = {
                        cognitiveState.value = CognitiveUiState(group = group, questionSet = questionSet)
                    },
                    onCognitiveBack = { cognitiveState.value = CognitiveUiState() },
                )
            }
        }

        composeRule.onNodeWithText("系统评估").performClick()
        composeRule.onNodeWithText("发音评估").assertIsDisplayed()
        composeRule.onNodeWithTag("evaluation-catalog").performScrollToNode(hasText("认知评估"))
        composeRule.onNodeWithText("认知评估").assertIsDisplayed()
        composeRule.onNodeWithTag("evaluation-catalog").performScrollToNode(hasText("MoCA"))
        composeRule.onNodeWithTag("cognitive-group-4").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("cognitive-question-screen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("训练").assertDoesNotExist()
        val density = composeRule.activity.resources.displayMetrics.density
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        listOf("上一题", "下一题").forEach { label ->
            val button = composeRule.onNodeWithContentDescription(label).assertIsDisplayed()
            val bounds = button.fetchSemanticsNode().boundsInRoot
            assertTrue(label, bounds.width >= 48 * density - 1 && bounds.height >= 48 * density - 1)
            assertTrue(label, root.bottom - bounds.bottom >= 20 * density - 1)
        }

        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.onNodeWithContentDescription("训练").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("康复").assertDoesNotExist()
    }

    @Test
    fun childSystemEvaluationShowsSixDirectEvaluationsAndResultWithoutCollection() {
        val directEvaluationNames =
            listOf(
                "声强评估",
                "持续音长评估",
                "音高控制评估",
                "嗓音质量评估",
                "发音清晰度评估",
                "流利度评估",
            )
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    userMode = UserMode.Child,
                    trainingCourseState = TrainingCourseUiState(hasLoaded = true),
                    trainingStageState = TrainingStageUiState(),
                    evaluationCatalogState =
                        EvaluationCatalogUiState(
                            hasLoaded = true,
                            templates =
                                listOf(
                                    EvaluationTemplate(
                                        4,
                                        "课程评估",
                                        "https://emotionannotation.siat.ac.cn/lansys/local-media/course.png",
                                        false,
                                        isCollection = true,
                                    ),
                                ) +
                                    directEvaluationNames.mapIndexed { index, name ->
                                        EvaluationTemplate(
                                            9501 + index,
                                            name,
                                            "https://emotionannotation.siat.ac.cn/lansys/local-media/sound.png",
                                            false,
                                        )
                                    },
                        ),
                    evaluationStageState = EvaluationStageUiState(),
                    cognitiveState = CognitiveUiState(),
                )
            }
        }

        composeRule.onNodeWithText("系统评估").performClick()

        composeRule.onNodeWithText("综合评估").assertDoesNotExist()
        composeRule.onNodeWithText("单项评估").assertDoesNotExist()
        composeRule.onNodeWithText("课程评估").assertDoesNotExist()
        directEvaluationNames.forEach { name -> composeRule.onNodeWithText(name).assertIsDisplayed() }
        composeRule.onNodeWithTag("evaluation-result").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("评估结果").assertIsDisplayed()
    }

    @Test
    fun speechEvaluationCardOpensExecutableQuestionWithoutDuplicateStagePage() {
        val template =
            EvaluationTemplate(
                9501,
                "声强评估",
                "https://emotionannotation.siat.ac.cn/lansys/local-media/evaluation.png",
                false,
            )
        val exercise =
            EvaluationExercise(
                templateId = template.id,
                turn = "turn-1",
                stage =
                    EvaluationStage(
                        9501,
                        "声强评估",
                        template.imageUrl,
                        1,
                        StageTemplate.SoundEvaluation,
                        0,
                        "",
                    ),
                partId = 9501,
                instruction = "点击录音并持续发音bā",
                sampleAudioUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/ba.mp3",
            )
        val execution = mutableStateOf(EvaluationStageUiState())
        var sampleClicks = 0
        composeRule.activity.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory,
            ) {
                YuanyinTheme {
                    YuanyinMainShell(
                        userMode = UserMode.Child,
                        trainingCourseState = TrainingCourseUiState(hasLoaded = true),
                        trainingStageState = TrainingStageUiState(),
                        evaluationCatalogState =
                            EvaluationCatalogUiState(
                                hasLoaded = true,
                                templates = listOf(template),
                            ),
                        evaluationStageState = execution.value,
                        cognitiveState = CognitiveUiState(),
                        onEvaluationTemplateClick = {
                            execution.value = EvaluationStageUiState(template = template, exercise = exercise)
                        },
                        onEvaluationPlaySample = { sampleClicks += 1 },
                    )
                }
            }
        }

        composeRule.onNodeWithText("系统评估").performClick()
        composeRule.onNodeWithTag("evaluation-catalog").performScrollToNode(hasText(template.name))
        composeRule.onNodeWithTag("evaluation-template-9501").assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("evaluation-execution-screen").assertIsDisplayed()
        composeRule.onNodeWithText("点击录音并持续发音bā").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("evaluation-stage-screen").assertDoesNotExist()
        composeRule
            .onNodeWithText("播放标准音")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, sampleClicks)
    }

    @Test
    fun qualityEvaluationOptionShowsSingleSelectionFeedback() {
        val template =
            EvaluationTemplate(
                9504,
                "嗓音质量评估",
                "https://emotionannotation.siat.ac.cn/lansys/local-media/evaluation.png",
                false,
            )
        val exercise =
            EvaluationExercise(
                templateId = template.id,
                turn = "turn-1",
                stage =
                    EvaluationStage(
                        9504,
                        "嗓音质量评估",
                        template.imageUrl,
                        1,
                        StageTemplate.QualityEvaluationUp,
                        0,
                        "",
                    ),
                partId = 9504,
                instruction = "分别点击图片并发音",
                options =
                    listOf(
                        EvaluationPromptOption("a", template.imageUrl),
                        EvaluationPromptOption("o", template.imageUrl),
                    ),
            )
        val execution = mutableStateOf(EvaluationStageUiState())
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    userMode = UserMode.Child,
                    trainingCourseState = TrainingCourseUiState(hasLoaded = true),
                    trainingStageState = TrainingStageUiState(),
                    evaluationCatalogState =
                        EvaluationCatalogUiState(
                            hasLoaded = true,
                            templates = listOf(template),
                        ),
                    evaluationStageState = execution.value,
                    cognitiveState = CognitiveUiState(),
                    onEvaluationTemplateClick = {
                        execution.value = EvaluationStageUiState(template = template, exercise = exercise)
                    },
                )
            }
        }

        composeRule.onNodeWithText("系统评估").performClick()
        composeRule.onNodeWithTag("evaluation-catalog").performScrollToNode(hasText(template.name))
        composeRule.onNodeWithTag("evaluation-template-9504").assertIsDisplayed().performClick()
        composeRule
            .onNodeWithTag("evaluation-option-a")
            .assertIsNotSelected()
            .performClick()
            .assertIsSelected()
        composeRule
            .onNodeWithTag("evaluation-option-o")
            .assertIsNotSelected()
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag("evaluation-option-a").assertIsNotSelected()
    }

    @Test
    fun rehabDestinationWaitsForExplicitDemoPlaybackAndKeepsRecordingLockedUntilCompletion() {
        var playbackCalls = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    visibleDestinations = TopLevelDestination.entries,
                    rehabUiState = RehabUiState(),
                    onRehabPlayback = { playbackCalls++ },
                )
            }
        }
        composeRule.onAllNodes(hasText("康复") and hasClickAction())[0].performClick()
        composeRule.onNodeWithTag("rehab-motion-viewer").assertIsDisplayed()
        composeRule.onNodeWithText("开始录音").assertIsNotEnabled()
        assertEquals(0, playbackCalls)
        composeRule.onNodeWithText("播放标准示范").performClick()
        composeRule.runOnIdle { assertEquals(1, playbackCalls) }
    }

    @Test
    fun rehabExpandedLayoutShowsSixOrderedVowelsAndSideBySideMedia() {
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(visibleDestinations = TopLevelDestination.entries, rehabUiState = RehabUiState())
            }
        }
        composeRule.onAllNodes(hasText("康复") and hasClickAction())[0].performClick()
        val viewer = composeRule.onNodeWithTag("rehab-motion-viewer").fetchSemanticsNode().boundsInRoot
        val record = composeRule.onNodeWithTag("rehab-record-action").fetchSemanticsNode().boundsInRoot
        assertTrue("Motion viewer must be above the recording action", viewer.bottom <= record.top)
        listOf("a", "o", "e", "i", "u", "v").forEach { code ->
            composeRule.onNodeWithTag("rehab-vowel-$code").assertIsDisplayed()
        }
        composeRule.onNodeWithText("回看本次录音").assertIsNotEnabled()
    }

    @Test
    fun rehabCompactLayoutStacksMediaWithoutOverlap() {
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(760.dp)) {
                    YuanyinMainShell(visibleDestinations = TopLevelDestination.entries, rehabUiState = RehabUiState())
                }
            }
        }
        composeRule.onAllNodes(hasText("康复") and hasClickAction())[0].performClick()
        val viewer = composeRule.onNodeWithTag("rehab-motion-viewer").fetchSemanticsNode().boundsInRoot
        val record = composeRule.onNodeWithTag("rehab-record-action").fetchSemanticsNode().boundsInRoot
        assertTrue("Compact viewer remains usable", viewer.width > 0f && viewer.height > 0f)
        assertTrue("Viewer must not overlap recording controls", viewer.bottom <= record.top)
        composeRule.onNodeWithText("开始录音").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun leavingRehabInvokesCleanupOnce() {
        var leaveCalls = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    visibleDestinations = TopLevelDestination.entries,
                    rehabUiState = RehabUiState(),
                    onRehabLeave = { leaveCalls += 1 },
                )
            }
        }

        composeRule.onAllNodes(hasText("康复") and hasClickAction())[0].performClick()
        composeRule.onAllNodes(hasText("课程") and hasClickAction())[0].performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { leaveCalls == 1 }
        composeRule.runOnIdle { assertEquals(1, leaveCalls) }
    }

    private fun captureSystemEvidence(fileName: String) {
        val evidenceFile =
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                fileName,
            )
        FileOutputStream(evidenceFile).use { stream ->
            InstrumentationRegistry
                .getInstrumentation()
                .uiAutomation
                .takeScreenshot()
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    private fun isAnyVideoPlaying(): Boolean {
        var isPlaying = false
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            isPlaying = hasPlayingVideo(composeRule.activity.window.decorView)
        }
        return isPlaying
    }

    private fun hasPlayingVideo(view: View): Boolean =
        when (view) {
            is PlayerView -> view.player?.isPlaying == true
            is ViewGroup -> (0 until view.childCount).any { hasPlayingVideo(view.getChildAt(it)) }
            else -> false
        }

    @Test
    fun topLevelNavigationUsesBottomBarAtEveryWindowSize() {
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell()
            }
        }

        val labels = listOf("训练", "课程", "资讯", "我的")
        composeRule.onNodeWithContentDescription("康复").assertDoesNotExist()
        val rootBounds = composeRule.onRoot(useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val items =
            labels.map { label ->
                composeRule.onAllNodes(hasText(label) and hasClickAction())[0]
            }
        val itemBounds = items.map { it.fetchSemanticsNode().boundsInRoot }
        val itemCenterY = itemBounds.first().center.y
        assertTrue(
            "Top-level destinations must share one bottom navigation row",
            itemBounds.all { it.center.y == itemCenterY },
        )
        assertTrue(
            "Bottom navigation destinations must preserve their horizontal order",
            itemBounds.zipWithNext().all { (left, right) -> left.center.x < right.center.x },
        )
        assertTrue(
            "Bottom navigation must stay near the window bottom",
            itemBounds.first().top >= rootBounds.top + rootBounds.height * 0.75f,
        )
        assertTrue(
            "Bottom navigation must remain inside the root bottom edge",
            rootBounds.bottom - itemBounds.last().bottom < rootBounds.height * 0.12f,
        )
        val contentBounds = composeRule.onNodeWithText("暂无训练计划").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Destination content must not overlap the bottom navigation",
            contentBounds.bottom <= itemBounds.first().top,
        )

        labels.zip(items).forEach { (label, item) ->
            composeRule.onNodeWithContentDescription(label).assertIsDisplayed()
            item.performClick().assertIsSelected()
        }

        val evidenceFile =
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                "p3.8-navigation-bottom-tablet.png",
            )
        FileOutputStream(evidenceFile).use { stream ->
            composeRule
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    @Test
    fun trainingCourseAndQuestionHideTopLevelNavigationUntilCourseListReturns() {
        val course =
            TrainingCourse(
                id = 1,
                templateId = 6,
                title = "1.【b、p】基础训练",
                imageUrl = "http://10.10.16.135/course.png",
                learnedStageCount = 1,
                totalStageCount = 2,
            )
        val stage =
            TrainingStage(
                id = 17,
                title = "听觉分辨",
                learnedTimes = 1,
                isUnlocked = true,
                totalParts = 2,
                template = StageTemplate.AuditoryDiscrimination,
                lastCompletedAt = "",
            )
        val stageState = mutableStateOf(TrainingStageUiState())
        val questionState = mutableStateOf(TrainingQuestionUiState())
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    trainingCourseState = TrainingCourseUiState(hasLoaded = true, courses = listOf(course)),
                    trainingStageState = stageState.value,
                    trainingQuestionState = questionState.value,
                    onTrainingCourseClick = {
                        stageState.value =
                            TrainingStageUiState(
                                course = it,
                                catalog =
                                    TrainingStageCatalog(
                                        "f9499c90-038f-4ee3-8567-407393234006",
                                        listOf(stage),
                                    ),
                            )
                    },
                    onTrainingCourseBack = { stageState.value = TrainingStageUiState() },
                    onTrainingStageClick = {
                        questionState.value =
                            TrainingQuestionUiState(
                                course = course,
                                stage = it,
                                requestedPage = 1,
                                isLoading = true,
                            )
                    },
                    onTrainingQuestionBack = { questionState.value = TrainingQuestionUiState() },
                )
            }
        }

        val destinations = listOf("训练", "课程", "资讯", "我的")
        destinations.forEach { composeRule.onNodeWithContentDescription(it).assertIsDisplayed() }

        composeRule.onNodeWithTag("training-course-card-1").performClick()
        composeRule.onNodeWithTag("training-stage-row-17").assertIsDisplayed()
        destinations.forEach { composeRule.onNodeWithContentDescription(it).assertDoesNotExist() }

        composeRule.onNodeWithTag("training-stage-row-17").performClick()
        composeRule.onNodeWithContentDescription("返回训练阶段").assertIsDisplayed()
        destinations.forEach { composeRule.onNodeWithContentDescription(it).assertDoesNotExist() }

        composeRule.onNodeWithContentDescription("返回训练阶段").performClick()
        composeRule.onNodeWithContentDescription("返回训练课程").assertIsDisplayed()
        destinations.forEach { composeRule.onNodeWithContentDescription(it).assertDoesNotExist() }

        composeRule.onNodeWithContentDescription("返回训练课程").performClick()
        composeRule.onNodeWithTag("training-course-card-1").assertIsDisplayed()
        destinations.forEach { composeRule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    @Test
    fun showsBackendAccountModeInProfileInsteadOfTheGlobalHeader() {
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    userMode = UserMode.Child,
                    profileUiState = ProfileUiState(userId = "1001", profile = sampleProfile()),
                )
            }
        }
        composeRule.onNodeWithText("儿童版").assertDoesNotExist()
        composeRule.onAllNodes(hasText("我的") and hasClickAction())[0].performClick()
        composeRule.onNodeWithText("儿童模式").assertIsDisplayed()

        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    userMode = UserMode.Elder,
                    profileUiState = ProfileUiState(userId = "1001", profile = sampleProfile()),
                )
            }
        }
        composeRule.onNodeWithText("老人版").assertDoesNotExist()
        composeRule.onAllNodes(hasText("我的") and hasClickAction())[0].performClick()
        composeRule.onNodeWithText("老人模式").assertIsDisplayed()
    }

    @Test
    fun changesTheClientModeFromTheProfileSummaryAfterConfirmation() {
        var selectedMode: UserMode? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                ProfileHomeScreen(
                    uiState = ProfileUiState(userId = "1001", profile = sampleProfile()),
                    userMode = UserMode.Child,
                    onRetry = {},
                    onProfileClick = {},
                    onLearningHistoryClick = {},
                    onEvaluationHistoryClick = {},
                    onSettingsClick = {},
                    onUserModeChange = { selectedMode = it },
                    onLogout = {},
                    isSigningOut = false,
                )
            }
        }

        composeRule.onNodeWithText("儿童模式").performClick()
        composeRule.onNodeWithText("切换使用模式").assertIsDisplayed()
        composeRule.onNodeWithText("老人模式").performClick()
        composeRule.onNodeWithText("确认切换").performClick()

        assertEquals(UserMode.Elder, selectedMode)
    }

    @Test
    fun showsPasswordLoginAndTheRestoredRegistrationEntry() {
        showLoginScreen()

        composeRule.onNodeWithText("言语康复专家").assertIsDisplayed()
        composeRule.onNodeWithText("账号密码登录").assertIsDisplayed()
        composeRule.onNodeWithText("请输入手机号码").assertIsDisplayed()
        composeRule.onNodeWithText("请输入密码").assertIsDisplayed()
        composeRule.onNodeWithText("记住密码").assertIsDisplayed()
        composeRule.onNodeWithText("手机号码快速登录").assertDoesNotExist()
        composeRule.onNodeWithText("用户注册").assertIsDisplayed()
        composeRule.onNodeWithText("找回密码").assertDoesNotExist()
    }

    @Test
    fun centersAuthenticationTitleWithinTheWindow() {
        showLoginScreen()
        assertAuthenticationTitleCentered()
        captureSystemEvidence("p2-login-title-centered-tablet.png")

        showLoginScreen(
            LoginUiState(
                isRestoringSession = false,
                page = com.yuanyin.children.auth.ui.AuthPage.Registration,
            ),
        )
        composeRule.onNodeWithContentDescription("返回登录").assertIsDisplayed()
        assertAuthenticationTitleCentered()
    }

    @Test
    fun exposesAnExplicitRememberPasswordChoice() {
        var remembered: Boolean? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                LoginScreen(
                    uiState = LoginUiState(isRestoringSession = false),
                    onPhoneNumberChange = {},
                    onPasswordChange = {},
                    onRememberPasswordChange = { remembered = it },
                    onTogglePasswordVisibility = {},
                    onSignIn = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("记住密码选项").assertIsDisplayed().performClick()
        assertEquals(true, remembered)
    }

    @Test
    fun showsTheLegacyRegistrationFormAndDevelopmentCodeState() {
        var codeRequests = 0
        var registrations = 0
        var directLoginClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                LoginScreen(
                    uiState =
                        LoginUiState(
                            isRestoringSession = false,
                            page = com.yuanyin.children.auth.ui.AuthPage.Registration,
                            registration =
                                com.yuanyin.children.auth.ui.RegistrationUiState(
                                    phoneNumber = "13800138000",
                                    verificationCode = "123456",
                                    password = "abc123",
                                    confirmation = "abc123",
                                    message = com.yuanyin.children.auth.ui.RegistrationMessage.CodeReady,
                                ),
                        ),
                    onPhoneNumberChange = {},
                    onPasswordChange = {},
                    onTogglePasswordVisibility = {},
                    onSignIn = {},
                    onShowSignIn = { directLoginClicks += 1 },
                    onRequestRegistrationCode = { codeRequests += 1 },
                    onRegister = { registrations += 1 },
                )
            }
        }

        composeRule.onNodeWithText("请输入手机号").assertIsDisplayed()
        composeRule.onNodeWithText("短信验证码").assertIsDisplayed()
        composeRule.onNodeWithText("请输入密码（6-16位字符）").assertIsDisplayed()
        composeRule.onNodeWithText("请再次输入确认密码").assertIsDisplayed()
        composeRule.onNodeWithText("儿童").assertIsDisplayed()
        composeRule.onNodeWithText("老人").assertIsDisplayed()
        composeRule.onNodeWithText("验证码已生成，请输入 123456。").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("获取验证码").performClick()
        composeRule.onAllNodes(hasText("注册") and hasClickAction())[0].performScrollTo().performClick()
        composeRule.onNodeWithText("直接登录").performScrollTo().performClick()

        assertEquals(1, codeRequests)
        assertEquals(1, registrations)
        assertEquals(1, directLoginClicks)
    }

    @Test
    fun displaysTheCurrentWidgetAgreementAsNativeText() {
        var dismissals = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                LoginScreen(
                    uiState =
                        LoginUiState(
                            isRestoringSession = false,
                            page = com.yuanyin.children.auth.ui.AuthPage.Registration,
                            isAgreementVisible = true,
                        ),
                    onPhoneNumberChange = {},
                    onPasswordChange = {},
                    onTogglePasswordVisibility = {},
                    onSignIn = {},
                    onHideAgreement = { dismissals += 1 },
                )
            }
        }

        composeRule.onNodeWithText("缘音app用户注册协议", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("一、特别提示", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("关闭").performClick()
        assertEquals(1, dismissals)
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
    fun showsCourseSelectionAndDirectOrBatchPurchaseControls() {
        var selectedCourseId: Int? = null
        var toggledCourseId: Int? = null
        val purchaseRequests = mutableListOf<List<Int>>()
        composeRule.activity.setContent {
            YuanyinTheme {
                CourseListScreen(
                    uiState =
                        CourseListUiState(
                            hasLoaded = true,
                            courses = listOf(CourseSummary(2001, "测试课程", "", 0.0, 3)),
                        ),
                    purchaseUiState = CoursePurchaseUiState(selectedCourseIds = setOf(2001)),
                    onRetry = {},
                    onCourseClick = { selectedCourseId = it },
                    onToggleCourseSelection = { toggledCourseId = it },
                    onSelectAll = {},
                    onRequestPurchase = purchaseRequests::add,
                )
            }
        }

        composeRule.onNodeWithText("敬请期待").assertDoesNotExist()
        composeRule.onNodeWithText("找课程").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("刷新课程").assertDoesNotExist()
        composeRule.onNodeWithText("测试课程").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("￥0").assertIsDisplayed()
        composeRule.onNodeWithText("专题数：3").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("选择测试课程").performClick()
        composeRule.onNodeWithText("直接购买").performClick()
        composeRule.onNodeWithText("全选").assertIsDisplayed()
        composeRule.onNodeWithText("购买").performClick()
        assertEquals(2001, selectedCourseId)
        assertEquals(2001, toggledCourseId)
        assertEquals(listOf(listOf(2001), listOf(2001)), purchaseRequests)
    }

    @Test
    fun showsCourseDetailWithDirectPurchaseAndBack() {
        var backClicks = 0
        var purchasedCourseId: Int? = null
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
                    onRequestPurchase = { purchasedCourseId = it.single() },
                )
            }
        }

        composeRule.onNodeWithText("课程详情").assertIsDisplayed()
        composeRule.onNodeWithText("测试课程").assertIsDisplayed()
        composeRule.onNodeWithText("课程介绍内容").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("课程训练内容").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("￥12").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("直接购买").performScrollTo().performClick()
        assertEquals(2001, purchasedCourseId)
        composeRule.onNodeWithContentDescription("返回").performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun confirmsFreeCoursePurchaseWithoutPresentingRealPayment() {
        var confirmClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                CourseListScreen(
                    uiState =
                        CourseListUiState(
                            hasLoaded = true,
                            courses = listOf(CourseSummary(2001, "测试课程", "", 12.0, 3)),
                        ),
                    purchaseUiState = CoursePurchaseUiState(confirmationCourseIds = listOf(2001)),
                    onRetry = {},
                    onCourseClick = {},
                    onConfirmPurchase = { confirmClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("确认购买").assertIsDisplayed()
        composeRule.onNodeWithText("当前为免费领取，不会产生扣款。", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("微信支付").assertDoesNotExist()
        composeRule.onNodeWithText("支付宝支付").assertDoesNotExist()
        composeRule.onNodeWithText("确认领取").performClick()
        assertEquals(1, confirmClicks)

        composeRule.activity.setContent {
            YuanyinTheme {
                CourseListScreen(
                    uiState = CourseListUiState(hasLoaded = true),
                    purchaseUiState = CoursePurchaseUiState(message = CoursePurchaseMessage.Success),
                    onRetry = {},
                    onCourseClick = {},
                )
            }
        }
        composeRule.onNodeWithText("购买成功").assertIsDisplayed()
        composeRule.onNodeWithText("课程已加入“我的课程”，可以前往训练页面开始学习。").assertIsDisplayed()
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
    fun singleNewsUsesViewportWithoutPermanentRefreshAction() {
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(320.dp).testTag("news-test-viewport")) {
                    NewsListScreen(
                        uiState =
                            NewsListUiState(
                                hasLoaded = true,
                                news = listOf(NewsSummary(7, "测试资讯", "资讯摘要", "2024-01-01", "")),
                            ),
                        onRetry = {},
                        onNewsClick = {},
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("刷新资讯").assertDoesNotExist()
        val scrollNode = composeRule.onNode(hasScrollAction())
        val scrollRange =
            scrollNode
                .fetchSemanticsNode()
                .config[SemanticsProperties.VerticalScrollAxisRange]
        assertEquals(0f, scrollRange.maxValue(), 0.01f)

        val titleTopBefore =
            composeRule
                .onNodeWithText("测试资讯", substring = true)
                .fetchSemanticsNode()
                .boundsInRoot.top
        scrollNode.performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        val titleTopAfter =
            composeRule
                .onNodeWithText("测试资讯", substring = true)
                .fetchSemanticsNode()
                .boundsInRoot.top
        val viewportBottom =
            composeRule
                .onNodeWithTag("news-test-viewport")
                .fetchSemanticsNode()
                .boundsInRoot.bottom
        val summaryBottom =
            composeRule
                .onNodeWithText("资讯摘要")
                .fetchSemanticsNode()
                .boundsInRoot.bottom

        assertEquals(titleTopBefore, titleTopAfter, 0.5f)
        assertTrue("Single news summary must stay above the viewport bottom", summaryBottom <= viewportBottom)
    }

    @Test
    fun pullingNewsListRefreshesOnceAndBlocksWhileRefreshing() {
        var refreshes = 0
        val isRefreshing = mutableStateOf(false)
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(640.dp)) {
                    NewsListScreen(
                        uiState =
                            NewsListUiState(
                                hasLoaded = true,
                                isLoading = isRefreshing.value,
                                news = listOf(NewsSummary(7, "测试资讯", "资讯摘要", "2024-01-01", "")),
                            ),
                        onRetry = {
                            refreshes += 1
                            isRefreshing.value = true
                        },
                        onNewsClick = {},
                    )
                }
            }
        }

        val scrollNode = composeRule.onNode(hasScrollAction())
        scrollNode.performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        assertEquals(1, refreshes)

        scrollNode.performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun multipleNewsItemsRemainScrollable() {
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(320.dp)) {
                    NewsListScreen(
                        uiState =
                            NewsListUiState(
                                hasLoaded = true,
                                news =
                                    listOf(
                                        NewsSummary(7, "资讯一", "摘要一", "2024-01-01", ""),
                                        NewsSummary(8, "资讯二", "摘要二", "2024-01-02", ""),
                                    ),
                            ),
                        onRetry = {},
                        onNewsClick = {},
                    )
                }
            }
        }

        val scrollRange =
            composeRule
                .onNode(hasScrollAction())
                .fetchSemanticsNode()
                .config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue("Multiple news cards must remain scrollable", scrollRange.maxValue() > 0f)
    }

    @Test
    fun showsNewsDetailImagesQrCodeAndHelp() {
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(640.dp)) {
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
        }

        composeRule.onNodeWithText("资讯详情").assertIsDisplayed()
        composeRule.onNodeWithText("测试资讯").assertIsDisplayed()
        composeRule.onNodeWithText("资讯正文").assertIsDisplayed()
        composeRule.onNodeWithText("图片说明").performScrollTo().assertIsDisplayed()
        composeRule
            .onNode(hasScrollAction())
            .performScrollToNode(hasContentDescription("缘音种声二维码"))
        composeRule.onNodeWithContentDescription("缘音种声二维码").assertIsDisplayed()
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

    @Test
    fun showsWidgetStyleProfileAndReadOnlyEntries() {
        var profileClicks = 0
        var learningClicks = 0
        var evaluationClicks = 0
        var settingsClicks = 0
        var logoutClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(640.dp)) {
                    ProfileHomeScreen(
                        uiState = ProfileUiState(userId = "1001", profile = sampleProfile()),
                        userMode = UserMode.Child,
                        onRetry = {},
                        onProfileClick = { profileClicks += 1 },
                        onLearningHistoryClick = { learningClicks += 1 },
                        onEvaluationHistoryClick = { evaluationClicks += 1 },
                        onSettingsClick = { settingsClicks += 1 },
                        onLogout = { logoutClicks += 1 },
                        isSigningOut = false,
                    )
                }
            }
        }

        composeRule.onNodeWithText("测试儿童").assertIsDisplayed()
        composeRule.onNodeWithText("儿童模式").assertIsDisplayed()
        composeRule.onNodeWithText("广东-深圳  2018-06-01  男").assertIsDisplayed()
        composeRule.onNodeWithTag("profile-summary").performClick()
        listOf("个人资料", "学习记录", "评估记录", "设置").forEach { label ->
            composeRule.onNodeWithTag("profile-action-$label").performScrollTo().performClick()
        }
        composeRule.onNodeWithTag("profile-logout").performScrollTo().performClick()
        composeRule.onNodeWithText("账户管理").assertDoesNotExist()
        composeRule.onNodeWithText("修改密码").assertDoesNotExist()
        assertEquals(2, profileClicks)
        assertEquals(1, learningClicks)
        assertEquals(1, evaluationClicks)
        assertEquals(1, settingsClicks)
        assertEquals(1, logoutClicks)
    }

    @Test
    fun profileDashboardStacksSummaryActionsAndLogoutAtCompactWidth() {
        showProfileDashboard(width = 388.dp)

        assertStackedProfileDashboard()
        assertProfileActionGrid()
    }

    @Test
    fun profileDashboardStacksSummaryActionsAndLogoutAtMediumWidth() {
        showProfileDashboard(width = 720.dp)

        assertStackedProfileDashboard()
        assertProfileActionGrid()
    }

    @Test
    fun profileDashboardUsesSupportingPaneAtExpandedWidth() {
        showProfileDashboard(width = 960.dp)
        composeRule.waitForIdle()

        val density = composeRule.activity.resources.displayMetrics.density
        val viewport = composeRule.onNodeWithTag("profile-test-viewport").fetchSemanticsNode().boundsInRoot
        val summary = composeRule.onNodeWithTag("profile-summary").fetchSemanticsNode().boundsInRoot
        val actions = composeRule.onNodeWithTag("profile-actions").fetchSemanticsNode().boundsInRoot
        val logout = composeRule.onNodeWithTag("profile-logout").fetchSemanticsNode().boundsInRoot

        assertTrue("Expanded profile summary must be left of the action grid", summary.right <= actions.left)
        assertTrue("Expanded logout must remain below the profile summary", logout.top >= summary.bottom)
        assertTrue("Expanded logout must remain inside the supporting pane", logout.right <= actions.left)
        assertTrue(
            "Expanded profile actions must fill the available height",
            viewport.bottom - actions.bottom <= 25f * density,
        )
        assertTrue(
            "Expanded profile logout must anchor to the content bottom",
            viewport.bottom - logout.bottom <= 25f * density,
        )
        assertTrue("Expanded profile summary must grow with the viewport", summary.height >= 400f * density)
        assertProfileActionGrid()
    }

    @Test
    fun profileDashboardBoundsLongTextAndDisablesSigningOutAction() {
        val longProfile =
            sampleProfile().copy(
                name = "很长的合成测试儿童昵称用于验证平板和手机文字不会越界",
                province = "广东省-深圳市-南山区-用于验证超长地域字段",
            )
        showProfileDashboard(
            width = 388.dp,
            profile = longProfile,
            isSigningOut = true,
        )

        val summary = composeRule.onNodeWithTag("profile-summary").fetchSemanticsNode().boundsInRoot
        val name = composeRule.onNodeWithText(longProfile.name).fetchSemanticsNode().boundsInRoot
        val details =
            composeRule
                .onNodeWithText("${longProfile.province}  ${longProfile.birthday}  ${longProfile.sex}")
                .fetchSemanticsNode()
                .boundsInRoot

        assertTrue(
            "Long nickname must remain inside the profile summary",
            name.left >= summary.left && name.right <= summary.right,
        )
        assertTrue(
            "Long profile details must remain inside the profile summary",
            details.left >= summary.left && details.right <= summary.right,
        )
        composeRule.onNodeWithContentDescription("头像").assertIsDisplayed()
        composeRule.onNodeWithTag("profile-logout").assertIsNotEnabled()
        composeRule.onNodeWithText("退出登录").assertDoesNotExist()
    }

    @Test
    fun showsEditableProfileFieldsAndBack() {
        var backClicks = 0
        var avatarClicks = 0
        var nicknameClicks = 0
        var sexClicks = 0
        var burdenClicks = 0
        var birthdayClicks = 0
        var provinceClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(760.dp)) {
                    ProfileDetailScreen(
                        uiState = ProfileUiState(userId = "1001", profile = sampleProfile()),
                        onBack = { backClicks += 1 },
                        onRetry = {},
                        onAvatarClick = { avatarClicks += 1 },
                        onNicknameClick = { nicknameClicks += 1 },
                        onSexClick = { sexClicks += 1 },
                        onBurdenTypeClick = { burdenClicks += 1 },
                        onBirthdayClick = { birthdayClicks += 1 },
                        onProvinceClick = { provinceClicks += 1 },
                    )
                }
            }
        }

        composeRule.onNodeWithText("个人资料").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("头像").performClick()
        composeRule
            .onNodeWithText("昵称")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("测试儿童").performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithText("病种")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("发音障碍").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("保存").assertDoesNotExist()
        listOf("性别", "生日", "地域").forEach { label ->
            composeRule.onNodeWithText(label, useUnmergedTree = true).performScrollTo().performClick()
        }
        composeRule.onNodeWithContentDescription("返回").performClick()
        assertEquals(1, backClicks)
        assertEquals(1, avatarClicks)
        assertEquals(1, nicknameClicks)
        assertEquals(1, sexClicks)
        assertEquals(1, burdenClicks)
        assertEquals(1, birthdayClicks)
        assertEquals(1, provinceClicks)
    }

    @Test
    fun showsUnsetLegacyProfileWithDefaultAvatarAndCompletionEntries() {
        val emptyProfile =
            UserProfile(
                id = 1001,
                name = "",
                phoneNumber = "",
                avatarUrl = "",
                sex = "",
                province = "",
                birthday = "",
                burdenType = "",
            )
        composeRule.activity.setContent {
            YuanyinTheme {
                ProfileHomeScreen(
                    uiState = ProfileUiState(userId = "1001", profile = emptyProfile),
                    onRetry = {},
                    onProfileClick = {},
                    onLearningHistoryClick = {},
                    onEvaluationHistoryClick = {},
                    onSettingsClick = {},
                    onLogout = {},
                    isSigningOut = false,
                )
            }
        }
        composeRule.onNodeWithText("未设置").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("头像").assertIsDisplayed()

        var completionClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(388.dp).height(640.dp)) {
                    ProfileDetailScreen(
                        uiState = ProfileUiState(userId = "1001", profile = emptyProfile),
                        onBack = {},
                        onRetry = {},
                        onNicknameClick = { completionClicks += 1 },
                        onSexClick = { completionClicks += 1 },
                        onBurdenTypeClick = { completionClicks += 1 },
                        onBirthdayClick = { completionClicks += 1 },
                        onProvinceClick = { completionClicks += 1 },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("未设置").assertCountEquals(5)
        listOf("昵称", "病种", "性别").forEach { label ->
            composeRule.onNodeWithText(label, useUnmergedTree = true).performScrollTo().performClick()
        }
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        listOf("生日", "地域").forEach { label ->
            composeRule.onNodeWithText(label, useUnmergedTree = true).performScrollTo().performClick()
        }
        assertEquals(5, completionClicks)
        captureRootEvidence("p3.7-empty-profile-tablet.png")
    }

    @Test
    fun avatarCropScreenProducesBoundedCrop() {
        val source = File(composeRule.activity.cacheDir, "avatar-ui-test.jpg")
        Bitmap.createBitmap(800, 400, Bitmap.Config.ARGB_8888).also { bitmap ->
            bitmap.eraseColor(Color.CYAN)
            source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
        }
        var savedCrop: AvatarCrop? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                AvatarEditScreen(
                    currentAvatarUrl = "",
                    draftUiState = AvatarDraftUiState(draft = AvatarDraft(source.absolutePath, 800, 400)),
                    editUiState = ProfileEditUiState(),
                    onBack = {},
                    onImageSelected = {},
                    onSave = { savedCrop = it },
                    onSaved = {},
                )
            }
        }

        composeRule.onNodeWithText("设置头像").assertIsDisplayed()
        composeRule.onNodeWithText("重新选择").assertIsDisplayed()
        composeRule.onNodeWithText("保存").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(0.5f, savedCrop?.centerX)
        assertEquals(0.5f, savedCrop?.centerY)
        assertEquals(1f, savedCrop?.visibleFraction)
        source.delete()
    }

    @Test
    fun showsReadOnlyLearningAndEvaluationRowsWithoutP7Actions() {
        composeRule.activity.setContent {
            YuanyinTheme {
                LearningHistoryScreen(
                    uiState =
                        LearningHistoryUiState(
                            "1001",
                            hasLoaded = true,
                            items = listOf(LearningHistoryItem(2001, "发音课程", 4, "2024-01-01", 3)),
                        ),
                    onBack = {},
                    onRetry = {},
                )
            }
        }
        composeRule.onNodeWithText("学习记录").assertIsDisplayed()
        composeRule.onNodeWithText("发音课程").assertIsDisplayed()
        composeRule.onNodeWithText("已学习3次").assertIsDisplayed()
        composeRule.onAllNodes(hasText("发音课程") and hasClickAction()).assertCountEquals(0)

        composeRule.activity.setContent {
            YuanyinTheme {
                EvaluationHistoryScreen(
                    uiState =
                        EvaluationHistoryUiState(
                            "1001",
                            hasLoaded = true,
                            items = listOf(EvaluationHistoryItem("eval-1", 4, "发音评估", "2024-01-02", 92.5)),
                        ),
                    onBack = {},
                    onRetry = {},
                )
            }
        }
        composeRule.onNodeWithText("评估记录").assertIsDisplayed()
        composeRule.onNodeWithText("发音评估").assertIsDisplayed()
        composeRule.onNodeWithText("92.5分").assertIsDisplayed()
        composeRule.onAllNodes(hasText("发音评估") and hasClickAction()).assertCountEquals(0)
        composeRule.onNodeWithText("查看结果").assertDoesNotExist()
    }

    @Test
    fun showsUnifiedHistoryEmptyAndRetryStates() {
        composeRule.activity.setContent {
            YuanyinTheme {
                LearningHistoryScreen(
                    uiState = LearningHistoryUiState("1001", hasLoaded = true),
                    onBack = {},
                    onRetry = {},
                )
            }
        }
        composeRule.onNodeWithText("没有记录项").assertIsDisplayed()

        var retryClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                EvaluationHistoryScreen(
                    uiState =
                        EvaluationHistoryUiState(
                            "1001",
                            hasLoaded = true,
                            message = HistoryMessage.Offline,
                        ),
                    onBack = {},
                    onRetry = { retryClicks += 1 },
                )
            }
        }
        composeRule.onNodeWithText("网络不可用，请确认设备已连接缘音内网。").assertIsDisplayed()
        composeRule.onNodeWithText("重试").performClick()
        assertEquals(1, retryClicks)
    }

    @Test
    fun expandedCourseBrowserStartsWithOnlyTheFullWidthList() {
        var selectedCourseId: Int? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                ExpandedCourseBrowser(
                    listUiState =
                        CourseListUiState(
                            hasLoaded = true,
                            courses = listOf(CourseSummary(2001, "待选课程", "", 0.0, 3)),
                        ),
                    detailUiState = null,
                    onListRetry = {},
                    onCourseClick = { selectedCourseId = it },
                    onDetailRetry = {},
                    onCloseDetail = {},
                )
            }
        }

        composeRule.onNodeWithText("找课程").assertDoesNotExist()
        composeRule.onNodeWithText("课程详情").assertDoesNotExist()
        composeRule.onNodeWithText("待选课程").performClick()
        assertEquals(2001, selectedCourseId)
    }

    @Test
    fun expandedCourseBrowserShowsOnlyFullWidthDetail() {
        var closeClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                ExpandedCourseBrowser(
                    listUiState =
                        CourseListUiState(
                            hasLoaded = true,
                            courses = listOf(CourseSummary(2001, "双栏课程", "", 0.0, 3)),
                        ),
                    detailUiState =
                        CourseDetailUiState(
                            courseId = 2001,
                            course = CourseDetail(2001, "双栏课程", "", "课程介绍", "课程内容", 0.0, "2024"),
                        ),
                    onListRetry = {},
                    onCourseClick = {},
                    onDetailRetry = {},
                    onCloseDetail = { closeClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("找课程").assertDoesNotExist()
        composeRule.onNodeWithText("课程详情").assertIsDisplayed()
        composeRule.onAllNodesWithText("双栏课程").assertCountEquals(1)
        composeRule.onNodeWithText("专题数：3").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("返回").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("关闭课程详情").performClick()
        assertEquals(1, closeClicks)
    }

    @Test
    fun expandedNewsBrowserStartsWithOnlyTheFullWidthList() {
        var selectedNewsId: Int? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                ExpandedNewsBrowser(
                    listUiState =
                        NewsListUiState(
                            hasLoaded = true,
                            news = listOf(NewsSummary(7, "待选资讯", "摘要", "2024", "")),
                        ),
                    detailUiState = null,
                    onListRetry = {},
                    onNewsClick = { selectedNewsId = it },
                    onDetailRetry = {},
                    onCloseDetail = {},
                )
            }
        }

        composeRule.onNodeWithText("待选资讯", substring = true).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("资讯详情").assertDoesNotExist()
        assertEquals(7, selectedNewsId)
    }

    @Test
    fun expandedNewsBrowserShowsOnlyFullWidthDetailAndHelp() {
        var closeClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                ExpandedNewsBrowser(
                    listUiState =
                        NewsListUiState(
                            hasLoaded = true,
                            news = listOf(NewsSummary(7, "双栏资讯", "摘要", "2024", "")),
                        ),
                    detailUiState =
                        NewsDetailUiState(
                            newsId = 7,
                            news = NewsDetail(7, "双栏资讯", "正文", "2024", emptyList()),
                        ),
                    onListRetry = {},
                    onNewsClick = {},
                    onDetailRetry = {},
                    onCloseDetail = { closeClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("资讯详情").assertIsDisplayed()
        composeRule.onAllNodesWithText("双栏资讯", substring = true).assertCountEquals(1)
        composeRule.onNodeWithContentDescription("帮助").performClick()
        composeRule.onNodeWithText("联系人：张嘉玲").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回").assertDoesNotExist()
        composeRule.onNodeWithText("关闭").performClick()
        composeRule.onNodeWithContentDescription("关闭资讯详情").performClick()
        assertEquals(1, closeClicks)
    }

    @Test
    fun expandedMainShellRequestsDetailsOnlyAfterExplicitSelection() {
        val widthDp =
            composeRule.activity.resources.displayMetrics.run {
                widthPixels / density
            }
        assumeTrue("Requires an Expanded list-detail window", widthDp >= YuanyinLayout.listDetailMinWidth.value)
        val courseRequests = mutableListOf<Int>()
        val newsRequests = mutableListOf<Int>()
        var courseRefreshes = 0
        var newsRefreshes = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                YuanyinMainShell(
                    courseListUiState =
                        CourseListUiState(
                            hasLoaded = true,
                            courses =
                                listOf(
                                    CourseSummary(2001, "课程一", "", 0.0, 1),
                                    CourseSummary(2002, "课程二", "", 0.0, 1),
                                    CourseSummary(2003, "课程三", "", 0.0, 1),
                                    CourseSummary(2004, "课程四", "", 0.0, 1),
                                ),
                        ),
                    courseDetailUiState = CourseDetailUiState(),
                    onCoursesRefresh = { courseRefreshes += 1 },
                    onExpandedCourseClick = courseRequests::add,
                    newsListUiState =
                        NewsListUiState(
                            hasLoaded = true,
                            news =
                                listOf(
                                    NewsSummary(7, "资讯一", "摘要", "2024", ""),
                                    NewsSummary(8, "资讯二", "摘要", "2024", ""),
                                ),
                        ),
                    newsDetailUiState = NewsDetailUiState(),
                    onNewsRefresh = { newsRefreshes += 1 },
                    onExpandedNewsClick = newsRequests::add,
                    profileUiState = ProfileUiState(userId = "1001", profile = sampleProfile()),
                )
            }
        }

        composeRule.onAllNodes(hasText("课程") and hasClickAction())[0].performClick()
        composeRule.waitForIdle()
        assertEquals(emptyList<Int>(), courseRequests)
        composeRule.onNodeWithText("课程详情").assertDoesNotExist()
        val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val density = composeRule.activity.resources.displayMetrics.density
        val courseFourBounds = composeRule.onNodeWithText("课程四").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expanded course grid must reach the window edge",
            rootBounds.right - courseFourBounds.right <= 26f * density,
        )
        composeRule.onNodeWithText("敬请期待").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("刷新课程").assertDoesNotExist()
        captureRootEvidence("p3.6-course-list-tablet.png")
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        assertEquals(1, courseRefreshes)
        composeRule.onNodeWithText("课程一").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(2001), courseRequests)
        composeRule.onNodeWithText("课程详情").assertIsDisplayed()
        composeRule.onNodeWithText("课程二").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("关闭课程详情").performClick()
        composeRule.onNodeWithText("课程详情").assertDoesNotExist()
        composeRule.onNodeWithText("课程二").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(2001, 2002), courseRequests)
        composeRule.onNodeWithContentDescription("关闭课程详情").performClick()
        composeRule.onNodeWithText("课程详情").assertDoesNotExist()

        composeRule.onAllNodes(hasText("资讯") and hasClickAction())[0].performClick()
        composeRule.waitForIdle()
        assertEquals(emptyList<Int>(), newsRequests)
        composeRule.onNodeWithText("资讯详情").assertDoesNotExist()
        val newsBounds = composeRule.onNodeWithText("资讯一", substring = true).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expanded news card must reach the window edge",
            rootBounds.right - newsBounds.right <= 26f * density,
        )
        captureRootEvidence("p3.6-news-list-tablet.png")
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        assertEquals(1, newsRefreshes)
        composeRule.onNodeWithText("资讯一", substring = true).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(7), newsRequests)
        composeRule.onNodeWithText("资讯详情").assertIsDisplayed()
        composeRule.onNodeWithText("资讯二", substring = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("关闭资讯详情").performClick()
        composeRule.waitForIdle()
        composeRule
            .onNode(hasScrollAction())
            .performScrollToNode(hasText("资讯二", substring = true))
        composeRule.onNodeWithText("资讯二", substring = true).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(7, 8), newsRequests)
        composeRule.onNodeWithContentDescription("关闭资讯详情").performClick()
        composeRule.onNodeWithText("资讯详情").assertDoesNotExist()

        composeRule.onAllNodes(hasText("我的") and hasClickAction())[0].performClick()
        composeRule.waitForIdle()
        val profileActions = composeRule.onNodeWithTag("profile-actions").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expanded profile actions must reach the window edge",
            rootBounds.right - profileActions.right <= 25f * density,
        )
    }

    @Test
    fun editsNicknameWithValidationAndExplicitActions() {
        var savedNickname: String? = null
        var cancelClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                NicknameEditScreen(
                    initialValue = "旧昵称",
                    editUiState = ProfileEditUiState(),
                    onBack = { cancelClicks += 1 },
                    onSave = { savedNickname = it },
                    onSaved = {},
                )
            }
        }

        composeRule.onNodeWithText("旧昵称").performTextClearance()
        composeRule.onNodeWithText("请输入昵称").performTextInput("新昵称")
        composeRule.onNodeWithText("确认").performClick()
        assertEquals("新昵称", savedNickname)
        composeRule.onNodeWithText("取消").performClick()
        assertEquals(1, cancelClicks)

        composeRule.activity.setContent {
            YuanyinTheme {
                NicknameEditScreen(
                    initialValue = "",
                    editUiState = ProfileEditUiState(message = ProfileEditMessage.InvalidInput),
                    onBack = {},
                    onSave = {},
                    onSaved = {},
                )
            }
        }
        composeRule.onNodeWithText("昵称应为1-50个字符。").assertIsDisplayed()
    }

    @Test
    fun editsSexAndBurdenTypeUsingWidgetChoices() {
        var savedSex: String? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                SexEditScreen(
                    initialValue = "男",
                    editUiState = ProfileEditUiState(),
                    onBack = {},
                    onSave = { savedSex = it },
                    onSaved = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("女").performClick()
        composeRule.onNodeWithText("确认").performClick()
        assertEquals("f", savedSex)

        var savedBurdenType: String? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                BurdenTypeEditScreen(
                    initialValue = "无",
                    editUiState = ProfileEditUiState(),
                    onBack = {},
                    onSave = { savedBurdenType = it },
                    onSaved = {},
                )
            }
        }
        composeRule.onNodeWithText("功能性构音障碍").performClick()
        composeRule.onNodeWithText("确认").performClick()
        assertEquals("功能性构音障碍", savedBurdenType)
    }

    @Test
    fun editsBirthdayAndThreeLevelProvince() {
        var savedBirthday: String? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                BirthdayEditScreen(
                    initialValue = "2018-6-1",
                    editUiState = ProfileEditUiState(),
                    onBack = {},
                    onSave = { savedBirthday = it },
                    onSaved = {},
                )
            }
        }
        composeRule.onNodeWithText("2018-6-1").assertIsDisplayed()
        composeRule.onNodeWithText("确认").performClick()
        assertEquals("2018-6-1", savedBirthday)

        val regions =
            listOf(
                RegionNode(
                    "广东省",
                    listOf(
                        RegionNode("深圳市", listOf(RegionNode("南山区"), RegionNode("福田区"))),
                        RegionNode("广州市", listOf(RegionNode("天河区"))),
                    ),
                ),
                RegionNode("北京市", listOf(RegionNode("市辖区", listOf(RegionNode("东城区"))))),
            )
        var savedProvince: String? = null
        composeRule.activity.setContent {
            YuanyinTheme {
                ProvinceEditScreen(
                    initialValue = "广东省-深圳市-南山区",
                    regionUiState = RegionUiState(provinces = regions),
                    editUiState = ProfileEditUiState(),
                    onBack = {},
                    onRetry = {},
                    onSave = { savedProvince = it },
                    onSaved = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("广东省-深圳市-南山区").assertIsDisplayed()
        composeRule.onNodeWithText("福田区").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("确认").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("确认").performClick()
        assertEquals("广东省-深圳市-福田区", savedProvince)
    }

    @Test
    fun settingsRequireCacheConfirmationAndExcludeRemovedFeatures() {
        var wifiOnly: Boolean? = null
        var clearClicks = 0
        var aboutClicks = 0
        composeRule.activity.setContent {
            YuanyinTheme {
                SettingsScreen(
                    uiState = SettingsUiState(cacheSizeBytes = 1_572_864),
                    onBack = {},
                    onWifiOnlyChange = { wifiOnly = it },
                    onClearCache = { clearClicks += 1 },
                    onAbout = { aboutClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("仅Wi-Fi联网").performClick()
        assertEquals(true, wifiOnly)
        composeRule.onNodeWithText("1.50 M").assertIsDisplayed()
        composeRule.onNodeWithText("清除缓存").performClick()
        composeRule.onNodeWithText("确定清除已缓存的图片和临时文件？").assertIsDisplayed()
        composeRule.onNodeWithText("清除").performClick()
        composeRule.waitForIdle()
        assertEquals(1, clearClicks)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("关于").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("关于").assertIsDisplayed().performClick()
        assertEquals(1, aboutClicks)
        composeRule.onNodeWithText("消息推送").assertDoesNotExist()
        composeRule.onNodeWithText("软件升级").assertDoesNotExist()
        composeRule.onNodeWithText("退出应用").assertDoesNotExist()
        composeRule.onNodeWithText("修改密码").assertDoesNotExist()
    }

    @Test
    fun aboutUsesWidgetBrandAndCurrentVersion() {
        composeRule.activity.setContent {
            YuanyinTheme { AboutScreen(onBack = {}) }
        }
        composeRule.onNodeWithContentDescription("缘音").assertIsDisplayed()
        composeRule.onNodeWithText("版本 ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        composeRule.onNodeWithText("联系我们").assertIsDisplayed()
        composeRule.onNodeWithText("电话：0795-53481265").assertIsDisplayed()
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

    private fun assertAuthenticationTitleCentered() {
        composeRule.waitForIdle()
        val root = composeRule.onRoot(useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val title =
            composeRule
                .onNodeWithTag("auth-page-title", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
        assertEquals(root.center.x, title.center.x, 1f)
    }

    private fun showProfileDashboard(
        width: Dp,
        profile: UserProfile = sampleProfile(),
        isSigningOut: Boolean = false,
    ) {
        composeRule.activity.setContent {
            YuanyinTheme {
                Box(Modifier.width(width).height(720.dp).testTag("profile-test-viewport")) {
                    ProfileHomeScreen(
                        uiState = ProfileUiState(userId = profile.id.toString(), profile = profile),
                        onRetry = {},
                        onProfileClick = {},
                        onLearningHistoryClick = {},
                        onEvaluationHistoryClick = {},
                        onSettingsClick = {},
                        onLogout = {},
                        isSigningOut = isSigningOut,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun assertStackedProfileDashboard() {
        val summary = composeRule.onNodeWithTag("profile-summary").fetchSemanticsNode().boundsInRoot
        val actions = composeRule.onNodeWithTag("profile-actions").fetchSemanticsNode().boundsInRoot
        val logout = composeRule.onNodeWithTag("profile-logout").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Compact and medium profile summary must be above the action grid",
            summary.bottom <= actions.top,
        )
        assertTrue(
            "Compact and medium logout must be below the action grid",
            logout.top >= actions.bottom,
        )
    }

    private fun assertProfileActionGrid() {
        val density = composeRule.activity.resources.displayMetrics.density
        val personal = composeRule.onNodeWithTag("profile-action-个人资料").fetchSemanticsNode().boundsInRoot
        val learning = composeRule.onNodeWithTag("profile-action-学习记录").fetchSemanticsNode().boundsInRoot
        val evaluation = composeRule.onNodeWithTag("profile-action-评估记录").fetchSemanticsNode().boundsInRoot
        val settings = composeRule.onNodeWithTag("profile-action-设置").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "First action row must share one vertical center",
            abs(personal.center.y - learning.center.y) < 1f,
        )
        assertTrue(
            "Second action row must share one vertical center",
            abs(evaluation.center.y - settings.center.y) < 1f,
        )
        assertTrue(
            "Action grid must have two columns",
            personal.center.x < learning.center.x &&
                evaluation.center.x < settings.center.x,
        )
        assertTrue(
            "Action grid rows must not overlap",
            personal.bottom <= evaluation.top && learning.bottom <= settings.top,
        )
        assertTrue(
            "Profile action targets must remain comfortably above the 48dp minimum",
            listOf(personal, learning, evaluation, settings).all { it.height >= 112f * density },
        )
    }

    private fun captureRootEvidence(fileName: String) {
        val evidenceFile =
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                fileName,
            )
        FileOutputStream(evidenceFile).use { stream ->
            composeRule
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    private fun sampleProfile() =
        UserProfile(
            id = 1001,
            name = "测试儿童",
            phoneNumber = "13000000000",
            avatarUrl = "",
            sex = "男",
            province = "广东-深圳",
            birthday = "2018-06-01",
            burdenType = "发音障碍",
        )
}
