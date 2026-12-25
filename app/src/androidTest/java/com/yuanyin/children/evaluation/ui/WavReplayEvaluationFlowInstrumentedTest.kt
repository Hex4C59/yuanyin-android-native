package com.yuanyin.children.evaluation.ui

import android.Manifest
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
import com.yuanyin.children.YuanyinApplication
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.WavReplayAudioController
import com.yuanyin.children.core.media.MediaVideoPlayerFactory
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.evaluation.data.CognitiveQuestionsResult
import com.yuanyin.children.evaluation.data.EvaluationCatalogResult
import com.yuanyin.children.evaluation.data.EvaluationExerciseResult
import com.yuanyin.children.evaluation.data.EvaluationRepository
import com.yuanyin.children.evaluation.data.EvaluationStagesResult
import com.yuanyin.children.evaluation.data.EvaluationSubmissionResult
import com.yuanyin.children.evaluation.data.EvaluationUploadFile
import com.yuanyin.children.evaluation.data.EvaluationUploadFormat
import com.yuanyin.children.evaluation.model.EvaluationExercise
import com.yuanyin.children.evaluation.model.EvaluationPromptOption
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import com.yuanyin.children.ui.LocalMediaVideoPlayerFactory
import com.yuanyin.children.ui.theme.YuanyinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.lang.reflect.Proxy
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(AndroidJUnit4::class)
class WavReplayEvaluationFlowInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val appContainer
        get() = (composeRule.activity.application as YuanyinApplication).appContainer

    @Test
    fun allSixSpeechEvaluationsCompleteEndToEndWithWavReplay() {
        grantRecordAudioPermission()
        val replay = WavReplayAudioController()
        val repository = RecordingValidationEvaluationRepository()
        val viewModel =
            EvaluationViewModel(
                repository = repository,
                audioPlayback = appContainer.audioPlayback,
                audioCapture = appContainer.audioCapture,
                audioFileStore = appContainer.audioFileStore,
                wavUploadPreparer = appContainer.wavUploadPreparer,
                voiceAnalyzer = appContainer.voiceAnalyzer,
                plpExtractor = appContainer.plpExtractor,
            )

        appContainer.debugAudioRecordDriverFactoryOverride = replay.createFactory()
        try {
            composeRule.activity.setContent {
                val catalogState by viewModel.catalogState.collectAsState()
                val stageState by viewModel.stageState.collectAsState()
                val cognitiveState by viewModel.cognitiveState.collectAsState()
                CompositionLocalProvider(LocalMediaVideoPlayerFactory provides noOpVideoPlayerFactory()) {
                    YuanyinTheme {
                        EvaluationScreen(
                            catalogState = catalogState,
                            stageState = stageState,
                            cognitiveState = cognitiveState,
                            onVisible = { viewModel.loadCatalog(TEST_USER_ID, UserMode.Child) },
                            onRetryCatalog = { viewModel.loadCatalog(TEST_USER_ID, UserMode.Child, force = true) },
                            onTemplateClick = { template -> viewModel.openTemplate(TEST_USER_ID, template) },
                            onTemplateBack = viewModel::closeTemplate,
                            onTemplateRetry = { template ->
                                viewModel.openTemplate(TEST_USER_ID, template, force = true)
                            },
                            onPlayEvaluationSample = viewModel::playEvaluationSample,
                            onStartEvaluationRecording = viewModel::startEvaluationRecording,
                            onStopEvaluationRecording = viewModel::stopEvaluationRecording,
                            onEvaluationPermissionDenied = viewModel::reportEvaluationPermissionDenied,
                            onRetryEvaluationSubmission = { viewModel.retryEvaluationSubmission(TEST_USER_ID) },
                            onCognitiveClick = {},
                            onCognitiveBack = {},
                            onCognitiveRetry = {},
                            onPreviousQuestion = {},
                            onNextQuestion = {},
                            onPlayTitleAudio = {},
                            onPlayQuestionAudio = {},
                        )
                    }
                }
            }

            val cases =
                listOf(
                    HermeticCase(
                        templateId = 9501,
                        title = "声强评估",
                        assetPath = "audio/matrix/strength-loud.wav",
                        expectedFormat = EvaluationUploadFormat.Pcm,
                        expectAnimation = true,
                        expectedSpeed = 0.3f,
                    ),
                    HermeticCase(
                        templateId = 9501,
                        title = "声强评估",
                        assetPath = "audio/matrix/strength-quiet.wav",
                        expectedFormat = EvaluationUploadFormat.Pcm,
                        expectAnimation = true,
                        expectedSpeed = 0.3f,
                    ),
                    HermeticCase(
                        templateId = 9502,
                        title = "持续音长评估",
                        assetPath = "audio/matrix/duration-long.wav",
                        expectedFormat = EvaluationUploadFormat.Pcm,
                        expectAnimation = true,
                    ),
                    HermeticCase(
                        templateId = 9503,
                        title = "音高控制评估",
                        assetPath = "audio/matrix/pitch-high.wav",
                        expectedFormat = EvaluationUploadFormat.Pcm,
                        expectAnimation = true,
                    ),
                    HermeticCase(
                        templateId = 9503,
                        title = "音高控制评估",
                        assetPath = "audio/matrix/pitch-low.wav",
                        expectedFormat = EvaluationUploadFormat.Pcm,
                        expectAnimation = true,
                    ),
                    HermeticCase(
                        templateId = 9504,
                        title = "嗓音质量评估",
                        assetPath = "audio/matrix/vowel-a.wav",
                        expectedFormat = EvaluationUploadFormat.Plp,
                        selectOptionLabel = "a",
                    ),
                    HermeticCase(
                        templateId = 9505,
                        title = "发音清晰度评估",
                        assetPath = "audio/matrix/vowel-a.wav",
                        expectedFormat = EvaluationUploadFormat.Pcm,
                    ),
                    HermeticCase(
                        templateId = 9506,
                        title = "流利度评估",
                        assetPath = "audio/matrix/duration-normal.wav",
                        expectedFormat = EvaluationUploadFormat.Pcm,
                    ),
                )

            cases.forEach { case ->
                val submissionsBefore = repository.submissions.size
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithTag("evaluation-catalog").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithTag("evaluation-catalog").performScrollToNode(hasText(case.title))
                composeRule.onNodeWithTag("evaluation-template-${case.templateId}").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithTag("evaluation-record").fetchSemanticsNodes().isNotEmpty()
                }

                case.selectOptionLabel?.let { option ->
                    composeRule.onNodeWithTag("evaluation-option-$option").performClick()
                }

                replay.clearSession()
                replay.setNextAsset(case.assetPath)
                composeRule.onNodeWithTag("evaluation-record").performClick()

                assertTrue(
                    "WAV sample ${case.assetPath} was not consumed by DefaultAudioCapture for ${case.title}",
                    replay.awaitSampleConsumed(timeoutMillis = 10_000),
                )
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    composeRule.onAllNodesWithText("停止录音").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithTag("evaluation-record").performClick()

                composeRule.waitUntil(timeoutMillis = 15_000) {
                    repository.submissions.size > submissionsBefore &&
                        composeRule.onAllNodesWithText("评估已完成").fetchSemanticsNodes().isNotEmpty()
                }

                val submission = repository.submissions.last()
                assertEquals(case.templateId, submission.templateId)
                assertEquals(case.expectedFormat, submission.format)
                assertTrue("Uploaded file for ${case.title} must be non-empty", submission.byteSize > 0L)

                val stageState = viewModel.stageState.value
                assertTrue("${case.title} must be marked completed", stageState.isCompleted)
                if (case.expectAnimation) {
                    val durationMillis = stageState.feedbackAnimationDurationMillis
                    assertNotNull("${case.title} (${case.assetPath}) must trigger feedback animation", durationMillis)
                    assertTrue(
                        "${case.title} (${case.assetPath}) animation duration must be >= 1500ms, got $durationMillis",
                        durationMillis!! >= 1_500L,
                    )
                    assertEquals(case.expectedSpeed, stageState.feedbackAnimationSpeed)
                    assertTrue(stageState.feedbackAnimationSequence >= 1)
                }

                composeRule.onNodeWithContentDescription("返回").performClick()
            }
        } finally {
            appContainer.debugAudioRecordDriverFactoryOverride = null
            viewModel.leaveEvaluation()
        }
    }

    @Test
    fun liveSystemEvaluationFlowCompletesAllSixItemsAndPlaysAnimationsWithWavReplay() {
        val enabled =
            InstrumentationRegistry.getArguments().getString("enableLiveEvaluationReplay") == "true"
        assumeTrue("Live evaluation WAV replay was not enabled", enabled)

        grantRecordAudioPermission()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            !composeRule.activity.loginViewModel.uiState.value.isRestoringSession
        }
        assumeTrue(
            "Device must have an active authenticated session for live evaluation replay",
            composeRule.activity.loginViewModel.uiState.value.isAuthenticated,
        )

        val replay = WavReplayAudioController()
        appContainer.debugAudioRecordDriverFactoryOverride = replay.createFactory()
        try {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("系统评估").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("系统评估").performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithTag("evaluation-catalog").fetchSemanticsNodes().isNotEmpty()
            }

            val liveCases =
                listOf(
                    LiveCase(
                        title = "声强评估",
                        assetPath = "audio/matrix/strength-loud.wav",
                        expectVideo = true,
                        screenshot = "wav-replay-sound-eval.png",
                    ),
                    LiveCase(
                        title = "持续音长评估",
                        assetPath = "audio/matrix/duration-long.wav",
                        expectVideo = true,
                        screenshot = "wav-replay-duration-eval.png",
                    ),
                    LiveCase(
                        title = "音高控制评估",
                        assetPath = "audio/matrix/pitch-high.wav",
                        expectVideo = true,
                        screenshot = "wav-replay-pitch-eval.png",
                    ),
                    LiveCase(
                        title = "嗓音质量评估",
                        assetPath = "audio/matrix/vowel-a.wav",
                        selectOptionLabel = "a",
                        screenshot = "wav-replay-quality-eval.png",
                    ),
                    LiveCase(
                        title = "发音清晰度评估",
                        assetPath = "audio/matrix/vowel-a.wav",
                        screenshot = "wav-replay-clear-eval.png",
                    ),
                    LiveCase(
                        title = "流利度评估",
                        assetPath = "audio/matrix/duration-normal.wav",
                        screenshot = "wav-replay-fluency-eval.png",
                    ),
                )

            liveCases.forEach { item ->
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithTag("evaluation-catalog").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithTag("evaluation-catalog").performScrollToNode(hasText(item.title))
                composeRule.onNodeWithText(item.title).assertIsDisplayed().performClick()
                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithTag("evaluation-record").fetchSemanticsNodes().isNotEmpty()
                }

                item.selectOptionLabel?.let { option ->
                    composeRule.onNodeWithTag("evaluation-option-$option").performClick()
                }

                replay.clearSession()
                replay.setNextAsset(item.assetPath)
                composeRule.onNodeWithTag("evaluation-record").performClick()
                assertTrue(
                    "WAV sample ${item.assetPath} was not consumed during live ${item.title}",
                    replay.awaitSampleConsumed(timeoutMillis = 10_000),
                )
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    composeRule.onAllNodesWithText("停止录音").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithTag("evaluation-record").performClick()

                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodesWithText("评估已完成").fetchSemanticsNodes().isNotEmpty()
                }

                if (item.expectVideo) {
                    composeRule.waitUntil(timeoutMillis = 15_000) {
                        hasVideoState("视频已开始播放") || hasVideoState("视频播放完成")
                    }
                    SystemClock.sleep(2_500)
                } else {
                    SystemClock.sleep(400)
                }

                captureEvidence(item.screenshot)
                composeRule.onNodeWithContentDescription("返回").performClick()
            }
        } finally {
            appContainer.debugAudioRecordDriverFactoryOverride = null
        }
    }

    private fun hasVideoState(stateDescription: String): Boolean =
        composeRule
            .onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, stateDescription))
            .fetchSemanticsNodes()
            .isNotEmpty()

    private fun grantRecordAudioPermission() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.RECORD_AUDIO,
        )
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

private data class HermeticCase(
    val templateId: Int,
    val title: String,
    val assetPath: String,
    val expectedFormat: EvaluationUploadFormat,
    val expectAnimation: Boolean = false,
    val expectedSpeed: Float = 1f,
    val selectOptionLabel: String? = null,
)

private data class LiveCase(
    val title: String,
    val assetPath: String,
    val expectVideo: Boolean = false,
    val selectOptionLabel: String? = null,
    val screenshot: String,
)

private data class RecordedSubmission(
    val templateId: Int,
    val format: EvaluationUploadFormat,
    val byteSize: Long,
    val score: Float,
)

private class RecordingValidationEvaluationRepository : EvaluationRepository {
    val submissions = CopyOnWriteArrayList<RecordedSubmission>()

    private val templates =
        listOf(
            EvaluationTemplate(9501, "声强评估", TEST_ASSET_IMAGE_BASE + "sound.png", false),
            EvaluationTemplate(9502, "持续音长评估", TEST_ASSET_IMAGE_BASE + "tree.png", false),
            EvaluationTemplate(9503, "音高控制评估", TEST_ASSET_IMAGE_BASE + "pitch.png", false),
            EvaluationTemplate(9504, "嗓音质量评估", TEST_EVAL_MEDIA_BASE + "yuanyin_a.png", false),
            EvaluationTemplate(9505, "发音清晰度评估", TEST_ASSET_IMAGE_BASE + "evaluation_word_qian_bi.png", false),
            EvaluationTemplate(9506, "流利度评估", TEST_EVAL_MEDIA_BASE + "sentences_2.png", false),
        )

    private val exercises =
        mapOf(
            9501 to
                exercise(
                    id = 9501,
                    name = "声强评估",
                    template = StageTemplate.SoundEvaluation,
                    instruction = "点击录音并持续发音bā",
                    posterUrl = TEST_ASSET_IMAGE_BASE + "sound.png",
                    animationUrl = TEST_ASSET_VIDEO_BASE + "sound.webm",
                ),
            9502 to
                exercise(
                    id = 9502,
                    name = "持续音长评估",
                    template = StageTemplate.DurationEvaluation,
                    instruction = "点击录音并持续发音/a:/",
                    posterUrl = TEST_ASSET_IMAGE_BASE + "tree.png",
                    animationUrl = TEST_ASSET_VIDEO_BASE + "apptree.webm",
                ),
            9503 to
                exercise(
                    id = 9503,
                    name = "音高控制评估",
                    template = StageTemplate.PitchEvaluation,
                    instruction = "点击录音并发音bā",
                    posterUrl = TEST_ASSET_IMAGE_BASE + "pitch.png",
                    animationUrl = TEST_ASSET_VIDEO_BASE + "pitch.webm",
                ),
            9504 to
                exercise(
                    id = 9504,
                    name = "嗓音质量评估",
                    template = StageTemplate.QualityEvaluationUp,
                    instruction = "分别点击图片并发音",
                    options = listOf(EvaluationPromptOption("a", TEST_EVAL_MEDIA_BASE + "yuanyin_a.png")),
                ),
            9505 to
                exercise(
                    id = 9505,
                    name = "发音清晰度评估",
                    template = StageTemplate.ClearEvaluation,
                    instruction = "点击录音开始朗读",
                    promptText = "qiān bǐ\n铅 笔",
                    posterUrl = TEST_ASSET_IMAGE_BASE + "evaluation_word_qian_bi.png",
                ),
            9506 to
                exercise(
                    id = 9506,
                    name = "流利度评估",
                    template = StageTemplate.FluencyEvaluation,
                    instruction = "点击录音开始朗读",
                    promptText = "jiǔ sì èr qī\n九 四 二 七",
                    posterUrl = TEST_EVAL_MEDIA_BASE + "sentences_2.png",
                ),
        )

    override suspend fun getCatalog(
        userId: String,
        userMode: UserMode,
    ): EvaluationCatalogResult = EvaluationCatalogResult.Success(templates, emptyList())

    override suspend fun getStages(
        userId: String,
        templateId: Int,
    ): EvaluationStagesResult = EvaluationStagesResult.Empty

    override suspend fun getExercise(
        userId: String,
        templateId: Int,
    ): EvaluationExerciseResult =
        exercises[templateId]?.let(EvaluationExerciseResult::Success) ?: EvaluationExerciseResult.Empty

    override suspend fun submitRecording(
        userId: String,
        exercise: EvaluationExercise,
        upload: EvaluationUploadFile,
        score: Float,
    ): EvaluationSubmissionResult {
        val file = File(upload.absolutePath)
        if (!file.isFile || file.length() <= 0L) return EvaluationSubmissionResult.InvalidRequest
        submissions += RecordedSubmission(exercise.templateId, upload.format, file.length(), score)
        return EvaluationSubmissionResult.Success
    }

    override suspend fun getCognitiveQuestions(
        userId: String,
        groupId: Int,
    ): CognitiveQuestionsResult = CognitiveQuestionsResult.Empty

    private fun exercise(
        id: Int,
        name: String,
        template: StageTemplate,
        instruction: String,
        promptText: String = "",
        posterUrl: String = "",
        animationUrl: String = "",
        options: List<EvaluationPromptOption> = emptyList(),
    ): EvaluationExercise =
        EvaluationExercise(
            templateId = id,
            turn = "wav-replay-turn",
            stage =
                EvaluationStage(
                    id = id,
                    name = name,
                    imageUrl = TEST_ASSET_IMAGE_BASE + "sound.png",
                    totalParts = 1,
                    template = template,
                    evaluationCount = 0,
                    lastEvaluatedAt = "",
                ),
            partId = id,
            instruction = instruction,
            promptText = promptText,
            posterUrl = posterUrl,
            animationUrl = animationUrl,
            options = options,
        )
}

private fun noOpVideoPlayerFactory(): MediaVideoPlayerFactory =
    MediaVideoPlayerFactory { _ ->
        val listeners = CopyOnWriteArrayList<Player.Listener>()
        var playWhenReady = false
        Proxy.newProxyInstance(
            Player::class.java.classLoader,
            arrayOf(Player::class.java),
        ) { _, method, args ->
            when (method.name) {
                "addListener" -> {
                    (args?.firstOrNull() as? Player.Listener)?.let(listeners::add)
                    Unit
                }
                "removeListener" -> {
                    (args?.firstOrNull() as? Player.Listener)?.let(listeners::remove)
                    Unit
                }
                "setPlayWhenReady" -> {
                    playWhenReady = args?.firstOrNull() as? Boolean ?: false
                }
                "getPlayWhenReady" -> playWhenReady
                "getPlaybackState" -> Player.STATE_READY
                "isPlaying" -> playWhenReady
                "getDuration" -> 5_000L
                "getCurrentPosition" -> 0L
                "isCommandAvailable" -> false
                "getAvailableCommands" -> Player.Commands.EMPTY
                "getCurrentTracks" -> androidx.media3.common.Tracks.EMPTY
                "getVideoSize" -> androidx.media3.common.VideoSize.UNKNOWN
                "getPlaybackParameters" -> androidx.media3.common.PlaybackParameters.DEFAULT
                "getCurrentCues" -> androidx.media3.common.text.CueGroup.EMPTY_TIME_ZERO
                "getMediaMetadata" -> androidx.media3.common.MediaMetadata.EMPTY
                "getCurrentTimeline" -> androidx.media3.common.Timeline.EMPTY
                "getApplicationLooper" -> android.os.Looper.getMainLooper()
                "equals" -> false
                "hashCode" -> 0
                "toString" -> "NoOpVideoPlayer"
                else -> defaultReturnValue(method.returnType)
            }
        } as Player
    }

private fun defaultReturnValue(type: Class<*>): Any? =
    when (type) {
        Boolean::class.javaPrimitiveType -> false
        Int::class.javaPrimitiveType -> 0
        Long::class.javaPrimitiveType -> 0L
        Float::class.javaPrimitiveType -> 0f
        Double::class.javaPrimitiveType -> 0.0
        Short::class.javaPrimitiveType -> 0.toShort()
        Byte::class.javaPrimitiveType -> 0.toByte()
        Char::class.javaPrimitiveType -> '\u0000'
        else -> null
    }

private const val TEST_USER_ID = "wav-replay-user"
private const val TEST_MEDIA_BASE = "https://emotionannotation.siat.ac.cn/lansys/local-media/"
private const val TEST_ASSET_IMAGE_BASE = TEST_MEDIA_BASE + "assets/common/image/"
private const val TEST_ASSET_VIDEO_BASE = TEST_MEDIA_BASE + "assets/common/video/"
private const val TEST_EVAL_MEDIA_BASE = TEST_MEDIA_BASE + "evaluation/"
