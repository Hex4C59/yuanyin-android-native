package com.yuanyin.children.training.ui

import android.Manifest
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
import com.yuanyin.children.ui.TopLevelDestination
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class RealTrainingFlowInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturesRealExpandedTrainingCatalogAndCourseContent() {
        signInWithPrivateSyntheticAccount()
        composeRule.waitForIdle()
        Thread.sleep(2_500)
        captureEvidence("p3.9-training-courses-tablet.png")
        openFirstCourseStages("听觉分辨")
        composeRule.waitForIdle()
        Thread.sleep(1_000)
        captureEvidence("p3.10-training-content-tablet.png")
    }

    @Test
    fun capturesRealTrainingSubpagesWithoutTopLevelNavigation() {
        signInWithPrivateSyntheticAccount()
        openFirstCourseStages("听觉分辨")
        val destinations = TopLevelDestination.visible.map { it.label }
        destinations.forEach { destination ->
            assertTrue(
                "Top-level destination remained on training stage page: $destination",
                composeRule.onAllNodesWithContentDescription(destination).fetchSemanticsNodes().isEmpty(),
            )
        }
        captureEvidence("p3.15-training-stage-no-nav-tablet.png")

        composeRule.onNodeWithText("听觉分辨").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isEmpty()
            }
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        destinations.forEach { destination ->
            assertTrue(
                "Top-level destination remained on training question page: $destination",
                composeRule.onAllNodesWithContentDescription(destination).fetchSemanticsNodes().isEmpty(),
            )
        }
        composeRule.waitForIdle()
        SystemClock.sleep(300)
        captureEvidence("p3.15-training-question-no-nav-tablet.png")
    }

    @Test
    fun completesARealAuditoryDiscriminationStage() {
        signInWithPrivateSyntheticAccount()
        openFirstCourseStages("听觉分辨")
        composeRule.onNodeWithText("听觉分辨").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("播放全部示范音").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("停止示范音").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("下一题").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("2/2").fetchSemanticsNodes().isNotEmpty()
        }

        captureEvidence("p7.3a-real-auditory-tablet.png")

        composeRule.onNodeWithContentDescription("完成听觉分辨训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成听觉分辨训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun capturesRealExpandedAuditoryDiscriminationLayout() {
        signInWithPrivateSyntheticAccount()
        openFirstCourseStages("听觉分辨")
        composeRule.onNodeWithText("听觉分辨").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("1/2").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("下一题").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("2/2").fetchSemanticsNodes().isNotEmpty()
        }
        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "p7.3a-auditory-expanded-tablet.png",
        )
    }

    @Test
    fun completesARealAuditoryIdentificationStage() {
        signInWithPrivateSyntheticAccount()
        openFirstCourseStages("听觉辨识")
        composeRule.onNodeWithText("听觉辨识").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/4").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }

        val correctAnswers = listOf("爬(pá)", "爸(bà)", "ɑ", "妈(mā)")
        correctAnswers.forEachIndexed { index, answer ->
            val page = index + 1
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("$page/4").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("播放题干音").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithContentDescription("停止题干音").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithContentDescription("播放题干音").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(answer).performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithContentDescription("正确反馈动画").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule
                    .onAllNodes(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.StateDescription,
                            "视频已开始播放",
                        ),
                    ).fetchSemanticsNodes()
                    .isNotEmpty()
            }

            if (page == 1) captureEvidence("p7.3b-real-identification-tablet.png")
            if (page < correctAnswers.size) {
                composeRule.onNodeWithContentDescription("下一题").performClick()
            }
        }

        composeRule.onNodeWithContentDescription("完成听觉辨识训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成听觉辨识训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun recordsAndCompletesARealBreathTraining() {
        recordControlledBreathSignal()
        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "p7.3c-real-breath-tablet.png",
        )

        composeRule.onNodeWithContentDescription("完成呼吸训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成呼吸训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun recordsARealBreathSignalWithoutBackendMutation() {
        recordControlledBreathSignal()
        InstrumentationRegistry.getArguments().getString("evidenceName")?.let(::captureEvidence)
    }

    @Test
    fun recordsAndCompletesARealDurationTraining() {
        recordControlledDurationSignal()
        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "p7.3d-real-duration-tablet.png",
        )
        composeRule.onNodeWithContentDescription("完成音长训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成音长训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun recordsARealDurationWithoutBackendMutation() {
        recordControlledDurationSignal()
        InstrumentationRegistry.getArguments().getString("evidenceName")?.let(::captureEvidence)
    }

    @Test
    fun recordsAndCompletesARealNewBreathOneTraining() {
        recordControlledNewBreathOne()
        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "p7.3e-real-new-breath-one-tablet.png",
        )
        composeRule.onNodeWithContentDescription("完成呼吸动作训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成呼吸动作训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(audioDirectory().listFiles().orEmpty().isEmpty())
    }

    @Test
    fun recordsARealNewBreathOneWithoutBackendMutation() {
        recordControlledNewBreathOne()
        InstrumentationRegistry.getArguments().getString("evidenceName")?.let(::captureEvidence)
        composeRule.onNodeWithContentDescription("返回训练阶段").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("完成呼吸动作训练").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory().listFiles().orEmpty().isEmpty() }
    }

    @Test
    fun recordsAndCompletesARealNewBreathTwoTraining() {
        recordControlledNewBreathTwo()
        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "p7.3f-real-new-breath-two-tablet.png",
        )
        composeRule.onNodeWithContentDescription("完成深呼吸训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("完成深呼吸训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("training-stage-row-1").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToNewBreathTwoStage()
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory().listFiles().orEmpty().isEmpty() }
    }

    @Test
    fun recordsARealNewBreathTwoWithoutBackendMutation() {
        recordControlledNewBreathTwo()
        InstrumentationRegistry.getArguments().getString("evidenceName")?.let(::captureEvidence)
        composeRule.onNodeWithContentDescription("返回训练阶段").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("完成深呼吸训练").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory().listFiles().orEmpty().isEmpty() }
    }

    @Test
    fun recordsARealPitchControlWithoutBackendMutation() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-course-card-1").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-4").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-4").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/1").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithContentDescription("重播音高提示音").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("guided-media").performClick()
        SystemClock.sleep(2_000)
        val audioDirectory = audioDirectory()
        audioDirectory.listFiles().orEmpty().forEach(File::delete)
        val controlledSignal = startControlledPitchSignal()
        try {
            composeRule.onNodeWithContentDescription("开始音高录音").performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
            }
            SystemClock.sleep(2_500)
            composeRule.onNodeWithContentDescription("停止音高录音").performClick()
            composeRule.waitUntil(timeoutMillis = 20_000) {
                composeRule.onAllNodesWithText("检测音高", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            controlledSignal.close()
        }
        assertTrue(
            composeRule.onAllNodesWithContentDescription("音高控制反馈动画").fetchSemanticsNodes().isNotEmpty(),
        )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodes(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.StateDescription,
                        "视频已开始播放",
                    ),
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }
        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "p7.3g-real-pitch-tablet.png",
        )
        composeRule.onNodeWithContentDescription("返回训练阶段").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory.listFiles().orEmpty().isEmpty() }
    }

    @Test
    fun recordsAndCompletesARealToneTraining() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-course-card-1").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-5").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-5").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/4").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }

        for (tone in 1..4) {
            composeRule.waitUntil(timeoutMillis = 20_000) {
                composeRule.onAllNodesWithContentDescription("重播声调提示音").fetchSemanticsNodes().isNotEmpty()
            }
            val controlledSignal = startControlledSignal("audio/matrix/tone-$tone.wav", looping = true)
            try {
                composeRule.onNodeWithContentDescription("开始声调录音").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
                }
                SystemClock.sleep(3_000)
                composeRule.onNodeWithContentDescription("停止声调录音").performClick()
                composeRule.waitUntil(timeoutMillis = 25_000) {
                    composeRule
                        .onAllNodesWithText("检测为第", substring = true)
                        .fetchSemanticsNodes()
                        .isNotEmpty()
                }
            } finally {
                controlledSignal.close()
            }
            if (tone == 1) {
                captureEvidence(
                    InstrumentationRegistry.getArguments().getString("evidenceName")
                        ?: "p7.3j-real-tone-tablet.png",
                )
            }
            if (tone < 4) {
                composeRule.onNodeWithContentDescription("下一题").performClick()
            }
        }

        composeRule.onNodeWithContentDescription("完成声调训练").performClick()
        composeRule.waitUntil(timeoutMillis = 25_000) {
            composeRule.onAllNodesWithContentDescription("完成声调训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            audioDirectory().listFiles().orEmpty().isEmpty() &&
                File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "plp-features")
                    .listFiles()
                    .orEmpty()
                    .isEmpty()
        }
    }

    @Test
    fun recordsAndCompletesARealPronounceTraining() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-101").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-course-card-101").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-20").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-20").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/4").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }

        for (page in 1..4) {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("$page/4").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule
                    .onAllNodesWithContentDescription("播放发音指导视频")
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("播放发音指导视频").performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule
                    .onAllNodes(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.StateDescription,
                            "视频已开始播放",
                        ),
                    ).fetchSemanticsNodes()
                    .isNotEmpty()
            }

            val controlledSignal = startControlledSignal("audio/matrix/tone-1.wav", looping = true)
            try {
                composeRule.onNodeWithContentDescription("开始发音录音").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
                }
                SystemClock.sleep(2_500)
                composeRule.onNodeWithContentDescription("停止发音录音").performClick()
                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodesWithText("录音有效，可播放确认").fetchSemanticsNodes().isNotEmpty()
                }
            } finally {
                controlledSignal.close()
            }

            composeRule.onNodeWithContentDescription("播放本地录音").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("正在播放本地录音").fetchSemanticsNodes().isNotEmpty()
            }
            if (page == 1) {
                captureEvidence(
                    InstrumentationRegistry.getArguments().getString("evidenceName")
                        ?: "p7.3h-real-pronounce-tablet.png",
                )
            }
            if (page < 4) {
                composeRule.onNodeWithContentDescription("下一题").performClick()
            }
        }

        composeRule.onNodeWithContentDescription("完成发音训练").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithContentDescription("完成发音训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("training-stage-row-17").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory().listFiles().orEmpty().isEmpty() }
    }

    @Test
    fun recordsAndCompletesARealSyllablePronunciationTraining() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-course-card-1").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-6").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-6").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/4").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }

        for (page in 1..4) {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("$page/4").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule
                    .onAllNodesWithContentDescription("播放音节指导视频")
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("播放音节指导视频").performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule
                    .onAllNodes(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.StateDescription,
                            "视频已开始播放",
                        ),
                    ).fetchSemanticsNodes()
                    .isNotEmpty()
            }

            val controlledSignal = startControlledSignal("audio/matrix/tone-1.wav", looping = true)
            try {
                composeRule.onNodeWithContentDescription("开始音节录音").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
                }
                SystemClock.sleep(2_500)
                composeRule.onNodeWithContentDescription("停止音节录音").performClick()
                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodesWithText("录音有效，可播放确认").fetchSemanticsNodes().isNotEmpty()
                }
            } finally {
                controlledSignal.close()
            }

            composeRule.onNodeWithContentDescription("播放本地录音").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("正在播放本地录音").fetchSemanticsNodes().isNotEmpty()
            }
            if (page == 1) {
                captureEvidence(
                    InstrumentationRegistry.getArguments().getString("evidenceName")
                        ?: "p7.3i-real-syllable-tablet.png",
                )
            }
            if (page < 4) {
                composeRule.onNodeWithContentDescription("下一题").performClick()
            }
        }

        composeRule.onNodeWithContentDescription("完成音节发音训练").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithContentDescription("完成音节发音训练").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("training-stage-row-6").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory().listFiles().orEmpty().isEmpty() }
    }

    @Test
    fun recordsAndCompletesARealWordLearningTraining() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-course-card-1").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-7").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-7").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/4").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }

        for (page in 1..4) {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("$page/4").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("播放词语标准音").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithContentDescription("停止词语标准音").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithContentDescription("重播词语标准音").fetchSemanticsNodes().isNotEmpty()
            }

            val controlledSignal = startControlledSignal("audio/matrix/tone-1.wav", looping = true)
            try {
                composeRule.onNodeWithContentDescription("开始词语录音").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
                }
                SystemClock.sleep(2_500)
                composeRule.onNodeWithContentDescription("停止词语录音").performClick()
                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodesWithText("录音有效，可播放确认").fetchSemanticsNodes().isNotEmpty()
                }
            } finally {
                controlledSignal.close()
            }

            composeRule.onNodeWithContentDescription("播放本地录音").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("正在播放本地录音").fetchSemanticsNodes().isNotEmpty()
            }
            if (page == 1) {
                captureEvidence(
                    InstrumentationRegistry.getArguments().getString("evidenceName")
                        ?: "p7.3k-real-word-tablet.png",
                )
            }
            if (page < 4) {
                composeRule.onNodeWithContentDescription("下一题").performClick()
            }
        }

        composeRule.onNodeWithContentDescription("完成词语学习").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithContentDescription("完成词语学习").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("training-stage-row-7").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory().listFiles().orEmpty().isEmpty() }
    }

    @Test
    fun capturesARealSyllableGuideInFullscreen() {
        signInWithPrivateSyntheticAccount()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-course-card-1").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-6").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-6").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("播放音节指导视频").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("播放音节指导视频").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("播放音节指导视频").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithContentDescription("全屏播放音节指导视频").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("全屏播放音节指导视频").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("退出全屏播放音节指导视频").fetchSemanticsNodes().isNotEmpty()
        }
        SystemClock.sleep(500)
        captureEvidence(
            InstrumentationRegistry.getArguments().getString("evidenceName")
                ?: "shared-video-fullscreen-tablet.png",
        )
        composeRule.onNodeWithContentDescription("退出全屏播放音节指导视频").performClick()
        composeRule.onNodeWithContentDescription("全屏播放音节指导视频").assertIsDisplayed()
    }

    private fun signInWithPrivateSyntheticAccount() {
        val arguments = InstrumentationRegistry.getArguments()
        val phone = arguments.getString("privatePhone").orEmpty()
        val password = arguments.getString("privatePassword").orEmpty()
        assumeTrue("Private synthetic credentials were not supplied", phone.isNotBlank() && password.isNotBlank())

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("我的课程").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("训练").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("training-course-card-9001").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        if (
            composeRule.onAllNodesWithText("我的课程").fetchSemanticsNodes().isNotEmpty() ||
            composeRule.onAllNodesWithTag("training-course-card-9001").fetchSemanticsNodes().isNotEmpty()
        ) {
            return
        }
        if (composeRule.onAllNodesWithContentDescription("训练").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithContentDescription("训练").performClick()
            return
        }
        composeRule.onAllNodes(hasSetTextAction())[0].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(phone)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextClearance()
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(password)
        composeRule.onNodeWithText("登录").performClick()
        val signInErrors =
            listOf(
                "请输入正确的手机号码。",
                "请输入正确的密码。密码应为6-16位数字和字母的组合。",
                "用户未注册或提供的登录信息不正确。",
                "网络不可用，请确认设备已连接缘音内网。",
                "服务器连接超时，请稍后重试。",
                "服务器返回了无法识别的数据。",
                "登录失败，请稍后重试。",
            )
        val signInSettled =
            runCatching {
                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithContentDescription("训练").fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithTag("training-course-card-9001").fetchSemanticsNodes().isNotEmpty() ||
                        signInErrors.any { message ->
                            composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
                        }
                }
            }.isSuccess
        if (!signInSettled) captureEvidence("p7.3e-signin-diagnostic.png")
        assertTrue("Synthetic sign-in did not reach a terminal UI state", signInSettled)
        val visibleError =
            signInErrors.firstOrNull { message ->
                composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
            }
        assertTrue("Synthetic sign-in failed: $visibleError", visibleError == null)
        composeRule.onNodeWithContentDescription("训练").performClick()
    }

    private fun openFirstCourseStages(stageTitle: String) {
        if (composeRule.onAllNodesWithText(stageTitle).fetchSemanticsNodes().isEmpty()) {
            composeRule.onAllNodesWithText("1.【ɑ】基础训练")[0].performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(stageTitle).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun recordControlledBreathSignal() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        openFirstCourseStages("气息训练")
        composeRule.onNodeWithTag("training-stage-row-19").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("停止呼吸提示音").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("播放呼吸提示音").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("重播呼吸提示音").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("停止呼吸提示音").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("播放呼吸提示音").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("重播呼吸提示音").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithContentDescription("播放呼吸提示音").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithContentDescription("播放呼吸提示音").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithContentDescription("重播呼吸提示音").fetchSemanticsNodes().isNotEmpty()
        }

        val audioDirectory = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "audio")
        audioDirectory.listFiles().orEmpty().forEach(File::delete)
        composeRule.onNodeWithContentDescription("开始呼吸录音").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(audioDirectory.listFiles().orEmpty().isNotEmpty())
        SystemClock.sleep(1_000)
        assertTrue(
            "Breath recording stopped during the startup guard",
            composeRule.onAllNodesWithContentDescription("停止呼吸录音").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(composeRule.onAllNodesWithText("已达到训练标准").fetchSemanticsNodes().isEmpty())

        val controlledSignal = startControlledBreathSignal()
        try {
            var maxLevelPercent = 0
            val deadline = SystemClock.elapsedRealtime() + 9_000
            while (
                SystemClock.elapsedRealtime() < deadline &&
                composeRule.onAllNodesWithText("已达到训练标准").fetchSemanticsNodes().isEmpty()
            ) {
                val progressNodes =
                    composeRule
                        .onAllNodes(
                            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
                        ).fetchSemanticsNodes()
                progressNodes.forEach { node ->
                    val current = node.config[SemanticsProperties.ProgressBarRangeInfo].current
                    maxLevelPercent = maxOf(maxLevelPercent, (current * 100).toInt())
                }
                SystemClock.sleep(100)
            }
            assertTrue(
                "Controlled breath signal did not reach the threshold; max level was $maxLevelPercent%",
                composeRule.onAllNodesWithText("已达到训练标准").fetchSemanticsNodes().isNotEmpty(),
            )
        } finally {
            controlledSignal.close()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            audioDirectory.listFiles().orEmpty().isEmpty()
        }
        assertTrue(audioDirectory.listFiles().orEmpty().isEmpty())
        assertTrue(
            composeRule.onAllNodesWithContentDescription("呼吸训练达标动画").fetchSemanticsNodes().isNotEmpty(),
        )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodes(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.StateDescription,
                        "视频已开始播放",
                    ),
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }
        SystemClock.sleep(500)
    }

    private fun recordControlledDurationSignal() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        openFirstCourseStages("音长训练")
        composeRule.onNodeWithText("音长训练").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("1/1").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithContentDescription("重播音长提示音").fetchSemanticsNodes().isNotEmpty()
        }

        val audioDirectory = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "audio")
        audioDirectory.listFiles().orEmpty().forEach(File::delete)
        composeRule.onNodeWithContentDescription("开始音长录音").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("录音中，最长5秒").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(audioDirectory.listFiles().orEmpty().isNotEmpty())

        val controlledSignal = startControlledDurationSignal()
        try {
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("检测音长", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            controlledSignal.close()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            audioDirectory.listFiles().orEmpty().isEmpty()
        }
        assertTrue(audioDirectory.listFiles().orEmpty().isEmpty())
        assertTrue(
            composeRule.onAllNodesWithContentDescription("音长训练反馈动画").fetchSemanticsNodes().isNotEmpty(),
        )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodes(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.StateDescription,
                        "视频已开始播放",
                    ),
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }
        SystemClock.sleep(500)
    }

    private fun recordControlledNewBreathOne() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val catalogErrors =
            listOf(
                "训练课程数据异常。",
                "当前网络不可用。",
                "训练课程加载超时。",
                "训练课程加载失败。",
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-9001").fetchSemanticsNodes().isNotEmpty() ||
                catalogErrors.any { message ->
                    composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
                }
        }
        val visibleCatalogError =
            catalogErrors.firstOrNull { message ->
                composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
            }
        assertTrue("Elder training catalog failed: $visibleCatalogError", visibleCatalogError == null)
        composeRule.onNodeWithTag("training-course-card-9001").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-9001").performClick()
        dismissNewBreathOneHelp()

        composeRule.onNodeWithContentDescription("播放动作指导视频").performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule
                .onAllNodes(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.StateDescription,
                        "视频已开始播放",
                    ),
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("返回训练阶段").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("已解锁").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("training-stage-row-9001").performClick()
        dismissNewBreathOneHelp()

        val audioDirectory = audioDirectory()
        audioDirectory.listFiles().orEmpty().forEach(File::delete)
        val controlledSignal = startControlledDurationSignal()
        try {
            composeRule.onNodeWithContentDescription("开始呼吸动作录音").performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
            }
            SystemClock.sleep(2_000)
            composeRule.onNodeWithContentDescription("停止呼吸动作录音").performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("录音有效，可播放确认").fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            controlledSignal.close()
        }
        val retainedFiles = audioDirectory.listFiles().orEmpty()
        assertTrue("Expected one retained WAV, found ${retainedFiles.size}", retainedFiles.size == 1)
        assertTrue(retainedFiles.single().extension.equals("wav", ignoreCase = true))

        composeRule.onNodeWithContentDescription("播放本地录音").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("停止本地录音").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("播放本地录音").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(audioDirectory.listFiles().orEmpty().size == 1)
    }

    private fun recordControlledNewBreathTwo() {
        signInWithPrivateSyntheticAccount()
        InstrumentationRegistry
            .getInstrumentation()
            .uiAutomation
            .grantRuntimePermission(
                InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                Manifest.permission.RECORD_AUDIO,
            )
        val catalogErrors =
            listOf(
                "训练课程数据异常。",
                "当前网络不可用。",
                "训练课程加载超时。",
                "训练课程加载失败。",
            )
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-course-card-1").fetchSemanticsNodes().isNotEmpty() ||
                catalogErrors.any { message ->
                    composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
                }
        }
        val visibleCatalogError =
            catalogErrors.firstOrNull { message ->
                composeRule.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()
            }
        assertTrue("Child training catalog failed: $visibleCatalogError", visibleCatalogError == null)
        composeRule.onNodeWithTag("training-course-card-1").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-1").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToNewBreathTwoStage()
        composeRule.onNodeWithTag("training-stage-row-26").performClick()
        dismissNewBreathHelp()

        composeRule.onNodeWithContentDescription("播放动作指导视频").performClick()
        waitForGuideVideoFirstFrame()
        composeRule.onNodeWithContentDescription("返回训练阶段").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("training-stage-row-1").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToNewBreathTwoStage()
        composeRule.onNodeWithTag("training-stage-row-26").performClick()
        dismissNewBreathHelp()

        val audioDirectory = audioDirectory()
        audioDirectory.listFiles().orEmpty().forEach(File::delete)
        recordControlledNewBreathPage()
        composeRule.onNodeWithContentDescription("下一题").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("2/2").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) { audioDirectory.listFiles().orEmpty().isEmpty() }

        recordControlledNewBreathPage()
        composeRule.onNodeWithContentDescription("播放动作指导视频").performClick()
        waitForGuideVideoFirstFrame()
        assertTrue(audioDirectory.listFiles().orEmpty().size == 1)
    }

    private fun scrollToNewBreathTwoStage() {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("training-stage-row-26"))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("training-stage-row-26").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun recordControlledNewBreathPage() {
        val audioDirectory = audioDirectory()
        val controlledSignal = startControlledDurationSignal()
        try {
            composeRule.onNodeWithContentDescription("开始呼吸动作录音").performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("录音中，最长10秒").fetchSemanticsNodes().isNotEmpty()
            }
            SystemClock.sleep(2_000)
            composeRule.onNodeWithContentDescription("停止呼吸动作录音").performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("录音有效，可播放确认").fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            controlledSignal.close()
        }
        val retainedFiles = audioDirectory.listFiles().orEmpty()
        assertTrue("Expected one retained WAV, found ${retainedFiles.size}", retainedFiles.size == 1)
        assertTrue(retainedFiles.single().extension.equals("wav", ignoreCase = true))

        composeRule.onNodeWithContentDescription("播放本地录音").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("停止本地录音").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("播放本地录音").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForGuideVideoFirstFrame() {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule
                .onAllNodes(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.StateDescription,
                        "视频已开始播放",
                    ),
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }
        SystemClock.sleep(500)
    }

    private fun dismissNewBreathOneHelp() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithContentDescription("开始呼吸动作录音").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("知道了").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithContentDescription("开始呼吸动作录音").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun dismissNewBreathHelp() = dismissNewBreathOneHelp()

    private fun audioDirectory() = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "audio")

    private fun startControlledBreathSignal(): ControlledSignal =
        startControlledSignal("audio/matrix/strength-maximum.wav", looping = true)

    private fun startControlledDurationSignal(): ControlledSignal =
        startControlledSignal("audio/matrix/duration-long.wav", looping = true)

    private fun startControlledPitchSignal(): ControlledSignal =
        startControlledSignal("audio/matrix/pitch-high.wav", looping = true)

    private fun startControlledSignal(
        assetPath: String,
        looping: Boolean,
    ): ControlledSignal {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val audioManager = instrumentation.targetContext.getSystemService(AudioManager::class.java)
        val originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
            0,
        )
        val signalFile = File(instrumentation.targetContext.cacheDir, "controlled-training.wav")
        instrumentation.context.assets.open(assetPath).use { input ->
            FileOutputStream(signalFile).use(input::copyTo)
        }
        val player =
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(signalFile.absolutePath)
                isLooping = looping
                setVolume(1f, 1f)
                prepare()
                start()
            }
        return ControlledSignal(player, signalFile, audioManager, originalVolume)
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

    private data class ControlledSignal(
        val player: MediaPlayer,
        val file: File,
        val audioManager: AudioManager,
        val originalVolume: Int,
    ) {
        fun close() {
            runCatching { player.stop() }
            player.release()
            file.delete()
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, originalVolume, 0)
        }
    }
}
