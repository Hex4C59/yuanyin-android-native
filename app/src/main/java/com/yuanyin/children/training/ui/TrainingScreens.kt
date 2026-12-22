package com.yuanyin.children.training.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.yuanyin.children.R
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.SpokenExercise
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.InternalMediaVideo
import com.yuanyin.children.ui.YuanyinLayout
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun TrainingCatalogScreen(
    courseState: TrainingCourseUiState,
    stageState: TrainingStageUiState,
    expanded: Boolean,
    onCoursesVisible: () -> Unit,
    onCourseClick: (TrainingCourse) -> Unit,
    onCourseBack: () -> Unit,
    onCourseRetry: () -> Unit,
    onStageRetry: (TrainingCourse) -> Unit,
    modifier: Modifier = Modifier,
    questionState: TrainingQuestionUiState = TrainingQuestionUiState(),
    playbackState: TrainingPlaybackUiState = TrainingPlaybackUiState(),
    onStageClick: (TrainingStage) -> Unit = {},
    onQuestionBack: () -> Unit = {},
    onQuestionPrevious: () -> Unit = {},
    onQuestionNext: () -> Unit = {},
    onQuestionRetry: () -> Unit = {},
    onChoiceAudioClick: (String) -> Unit = {},
    onToggleSequence: () -> Unit = {},
    onToggleIdentificationPrompt: () -> Unit = {},
    onIdentificationChoice: (Int) -> Unit = {},
    onCompleteAuditoryChoice: () -> Unit = {},
    onTogglePracticePrompt: () -> Unit = {},
    onStartPracticeRecording: () -> Unit = {},
    onStopPracticeRecording: () -> Unit = {},
    onTogglePracticeRecordingPlayback: () -> Unit = {},
    onPlayPracticeGuide: () -> Unit = {},
    onTrainingPermissionDenied: () -> Unit = {},
    onCompletePracticeTraining: () -> Unit = {},
) {
    LaunchedEffect(Unit) { onCoursesVisible() }
    if (questionState.stage != null) {
        TrainingQuestionScreen(
            state = questionState,
            playbackState = playbackState,
            onBack = onQuestionBack,
            onPrevious = onQuestionPrevious,
            onNext = onQuestionNext,
            onRetry = onQuestionRetry,
            onChoiceAudioClick = onChoiceAudioClick,
            onToggleSequence = onToggleSequence,
            onToggleIdentificationPrompt = onToggleIdentificationPrompt,
            onIdentificationChoice = onIdentificationChoice,
            onCompleteAuditory = onCompleteAuditoryChoice,
            onTogglePracticePrompt = onTogglePracticePrompt,
            onStartPracticeRecording = onStartPracticeRecording,
            onStopPracticeRecording = onStopPracticeRecording,
            onTogglePracticeRecordingPlayback = onTogglePracticeRecordingPlayback,
            onPlayPracticeGuide = onPlayPracticeGuide,
            onPermissionDenied = onTrainingPermissionDenied,
            onCompletePractice = onCompletePracticeTraining,
            modifier = modifier,
        )
    } else if (stageState.course != null) {
        TrainingStageList(
            state = stageState,
            showBack = true,
            onBack = onCourseBack,
            onRetry = onStageRetry,
            onStageClick = onStageClick,
            modifier = modifier,
        )
    } else if (expanded) {
        TrainingCourseList(
            state = courseState,
            onRetry = onCourseRetry,
            onCourseClick = onCourseClick,
            columns = GridCells.Adaptive(240.dp),
            modifier = modifier,
        )
    } else {
        TrainingCourseList(
            state = courseState,
            onRetry = onCourseRetry,
            onCourseClick = onCourseClick,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrainingCourseList(
    state: TrainingCourseUiState,
    onRetry: () -> Unit,
    onCourseClick: (TrainingCourse) -> Unit,
    modifier: Modifier,
    columns: GridCells = GridCells.Adaptive(168.dp),
) {
    when {
        !state.hasLoaded || (state.isLoading && state.courses.isEmpty()) -> LoadingState(modifier)
        state.message != null -> MessageState(state.message.text(), onRetry, modifier)
        state.courses.isEmpty() -> CenteredText("暂无训练课程。", modifier)
        else ->
            Column(modifier.fillMaxSize()) {
                Text(
                    text = "我的课程",
                    modifier = Modifier.padding(vertical = YuanyinLayout.inlineSpacing),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = {
                        if (!state.isLoading) {
                            onRetry()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    if (state.courses.size == 1) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = YuanyinLayout.sectionSpacing),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            item(key = state.courses.single().id) {
                                TrainingCourseCard(
                                    course = state.courses.single(),
                                    onClick = { onCourseClick(state.courses.single()) },
                                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = columns,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = YuanyinLayout.sectionSpacing),
                            horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                            verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                        ) {
                            items(state.courses, key = TrainingCourse::id) { course ->
                                TrainingCourseCard(
                                    course = course,
                                    onClick = { onCourseClick(course) },
                                )
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun TrainingCourseCard(
    course: TrainingCourse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("training-course-card-${course.id}"),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        InternalMediaImage(
            imageUrl = course.imageUrl,
            contentDescription = course.title,
            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
        )
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(course.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text(
                "学习进度：${course.learnedStageCount}/${course.totalStageCount}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun TrainingStageList(
    state: TrainingStageUiState,
    showBack: Boolean,
    onBack: () -> Unit,
    onRetry: (TrainingCourse) -> Unit,
    onStageClick: (TrainingStage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val course = state.course
    if (course == null) {
        CenteredText("请选择训练课程。", modifier)
        return
    }
    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回训练课程")
                }
            }
            Text(
                course.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HorizontalDivider()
        when {
            state.isLoading -> LoadingState(Modifier.fillMaxSize())
            state.message != null ->
                MessageState(state.message.text(), { onRetry(course) }, Modifier.fillMaxSize())
            state.catalog == null -> LoadingState(Modifier.fillMaxSize())
            state.catalog.stages.isEmpty() -> CenteredText("该课程暂无训练阶段。", Modifier.fillMaxSize())
            else ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = YuanyinLayout.inlineSpacing),
                    verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                ) {
                    items(state.catalog.stages, key = TrainingStage::id) { stage ->
                        TrainingStageRow(stage, onClick = { onStageClick(stage) })
                    }
                }
        }
    }
}

@Composable
private fun TrainingStageRow(
    stage: TrainingStage,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        enabled = stage.isUnlocked && stage.totalParts > 0,
        modifier = Modifier.fillMaxWidth().testTag("training-stage-row-${stage.id}"),
        shape = RoundedCornerShape(6.dp),
        border =
            if (stage.isUnlocked) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            } else {
                null
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(60.dp)) {
                Image(
                    painter = painterResource(stage.template.badgeResource(stage.isUnlocked)),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),
                )
                Image(
                    painter = painterResource(if (stage.isUnlocked) R.drawable.start else R.drawable.locked),
                    contentDescription = if (stage.isUnlocked) "已解锁" else "已锁定",
                    modifier = Modifier.align(Alignment.BottomEnd).size(20.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stage.title, fontWeight = FontWeight.Medium)
                Text(
                    "已学习 ${stage.learnedTimes} 次 · 共 ${stage.totalParts} 题",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                if (stage.isUnlocked) "可学习" else "未解锁",
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (stage.isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun TrainingQuestionScreen(
    state: TrainingQuestionUiState,
    playbackState: TrainingPlaybackUiState,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onChoiceAudioClick: (String) -> Unit,
    onToggleSequence: () -> Unit,
    onToggleIdentificationPrompt: () -> Unit,
    onIdentificationChoice: (Int) -> Unit,
    onCompleteAuditory: () -> Unit,
    onTogglePracticePrompt: () -> Unit,
    onStartPracticeRecording: () -> Unit,
    onStopPracticeRecording: () -> Unit,
    onTogglePracticeRecordingPlayback: () -> Unit,
    onPlayPracticeGuide: () -> Unit,
    onPermissionDenied: () -> Unit,
    onCompletePractice: () -> Unit,
    modifier: Modifier,
) {
    val stage = state.stage ?: return
    val spoken = state.question?.content as? TrainingQuestionContent.Spoken
    val guided = state.question?.content as? TrainingQuestionContent.Guided
    val spokenLabel =
        when (spoken?.exercise) {
            SpokenExercise.Strength -> "声强"
            SpokenExercise.Sentence -> "句子"
            SpokenExercise.Rotation -> "轮转发音"
            null -> null
        }
    val isAuditoryDiscrimination = stage.template == StageTemplate.AuditoryDiscrimination
    val isAuditoryIdentification = stage.template == StageTemplate.AuditoryIdentification
    val isAuditoryChoice = isAuditoryDiscrimination || isAuditoryIdentification
    val isBreathTraining = stage.template == StageTemplate.BreathTraining
    val isDurationTraining = stage.template == StageTemplate.DurationTraining
    val isPitchControl = stage.template == StageTemplate.PitchControl
    val isToneTraining = stage.template == StageTemplate.ToneTraining
    val isPronounceTraining = stage.template == StageTemplate.PronounceTraining
    val isSyllablePronunciation = stage.template == StageTemplate.SyllablePronunciation
    val isWordLearning = stage.template == StageTemplate.WordLearning
    val isNewBreathOne = stage.template == StageTemplate.NewBreathOneTraining
    val isNewBreathTwo = stage.template == StageTemplate.NewBreathTwoTraining
    val isNewBreath = isNewBreathOne || isNewBreathTwo
    val isLocalRecordingPlayback =
        spoken != null || isNewBreath || isPronounceTraining || isSyllablePronunciation || isWordLearning
    val isRecordingPractice =
        isBreathTraining ||
            isDurationTraining ||
            isPitchControl ||
            isToneTraining ||
            isPronounceTraining ||
            isSyllablePronunciation ||
            isWordLearning ||
            isNewBreath
    val hasPracticePrompt = guided?.exampleAudioUrl?.isNotBlank() == true
    var showHelp by rememberSaveable(state.course?.id, stage.id) {
        mutableStateOf((isAuditoryChoice || isRecordingPractice) && stage.learnedTimes == 0)
    }
    if (showHelp && isAuditoryChoice) {
        AuditoryChoiceHelp(
            isIdentification = isAuditoryIdentification,
            onDismiss = { showHelp = false },
        )
    }
    if (showHelp && isBreathTraining) {
        BreathTrainingHelp(onDismiss = { showHelp = false })
    }
    if (showHelp && spoken != null) {
        SpokenTrainingHelp(spoken, onDismiss = { showHelp = false })
    }
    if (showHelp && isDurationTraining && guided != null) {
        DurationTrainingHelp(onDismiss = { showHelp = false })
    }
    if (showHelp && isPitchControl && guided != null) {
        PitchControlHelp(guided.pitchPrompt(), onDismiss = { showHelp = false })
    }
    if (showHelp && isToneTraining) {
        ToneTrainingHelp(onDismiss = { showHelp = false })
    }
    if (showHelp && isPronounceTraining) {
        PronounceTrainingHelp(onDismiss = { showHelp = false })
    }
    if (showHelp && isSyllablePronunciation && guided != null) {
        SyllablePronunciationHelp(onDismiss = { showHelp = false })
    }
    if (showHelp && isWordLearning && guided != null) {
        WordLearningHelp(onDismiss = { showHelp = false })
    }
    if (showHelp && isNewBreath) {
        NewBreathTrainingHelp(onDismiss = { showHelp = false })
    }
    val context = LocalContext.current
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onStartPracticeRecording() else onPermissionDenied()
        }
    val requestPracticeRecording = {
        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            onStartPracticeRecording()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    Column(
        modifier = modifier.fillMaxSize().testTag("training-question-screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回训练阶段")
            }
            Text(
                stage.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isAuditoryChoice || isRecordingPractice) {
                IconButton(onClick = { showHelp = true }) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription =
                            when {
                                spokenLabel != null -> "${spokenLabel}训练帮助"
                                isBreathTraining -> "呼吸训练帮助"
                                isDurationTraining -> "音长训练帮助"
                                isPitchControl -> "音高控制训练帮助"
                                isToneTraining -> "声调训练帮助"
                                isPronounceTraining -> "发音训练帮助"
                                isSyllablePronunciation -> "音节发音训练帮助"
                                isWordLearning -> "词语学习帮助"
                                isNewBreath -> "呼吸动作训练帮助"
                                else -> "听觉分辨帮助"
                            },
                    )
                }
            }
            Text(
                "${state.requestedPage}/${stage.totalParts}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when {
                state.isLoading -> CircularProgressIndicator()
                state.question != null ->
                    QuestionContent(
                        content = state.question.content,
                        enableChoicePlayback = isAuditoryDiscrimination,
                        activeAudioUrl = playbackState.activeUrl.takeIf { playbackState.isActive },
                        onChoiceAudioClick = onChoiceAudioClick,
                        identification = state.identification,
                        onIdentificationChoice = onIdentificationChoice,
                        template = stage.template,
                        practice = state.practice,
                        practiceGuideEnabled =
                            (isDurationTraining || isPitchControl || isToneTraining || isWordLearning) &&
                                (isWordLearning || state.practice.isPromptCompleted) &&
                                !state.practice.isRecording &&
                                !state.practice.isAnalyzing &&
                                !state.isCompleting,
                        onPracticeGuideClick =
                            if (isWordLearning) {
                                onTogglePracticePrompt
                            } else {
                                onPlayPracticeGuide
                            },
                    )
                state.message != null -> MessageState("训练题目加载失败。", onRetry, Modifier.fillMaxSize())
                state.isEmpty -> MessageState("该题资源不存在。", onRetry, Modifier.fillMaxSize())
            }
        }
        if (state.question != null && state.message != null) {
            Text(
                state.message.text(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        } else if (playbackState.hasError) {
            Text(
                "示范音播放失败，请重试。",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        } else if (state.practice.message != null) {
            Text(
                state.practice.message.text(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrevious,
                enabled =
                    !state.isLoading &&
                        !state.practice.isRecording &&
                        !state.practice.isAnalyzing &&
                        state.requestedPage > 1,
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "上一题")
            }
            if (isAuditoryDiscrimination) {
                IconButton(
                    onClick = onToggleSequence,
                    enabled = !state.isLoading && !state.isCompleting && state.question != null,
                ) {
                    if (playbackState.isSequence && playbackState.isPreparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp).testTag("auditory-sequence-buffering"),
                            strokeWidth = 2.dp,
                        )
                    }
                    Icon(
                        if (playbackState.isActive && playbackState.isSequence) {
                            Icons.Default.Stop
                        } else {
                            Icons.Default.PlayArrow
                        },
                        contentDescription =
                            if (playbackState.isActive && playbackState.isSequence) {
                                "停止示范音"
                            } else {
                                "播放全部示范音"
                            },
                    )
                }
            }
            if (isAuditoryIdentification) {
                IconButton(
                    onClick = onToggleIdentificationPrompt,
                    enabled = !state.isLoading && !state.isCompleting && state.question != null,
                ) {
                    Icon(
                        if (state.identification.isPromptPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription =
                            if (state.identification.isPromptPlaying) "停止题干音" else "播放题干音",
                    )
                }
            }
            if (isRecordingPractice && hasPracticePrompt) {
                IconButton(
                    onClick = onTogglePracticePrompt,
                    enabled = !state.practice.isRecording && !state.practice.isAnalyzing && !state.isCompleting,
                ) {
                    Icon(
                        if (state.practice.isPromptPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription =
                            when {
                                state.practice.isPromptPlaying ->
                                    when {
                                        isBreathTraining -> "停止呼吸提示音"
                                        isPitchControl -> "停止音高提示音"
                                        isToneTraining -> "停止声调提示音"
                                        isWordLearning -> "停止词语标准音"
                                        else -> "停止音长提示音"
                                    }
                                state.practice.isPromptCompleted ->
                                    when {
                                        isBreathTraining -> "重播呼吸提示音"
                                        isPitchControl -> "重播音高提示音"
                                        isToneTraining -> "重播声调提示音"
                                        isWordLearning -> "重播词语标准音"
                                        else -> "重播音长提示音"
                                    }
                                else ->
                                    when {
                                        isBreathTraining -> "播放呼吸提示音"
                                        isPitchControl -> "播放音高提示音"
                                        isToneTraining -> "播放声调提示音"
                                        isWordLearning -> "播放词语标准音"
                                        else -> "播放音长提示音"
                                    }
                            },
                    )
                }
            }
            if (isRecordingPractice) {
                if (isLocalRecordingPlayback) {
                    IconButton(
                        onClick = onTogglePracticeRecordingPlayback,
                        enabled =
                            state.practice.hasRecorded &&
                                !state.practice.isRecording &&
                                !state.practice.isAnalyzing &&
                                !state.isCompleting,
                    ) {
                        Icon(
                            if (state.practice.isRecordingPlaybackPlaying) {
                                Icons.Default.Stop
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription =
                                if (state.practice.isRecordingPlaybackPlaying) {
                                    "停止本地录音"
                                } else {
                                    "播放本地录音"
                                },
                        )
                    }
                }
                IconButton(
                    onClick = if (state.practice.isRecording) onStopPracticeRecording else requestPracticeRecording,
                    enabled =
                        state.question != null &&
                            !state.isCompleting &&
                            !state.practice.isAnalyzing &&
                            (state.practice.isRecording || state.practice.isPromptCompleted || isWordLearning),
                ) {
                    Icon(
                        if (state.practice.isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription =
                            when {
                                spokenLabel != null && state.practice.isRecording -> "停止${spokenLabel}录音"
                                spokenLabel != null -> "开始${spokenLabel}录音"
                                state.practice.isRecording && isBreathTraining -> "停止呼吸录音"
                                state.practice.isRecording && isNewBreath -> "停止呼吸动作录音"
                                state.practice.isRecording && isPitchControl -> "停止音高录音"
                                state.practice.isRecording && isToneTraining -> "停止声调录音"
                                state.practice.isRecording && isPronounceTraining -> "停止发音录音"
                                state.practice.isRecording && isSyllablePronunciation -> "停止音节录音"
                                state.practice.isRecording && isWordLearning -> "停止词语录音"
                                state.practice.isRecording -> "停止音长录音"
                                isBreathTraining -> "开始呼吸录音"
                                isNewBreath -> "开始呼吸动作录音"
                                isPitchControl -> "开始音高录音"
                                isToneTraining -> "开始声调录音"
                                isPronounceTraining -> "开始发音录音"
                                isSyllablePronunciation -> "开始音节录音"
                                isWordLearning -> "开始词语录音"
                                else -> "开始音长录音"
                            },
                    )
                }
            }
            if (isAuditoryChoice && state.requestedPage == stage.totalParts) {
                IconButton(
                    onClick = onCompleteAuditory,
                    enabled = !state.isLoading && !state.isCompleting && state.question != null,
                ) {
                    if (state.isCompleting) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Default.Check,
                            contentDescription =
                                if (isAuditoryIdentification) {
                                    "完成听觉辨识训练"
                                } else {
                                    "完成听觉分辨训练"
                                },
                        )
                    }
                }
            } else if (isRecordingPractice && state.requestedPage == stage.totalParts) {
                IconButton(
                    onClick = onCompletePractice,
                    enabled =
                        !state.isLoading &&
                            !state.isCompleting &&
                            !state.practice.isRecording &&
                            !state.practice.isAnalyzing &&
                            state.question != null &&
                            (!isLocalRecordingPlayback || state.practice.hasRecorded) &&
                            (!isPitchControl || state.practice.hasRecorded) &&
                            (!isToneTraining || state.practice.hasRecorded),
                ) {
                    if (state.isCompleting) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Default.Check,
                            contentDescription =
                                when {
                                    spokenLabel != null -> "完成${spokenLabel}训练"
                                    isBreathTraining -> "完成呼吸训练"
                                    isNewBreathOne -> "完成呼吸动作训练"
                                    isNewBreathTwo -> "完成深呼吸训练"
                                    isPitchControl -> "完成音高控制训练"
                                    isToneTraining -> "完成声调训练"
                                    isPronounceTraining -> "完成发音训练"
                                    isSyllablePronunciation -> "完成音节发音训练"
                                    isWordLearning -> "完成词语学习"
                                    else -> "完成音长训练"
                                },
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = onNext,
                    enabled =
                        !state.isLoading &&
                            !state.practice.isRecording &&
                            !state.practice.isAnalyzing &&
                            (!isNewBreathTwo || state.practice.hasRecorded) &&
                            (!isPitchControl || state.practice.hasRecorded) &&
                            (!isToneTraining || state.practice.hasRecorded) &&
                            (!isPronounceTraining || state.practice.hasRecorded) &&
                            (!isSyllablePronunciation || state.practice.hasRecorded) &&
                            (!isWordLearning || state.practice.hasRecorded) &&
                            state.requestedPage < stage.totalParts,
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "下一题")
                }
            }
        }
    }
}

@Composable
private fun QuestionContent(
    content: TrainingQuestionContent,
    enableChoicePlayback: Boolean,
    activeAudioUrl: String?,
    onChoiceAudioClick: (String) -> Unit,
    identification: TrainingIdentificationUiState,
    onIdentificationChoice: (Int) -> Unit,
    template: StageTemplate,
    practice: TrainingPracticeUiState,
    practiceGuideEnabled: Boolean,
    onPracticeGuideClick: () -> Unit,
) {
    when (content) {
        is TrainingQuestionContent.Spoken -> SpokenTrainingContent(content, practice)
        is TrainingQuestionContent.Choice ->
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 600.dp
                val columnCount =
                    when {
                        !isWide -> 1
                        maxWidth >= 1_000.dp -> content.options.size.coerceIn(1, 4)
                        else -> content.options.size.coerceIn(1, 2)
                    }
                val rowCount = ((content.options.size + columnCount - 1) / columnCount).coerceAtLeast(1)
                val horizontalBudget =
                    (
                        maxWidth - YuanyinLayout.sectionSpacing * 2 -
                            YuanyinLayout.inlineSpacing * (columnCount - 1)
                    ) / columnCount
                val verticalBudget =
                    (
                        (
                            maxHeight - YuanyinLayout.sectionSpacing * 2 -
                                YuanyinLayout.inlineSpacing * (rowCount - 1)
                        ) / rowCount - 52.dp
                    ).coerceAtLeast(150.dp)
                val wideCardWidth = minOf(360.dp, horizontalBudget, verticalBudget).coerceAtLeast(150.dp)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columnCount),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(YuanyinLayout.sectionSpacing),
                    horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                    verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                ) {
                    items(content.options, key = { it.id }) { option ->
                        val isIdentification = content.feedback != null
                        val active =
                            if (isIdentification) {
                                identification.selectedOptionId == option.id
                            } else {
                                activeAudioUrl == option.audioUrl
                            }
                        val feedbackVideo =
                            identification.successFeedbackVideoUrl.takeIf {
                                isIdentification && identification.selectedOptionId == option.id
                            }
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Card(
                                onClick = {
                                    if (isIdentification) {
                                        onIdentificationChoice(
                                            option.id,
                                        )
                                    } else {
                                        onChoiceAudioClick(option.audioUrl)
                                    }
                                },
                                modifier =
                                    (if (isWide) Modifier.width(wideCardWidth) else Modifier.fillMaxWidth())
                                        .testTag("training-choice-${option.id}"),
                                enabled =
                                    if (isIdentification) {
                                        identification.isSelectionEnabled
                                    } else {
                                        enableChoicePlayback && option.audioUrl.isNotBlank()
                                    },
                                shape = RoundedCornerShape(6.dp),
                                border =
                                    if (active) {
                                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        null
                                    },
                            ) {
                                Box {
                                    if (feedbackVideo != null) {
                                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                            identification.successFeedbackPosterUrl
                                                ?.takeIf(String::isNotBlank)
                                                ?.let { posterUrl ->
                                                    InternalMediaImage(
                                                        imageUrl = posterUrl,
                                                        contentDescription = "正确反馈海报",
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }
                                            InternalMediaVideo(
                                                videoUrl = feedbackVideo,
                                                mediaDescription = "正确反馈动画",
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    } else {
                                        InternalMediaImage(
                                            imageUrl = option.imageUrl,
                                            contentDescription = option.label,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                        )
                                    }
                                    if (active) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Text(
                                    option.label,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
            }
        is TrainingQuestionContent.Guided -> {
            var guideVideoStarted by rememberSaveable(content.animationUrl) { mutableStateOf(false) }
            val isDuration = template == StageTemplate.DurationTraining
            val isPitch = template == StageTemplate.PitchControl
            val isTone = template == StageTemplate.ToneTraining
            val isPronounce = template == StageTemplate.PronounceTraining
            val isSyllable = template == StageTemplate.SyllablePronunciation
            val isWord = template == StageTemplate.WordLearning
            val isPronunciationPractice = isPronounce || isSyllable
            LaunchedEffect(practice.isRecording) {
                if (practice.isRecording && isPronunciationPractice) guideVideoStarted = false
            }
            val hasImageGuideAudio = isDuration || isPitch || isTone || isWord
            val primaryPrompt =
                if (isPronounce) {
                    "发音 ${content.title}"
                } else if (isSyllable) {
                    "音节 ${content.title}"
                } else if (isWord && content.title == "点击录音按钮，朗读图片右侧词语") {
                    "点击麦克风，朗读下面的词语"
                } else if (isPitch) {
                    content.pitchPrompt()
                } else if (hasImageGuideAudio) {
                    content.promptWithoutPlaybackHint().replace("发音/", "发音 /")
                } else {
                    content.title
                }
            val supportingPrompt =
                if (isWord) {
                    content.instruction
                } else if (hasImageGuideAudio) {
                    "点击图片播放标准音"
                } else {
                    content.instruction
                }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(YuanyinLayout.sectionSpacing),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
            ) {
                item {
                    Column(
                        modifier =
                            Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .testTag("guided-instruction-block")
                                .then(
                                    if (isWord) {
                                        Modifier.clickable(
                                            enabled = practiceGuideEnabled,
                                            onClickLabel = "播放词语标准音",
                                            onClick = onPracticeGuideClick,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            primaryPrompt,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (supportingPrompt.isNotBlank()) {
                            Text(
                                supportingPrompt,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = if (hasImageGuideAudio) TextAlign.Center else TextAlign.Start,
                                style =
                                    if (hasImageGuideAudio) {
                                        MaterialTheme.typography.bodyMedium
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item {
                    if (isPronunciationPractice) {
                        PronunciationGuideMedia(
                            content = content,
                            syllable = isSyllable,
                            videoStarted = guideVideoStarted,
                            videoEnabled = !practice.isRecording && !practice.isAnalyzing,
                            onStartVideo = { guideVideoStarted = true },
                            modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        )
                    } else {
                        Box(
                            Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .aspectRatio(
                                    if (
                                        template == StageTemplate.DurationTraining ||
                                        template in NEW_BREATH_TEMPLATES
                                    ) {
                                        16f / 9f
                                    } else {
                                        4f / 3f
                                    },
                                ).testTag("guided-media")
                                .then(
                                    if (hasImageGuideAudio) {
                                        Modifier
                                            .clickable(
                                                enabled = practiceGuideEnabled,
                                                onClickLabel =
                                                    when {
                                                        isPitch -> "播放音高标准音"
                                                        isTone -> "播放声调标准音"
                                                        isWord -> "播放词语标准音"
                                                        else -> "播放音长标准音"
                                                    },
                                                onClick = onPracticeGuideClick,
                                            )
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            when {
                                template == StageTemplate.BreathTraining &&
                                    practice.breathTriggered &&
                                    practice.hasRecorded &&
                                    !practice.isRecording ->
                                    InternalMediaVideo(
                                        videoUrl = content.animationUrl,
                                        mediaDescription = "呼吸训练达标动画",
                                        modifier = Modifier.fillMaxSize(),
                                        repeat = false,
                                    )
                                template == StageTemplate.DurationTraining && practice.durationSeconds != null ->
                                    key(practice.durationFeedbackSequence) {
                                        InternalMediaVideo(
                                            videoUrl = content.animationUrl,
                                            mediaDescription = "音长训练反馈动画",
                                            modifier = Modifier.fillMaxSize(),
                                            repeat = false,
                                            maxPlaybackDurationMillis =
                                                (practice.durationSeconds * 1_000).roundToLong().coerceAtLeast(1),
                                        )
                                    }
                                template == StageTemplate.PitchControl && practice.pitchFeedbackSeconds != null ->
                                    key(practice.pitchFeedbackSequence) {
                                        InternalMediaVideo(
                                            videoUrl = content.animationUrl,
                                            mediaDescription = "音高控制反馈动画",
                                            modifier = Modifier.fillMaxSize(),
                                            repeat = false,
                                            maxPlaybackDurationMillis =
                                                (practice.pitchFeedbackSeconds * 1_000)
                                                    .roundToLong()
                                                    .coerceAtLeast(1),
                                        )
                                    }
                                template == StageTemplate.ToneTraining && practice.isToneCorrect == true ->
                                    key(practice.toneFeedbackSequence) {
                                        InternalMediaVideo(
                                            videoUrl = content.animationUrl,
                                            mediaDescription = "声调训练正确反馈动画",
                                            modifier = Modifier.fillMaxSize(),
                                            repeat = false,
                                        )
                                    }
                                template in NEW_BREATH_TEMPLATES && guideVideoStarted ->
                                    InternalMediaVideo(
                                        videoUrl = content.animationUrl,
                                        mediaDescription = "呼吸动作指导视频",
                                        modifier = Modifier.fillMaxSize(),
                                        muted = false,
                                        repeat = false,
                                        showControls = true,
                                    )
                                template in NEW_BREATH_TEMPLATES -> {
                                    InternalMediaImage(
                                        imageUrl = content.posterUrl.ifBlank { content.imageUrl },
                                        contentDescription = content.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                    )
                                    IconButton(
                                        onClick = { guideVideoStarted = true },
                                        enabled = content.animationUrl.isNotBlank(),
                                        modifier = Modifier.align(Alignment.Center).size(64.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "播放动作指导视频",
                                            modifier = Modifier.size(40.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                else ->
                                    InternalMediaImage(
                                        imageUrl = content.imageUrl.ifBlank { content.posterUrl },
                                        contentDescription = content.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                    )
                            }
                        }
                    }
                }
                if (
                    template == StageTemplate.BreathTraining ||
                    template == StageTemplate.DurationTraining ||
                    template == StageTemplate.PitchControl ||
                    template == StageTemplate.ToneTraining ||
                    template == StageTemplate.PronounceTraining ||
                    template == StageTemplate.SyllablePronunciation ||
                    template == StageTemplate.WordLearning ||
                    template in NEW_BREATH_TEMPLATES
                ) {
                    item {
                        when {
                            practice.isRecording -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        if (template != StageTemplate.DurationTraining) {
                                            "录音中，最长10秒"
                                        } else {
                                            "录音中，最长5秒"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    LinearProgressIndicator(
                                        progress = { practice.inputLevelPercent / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            practice.isAnalyzing ->
                                Text(
                                    when {
                                        template in NEW_BREATH_TEMPLATES -> "正在检测有效声音..."
                                        template == StageTemplate.PronounceTraining -> "正在检测有效声音..."
                                        template == StageTemplate.SyllablePronunciation -> "正在检测有效声音..."
                                        template == StageTemplate.WordLearning -> "正在检测有效声音..."
                                        template == StageTemplate.PitchControl -> "正在分析音高..."
                                        template == StageTemplate.ToneTraining -> "正在分析声调..."
                                        else -> "正在分析音长..."
                                    },
                                )
                            template == StageTemplate.BreathTraining && practice.breathTriggered ->
                                Text("已达到训练标准")
                            template == StageTemplate.DurationTraining && practice.durationSeconds != null ->
                                Text(
                                    "检测音长 ${String.format(Locale.ROOT, "%.1f", practice.durationSeconds)} 秒",
                                )
                            template == StageTemplate.PitchControl && practice.pitchHz != null ->
                                Text("检测音高 ${String.format(Locale.ROOT, "%.1f", practice.pitchHz)} Hz")
                            template == StageTemplate.ToneTraining && practice.detectedTone != null ->
                                Text(
                                    "检测为第${practice.detectedTone.chineseToneOrdinal()}声，" +
                                        if (practice.isToneCorrect == true) "发音正确" else "请再试一次",
                                )
                            template in LOCAL_RECORDING_PLAYBACK_TEMPLATES && practice.isRecordingPlaybackPlaying ->
                                Text("正在播放本地录音")
                            template in LOCAL_RECORDING_PLAYBACK_TEMPLATES && practice.hasRecorded ->
                                Text("录音有效，可播放确认")
                            practice.hasRecorded -> Text("本题录音已完成")
                            template == StageTemplate.WordLearning -> Text("播放标准音或点击麦克风朗读当前词语")
                            !practice.isPromptCompleted -> Text("请等待提示音播放完成")
                            template == StageTemplate.BreathTraining -> Text("点击麦克风并持续吹气")
                            template in NEW_BREATH_TEMPLATES -> Text("点击麦克风开始录音")
                            template == StageTemplate.PronounceTraining -> Text("观看指导视频后，点击麦克风练习发音")
                            template == StageTemplate.SyllablePronunciation ->
                                Text("观看指导视频后，点击麦克风练习音节发音")
                            template == StageTemplate.PitchControl -> Text("请按上方提示发音，录音后可查看音高")
                            template == StageTemplate.ToneTraining -> Text("点击麦克风，按照图片中的拼音发音")
                            else -> Text("点击麦克风并尽可能持续发音")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpokenTrainingContent(
    content: TrainingQuestionContent.Spoken,
    practice: TrainingPracticeUiState,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(YuanyinLayout.sectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YuanyinLayout.sectionSpacing, Alignment.CenterVertically),
    ) {
        item {
            Text(
                content.phrase,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
        item { Text(content.instruction, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
        item {
            when {
                practice.isRecording -> {
                    Text("正在录音，点击停止按钮结束")
                    LinearProgressIndicator(
                        progress = { practice.inputLevelPercent / 100f },
                        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    )
                }
                practice.isAnalyzing -> Text("正在分析录音…")
                practice.strength != null ->
                    Text("本次声强读数 ${String.format(Locale.ROOT, "%.1f", practice.strength)}")
                practice.hasRecorded -> Text("已检测到声音，可以回放本次录音")
            }
        }
    }
}

@Composable
private fun SpokenTrainingHelp(
    content: TrainingQuestionContent.Spoken,
    onDismiss: () -> Unit,
) {
    val seconds = if (content.exercise == SpokenExercise.Strength) 5 else 10
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "${content.instruction}\n\n录音将在 $seconds 秒后自动结束，也可以点击停止按钮提前结束。" +
                    "检测到有效声音后，可以回放录音或完成训练。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

@Composable
private fun PronunciationGuideMedia(
    content: TrainingQuestionContent.Guided,
    syllable: Boolean,
    videoStarted: Boolean,
    videoEnabled: Boolean,
    onStartVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagPrefix = if (syllable) "syllable" else "pronounce"
    val videoDescription = if (syllable) "音节指导视频" else "发音指导视频"
    BoxWithConstraints(modifier.testTag("$tagPrefix-guide-media")) {
        if (maxWidth >= 700.dp) {
            val paneHeight = (maxWidth * 0.4f).coerceIn(240.dp, 360.dp)
            Row(
                modifier = Modifier.fillMaxWidth().height(paneHeight),
                horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
            ) {
                if (syllable) {
                    SyllableTextPane(content, Modifier.weight(1f).fillMaxSize())
                } else {
                    PronounceImagePane(content, Modifier.weight(1f).fillMaxSize())
                }
                PronunciationVideoPane(
                    content = content,
                    tagPrefix = tagPrefix,
                    videoDescription = videoDescription,
                    videoStarted = videoStarted,
                    videoEnabled = videoEnabled,
                    onStartVideo = onStartVideo,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
            ) {
                if (syllable) {
                    SyllableTextPane(content, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                } else {
                    PronounceImagePane(content, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                }
                PronunciationVideoPane(
                    content = content,
                    tagPrefix = tagPrefix,
                    videoDescription = videoDescription,
                    videoStarted = videoStarted,
                    videoEnabled = videoEnabled,
                    onStartVideo = onStartVideo,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                )
            }
        }
    }
}

@Composable
private fun SyllableTextPane(
    content: TrainingQuestionContent.Guided,
    modifier: Modifier,
) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .testTag("syllable-text"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = content.title,
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun PronounceImagePane(
    content: TrainingQuestionContent.Guided,
    modifier: Modifier,
) {
    Box(modifier.clip(RoundedCornerShape(6.dp)).testTag("pronounce-image")) {
        InternalMediaImage(
            imageUrl = content.imageUrl,
            contentDescription = "发音示意图 ${content.title}",
            modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
    }
}

@Composable
private fun PronunciationVideoPane(
    content: TrainingQuestionContent.Guided,
    tagPrefix: String,
    videoDescription: String,
    videoStarted: Boolean,
    videoEnabled: Boolean,
    onStartVideo: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier.clip(RoundedCornerShape(6.dp)).testTag("$tagPrefix-video")) {
        if (videoStarted) {
            InternalMediaVideo(
                videoUrl = content.animationUrl,
                mediaDescription = videoDescription,
                modifier = Modifier.fillMaxSize(),
                muted = false,
                repeat = false,
                showControls = true,
            )
        } else {
            InternalMediaImage(
                imageUrl = content.posterUrl.ifBlank { content.imageUrl },
                contentDescription = "${videoDescription}封面",
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            )
            IconButton(
                onClick = onStartVideo,
                enabled = videoEnabled && content.animationUrl.isNotBlank(),
                modifier = Modifier.align(Alignment.Center).size(64.dp),
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "播放$videoDescription",
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun BreathTrainingHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "等待领读音频播放结束，点击录音按钮开始录音并尽可能持续吹气。\n\n" +
                    "录音按钮变为停止图标时表示正在录音，可再次点击停止；未手动停止时，录音将在10秒后自动结束。\n\n" +
                    "当吹气达到训练标准时，会播放动作动画并自动停止录音。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

@Composable
private fun DurationTrainingHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "等待领读音频播放结束，点击录音按钮开始录音并尽可能持续发音。\n\n" +
                    "录音按钮变为停止图标时表示正在录音，可再次点击停止；未手动停止时，录音将在5秒后自动结束。\n\n" +
                    "录音结束后，树的生长时间会反馈本次发音的音长。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

private fun TrainingQuestionContent.Guided.promptWithoutPlaybackHint(): String =
    title.substringBefore("，点击图片播放标准音").substringBefore(",点击图片播放标准音").trim()

private fun TrainingQuestionContent.Guided.pitchPrompt(): String =
    promptWithoutPlaybackHint().replace("并发音", "并发音 ").trim()

@Composable
private fun PitchControlHelp(
    prompt: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "等领读音频播放结束后，$prompt。点击图片可播放标准音。\n\n" +
                    "录音时可点击停止按钮。录音最长 10 秒。\n\n" +
                    "录音结束后，画面动画会反馈本次发音的音高。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

@Composable
private fun ToneTrainingHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "等待领读音频播放结束，再点击麦克风并按照图片中的拼音发音；点击图片可播放标准音。\n\n" +
                    "录音按钮变为停止图标时表示正在录音，可再次点击停止；未手动停止时，录音将在10秒后自动结束。\n\n" +
                    "发音正确会播放鼓励音并启动小火车；发音不正确会播放提示音，可重新录制后再继续。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

@Composable
private fun PronounceTrainingHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "根据带声发音指导视频学习画面中的音节，点击视频上的播放按钮可查看口型和听取示范。\n\n" +
                    "点击麦克风开始录音，可手动停止；未手动停止时，录音将在10秒后自动结束。\n\n" +
                    "录音结束后会检测有效声音，检测通过后可播放本地录音。每一题都需要重新录制。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

@Composable
private fun SyllablePronunciationHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "根据带声音节指导视频学习画面中的音节，点击视频上的播放按钮可听取标准发音。\n\n" +
                    "点击麦克风开始录音，可手动停止；未手动停止时，录音将在10秒后自动结束。\n\n" +
                    "录音结束后会检测有效声音，检测通过后可播放本地录音。每一题都需要重新录制。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

@Composable
private fun WordLearningHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "点击图片或文字播放标准发音，再点击麦克风朗读当前词语。\n\n" +
                    "录音按钮变为停止图标时表示正在录音，可手动停止；未手动停止时，录音将在10秒后自动结束。\n\n" +
                    "录音结束后会检测有效声音，检测通过后可播放本地录音。每一题都需要重新录制。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

private fun Int.chineseToneOrdinal(): String =
    when (this) {
        1 -> "一"
        2 -> "二"
        3 -> "三"
        4 -> "四"
        else -> toString()
    }

@Composable
private fun NewBreathTrainingHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                "点击图片播放动作指导视频，根据视频提示完成动作后，点击录音按钮开始录音。\n\n" +
                    "录音最长10秒，可手动停止。录音结束后会先检测有效声音；静音或分析失败时需要重新录制。\n\n" +
                    "检测通过后可播放本地录音，确认后完成本题。",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

private val NEW_BREATH_TEMPLATES =
    setOf(
        StageTemplate.NewBreathOneTraining,
        StageTemplate.NewBreathTwoTraining,
    )

private val LOCAL_RECORDING_PLAYBACK_TEMPLATES =
    NEW_BREATH_TEMPLATES +
        StageTemplate.PronounceTraining +
        StageTemplate.SyllablePronunciation +
        StageTemplate.WordLearning

@Composable
private fun AuditoryChoiceHelp(
    isIdentification: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Text(
                if (isIdentification) {
                    "先点击播放按钮听题干音。播放完成后，可点击屏幕中的任一图片；应用会先播放该图片对应的发音，再播放正确或错误提示音。\n\n" +
                        "学习后点击下一题继续；需要返回时点击上一题。最后一页点击完成即可结束本次学习。"
                } else {
                    "点击播放按钮可依次播放屏幕中两个字的示范音，也可以点击单张图片播放对应示范音。\n\n" +
                        "学习后点击下一题继续；需要返回时点击上一题。最后一页点击完成即可结束本次学习。"
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("知道了") }
        },
    )
}

@Composable
private fun LoadingState(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun CenteredText(
    text: String,
    modifier: Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MessageState(
    text: String,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onRetry, modifier = Modifier.padding(top = YuanyinLayout.inlineSpacing)) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("重试", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private fun TrainingMessage.text(): String =
    when (this) {
        TrainingMessage.Offline -> "当前网络不可用。"
        TrainingMessage.Timeout -> "训练课程加载超时。"
        TrainingMessage.InvalidResponse -> "训练课程数据异常。"
        TrainingMessage.UnsupportedTemplate -> "课程包含当前版本不支持的训练类型。"
        TrainingMessage.CompletionFailed -> "训练完成记录提交失败。"
        TrainingMessage.Unexpected -> "训练课程加载失败。"
    }

private fun TrainingPracticeMessage.text(): String =
    when (this) {
        TrainingPracticeMessage.CompletePromptFirst -> "请等待提示音播放完成。"
        TrainingPracticeMessage.PermissionDenied -> "需要麦克风权限才能开始录音。"
        TrainingPracticeMessage.RecordingBusy -> "麦克风正在被其他录音任务使用。"
        TrainingPracticeMessage.RecordingUnavailable -> "当前无法开始录音，请重试。"
        TrainingPracticeMessage.RecordingInterrupted -> "录音已中断，请重新录音。"
        TrainingPracticeMessage.FileError -> "录音文件处理失败，请重试。"
        TrainingPracticeMessage.AnalysisFailed -> "录音分析失败，请重新录音。"
        TrainingPracticeMessage.SilenceDetected -> "未检测到有效声音，请重新录音。"
        TrainingPracticeMessage.RecordingPlaybackFailed -> "录音播放失败，请重新录音。"
        TrainingPracticeMessage.PromptPlaybackFailed -> "提示音播放失败，请重试。"
    }

private fun StageTemplate.badgeResource(unlocked: Boolean): Int =
    if (unlocked) {
        when (this) {
            StageTemplate.AuditoryDiscrimination,
            StageTemplate.AuditoryIdentification,
            StageTemplate.SoundEvaluation,
            -> R.drawable.stage_badge_orange
            StageTemplate.BreathTraining,
            StageTemplate.DurationTraining,
            StageTemplate.NewBreathOneTraining,
            StageTemplate.NewBreathTwoTraining,
            StageTemplate.DurationEvaluation,
            -> R.drawable.stage_badge_teal
            StageTemplate.PitchControl,
            StageTemplate.PitchEvaluation,
            -> R.drawable.stage_badge_green
            StageTemplate.PronounceTraining,
            StageTemplate.SyllablePronunciation,
            -> R.drawable.stage_badge_periwinkle
            StageTemplate.ToneTraining,
            StageTemplate.CurrentEvaluationResult,
            StageTemplate.FluencyEvaluation,
            StageTemplate.QualityEvaluationUp,
            -> R.drawable.stage_badge_cyan
            StageTemplate.WordLearning,
            StageTemplate.ClearEvaluation,
            StageTemplate.QualityEvaluationDown,
            -> R.drawable.stage_badge_purple
        }
    } else {
        when (this) {
            StageTemplate.PronounceTraining,
            StageTemplate.SyllablePronunciation,
            -> R.drawable.stage_locked_periwinkle
            StageTemplate.PitchControl,
            StageTemplate.ToneTraining,
            StageTemplate.CurrentEvaluationResult,
            StageTemplate.FluencyEvaluation,
            StageTemplate.PitchEvaluation,
            StageTemplate.QualityEvaluationUp,
            StageTemplate.SoundEvaluation,
            -> R.drawable.stage_locked_cyan
            else -> R.drawable.stage_locked_purple
        }
    }
