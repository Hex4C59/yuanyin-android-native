package com.yuanyin.children.training.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.yuanyin.children.core.stage.StageTemplate
import com.yuanyin.children.training.model.SpokenExercise
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestionContent
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.InternalMediaVideo
import com.yuanyin.children.ui.QuestionActionBar
import com.yuanyin.children.ui.QuestionActionTone
import com.yuanyin.children.ui.YuanyinLayout
import com.yuanyin.children.ui.theme.OnSuccessContainer
import com.yuanyin.children.ui.theme.SuccessContainer
import com.yuanyin.children.ui.theme.SuccessGreen
import com.yuanyin.children.ui.theme.YuanyinMotion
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
    selectedFilter: TrainingCourseFilter = TrainingCourseFilter.All,
    showCompactFilterRow: Boolean = false,
    onFilterSelected: (TrainingCourseFilter) -> Unit = {},
) {
    LaunchedEffect(Unit) { onCoursesVisible() }
    val level =
        when {
            questionState.stage != null -> 2
            stageState.course != null -> 1
            else -> 0
        }
    AnimatedContent(
        targetState = level,
        transitionSpec = { YuanyinMotion.hierarchyTransition(forward = targetState > initialState) },
        modifier = modifier,
        label = "training-hierarchy",
    ) { activeLevel ->
        when {
            activeLevel == 2 && questionState.stage != null ->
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
                    modifier = Modifier.fillMaxSize(),
                )
            activeLevel == 1 && stageState.course != null ->
                TrainingStageList(
                    state = stageState,
                    expanded = expanded,
                    showBack = true,
                    onBack = onCourseBack,
                    onRetry = onStageRetry,
                    onStageClick = onStageClick,
                    modifier = Modifier.fillMaxSize(),
                )
            expanded ->
                TrainingCourseList(
                    state = courseState,
                    selectedFilter = selectedFilter,
                    showCompactFilterRow = false,
                    onFilterSelected = onFilterSelected,
                    onRetry = onCourseRetry,
                    onCourseClick = onCourseClick,
                    columns = GridCells.Adaptive(280.dp),
                    modifier = Modifier.fillMaxSize(),
                )
            else ->
                TrainingCourseList(
                    state = courseState,
                    selectedFilter = selectedFilter,
                    showCompactFilterRow = showCompactFilterRow,
                    onFilterSelected = onFilterSelected,
                    onRetry = onCourseRetry,
                    onCourseClick = onCourseClick,
                    columns = GridCells.Adaptive(260.dp),
                    modifier = Modifier.fillMaxSize(),
                )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrainingCourseList(
    state: TrainingCourseUiState,
    selectedFilter: TrainingCourseFilter,
    showCompactFilterRow: Boolean,
    onFilterSelected: (TrainingCourseFilter) -> Unit,
    onRetry: () -> Unit,
    onCourseClick: (TrainingCourse) -> Unit,
    modifier: Modifier,
    columns: GridCells = GridCells.Adaptive(260.dp),
) {
    when {
        !state.hasLoaded || (state.isLoading && state.courses.isEmpty()) -> LoadingState(modifier)
        state.message != null -> MessageState(state.message.text(), onRetry, modifier)
        state.courses.isEmpty() -> CenteredText("暂无训练课程。", modifier)
        else -> {
            val filteredCourses = filterTrainingCourses(state.courses, selectedFilter)
            val filters = availableTrainingCourseFilters(state.courses)
            Column(modifier.fillMaxSize()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "我的课程",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "选择一门课程开始今日言语发音练习",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        val badgeText =
                            if (selectedFilter == TrainingCourseFilter.All) {
                                "全部 ${state.courses.size} 门"
                            } else {
                                "${selectedFilter.label} ${filteredCourses.size} 门"
                            }
                        Text(
                            text = badgeText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (showCompactFilterRow && filters.size > 1) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filters, key = { it.first.name }) { (filter, count) ->
                            val active = filter == selectedFilter
                            Surface(
                                onClick = { onFilterSelected(filter) },
                                shape = CircleShape,
                                color =
                                    if (active) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                border =
                                    BorderStroke(
                                        1.dp,
                                        if (active) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        },
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color =
                                            if (active) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color =
                                            if (active) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = {
                        if (!state.isLoading) {
                            onRetry()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    when {
                        filteredCourses.isEmpty() ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "当前筛选下暂无课程",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (selectedFilter != TrainingCourseFilter.All) {
                                        OutlinedButton(onClick = { onFilterSelected(TrainingCourseFilter.All) }) {
                                            Text("查看全部课程")
                                        }
                                    }
                                }
                            }
                        filteredCourses.size == 1 ->
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 4.dp, bottom = YuanyinLayout.sectionSpacing),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                item(key = filteredCourses.single().id) {
                                    TrainingCourseCard(
                                        course = filteredCourses.single(),
                                        onClick = { onCourseClick(filteredCourses.single()) },
                                        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                                    )
                                }
                            }
                        else ->
                            LazyVerticalGrid(
                                columns = columns,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 4.dp, bottom = YuanyinLayout.sectionSpacing),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                items(filteredCourses, key = TrainingCourse::id) { course ->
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
}

@Composable
private fun TrainingCourseCard(
    course: TrainingCourse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visual = resolveTrainingCourseVisual(course)
    val progress =
        if (course.totalStageCount > 0) {
            (course.learnedStageCount.toFloat() / course.totalStageCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val inProgress = progress > 0f && progress < 1f
    val scheme = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("training-course-card-${course.id}"),
        shape = RoundedCornerShape(16.dp),
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (inProgress) {
                        scheme.primary.copy(alpha = 0.45f)
                    } else {
                        scheme.outlineVariant.copy(alpha = 0.65f)
                    },
            ),
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLowest),
    ) {
        CourseArtworkBanner(
            title = course.title,
            visual = visual,
            aspectRatio = 16f / 9f,
            compactBubble = false,
        )
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = course.title,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = scheme.surfaceContainerLow,
                ) {
                    Text(
                        text = visual.categoryLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(scheme.primary),
                        )
                    }
                }
                Text(
                    text = "${course.learnedStageCount}/${course.totalStageCount}",
                    color = if (inProgress) scheme.primary else scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (inProgress) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun TrainingStageList(
    state: TrainingStageUiState,
    expanded: Boolean,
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
    val visual = resolveTrainingCourseVisual(course)
    val stages = state.catalog?.stages
    val totalStageCount = stages?.size ?: course.totalStageCount
    val learnedStageCount =
        stages?.count { it.learnedTimes > 0 } ?: course.learnedStageCount.coerceAtMost(totalStageCount)
    val totalPractices = stages?.sumOf { it.learnedTimes } ?: 0
    val recommendedStage = stages?.firstOrNull { it.isUnlocked && it.totalParts > 0 && it.learnedTimes == 0 }
    val primaryActionStage = recommendedStage ?: stages?.firstOrNull { it.isUnlocked && it.totalParts > 0 }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val useSidePanel = expanded && maxWidth >= 720.dp && maxHeight >= 520.dp
        if (useSidePanel) {
            Row(Modifier.fillMaxSize()) {
                TrainingStageCoursePanel(
                    course = course,
                    visual = visual,
                    showBack = showBack,
                    stagesLoaded = stages != null,
                    learnedStageCount = learnedStageCount,
                    totalStageCount = totalStageCount,
                    totalPractices = totalPractices,
                    primaryActionStage = primaryActionStage,
                    onBack = onBack,
                    onPrimaryActionClick = { primaryActionStage?.let(onStageClick) },
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .padding(horizontal = YuanyinLayout.pageHorizontalPadding),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "训练阶段",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "按顺序完成各阶段练习，已练关卡可随时复习",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    when {
                        state.isLoading -> LoadingState(Modifier.fillMaxSize())
                        state.message != null ->
                            MessageState(state.message.text(), { onRetry(course) }, Modifier.fillMaxSize())
                        stages == null -> LoadingState(Modifier.fillMaxSize())
                        stages.isEmpty() -> CenteredText("该课程暂无训练阶段。", Modifier.fillMaxSize())
                        else ->
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 300.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = YuanyinLayout.sectionSpacing),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                itemsIndexed(stages, key = { _, stage -> stage.id }) { index, stage ->
                                    TrainingStageCard(
                                        index = index,
                                        stage = stage,
                                        isRecommended = recommendedStage?.id == stage.id,
                                        onClick = { onStageClick(stage) },
                                    )
                                }
                            }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showBack) {
                        TopPillButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = "返回",
                            contentDescription = "返回训练课程",
                            onClick = onBack,
                        )
                    }
                    Text(
                        course.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                when {
                    state.isLoading -> LoadingState(Modifier.fillMaxSize())
                    state.message != null ->
                        MessageState(state.message.text(), { onRetry(course) }, Modifier.fillMaxSize())
                    stages == null -> LoadingState(Modifier.fillMaxSize())
                    stages.isEmpty() -> CenteredText("该课程暂无训练阶段。", Modifier.fillMaxSize())
                    else ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = YuanyinLayout.inlineSpacing),
                            verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                        ) {
                            item(key = "course-summary-${course.id}") {
                                CompactCourseSummaryCard(
                                    course = course,
                                    visual = visual,
                                    learnedStageCount = learnedStageCount,
                                    totalStageCount = totalStageCount,
                                    totalPractices = totalPractices,
                                    primaryActionStage = primaryActionStage,
                                    onPrimaryActionClick = { primaryActionStage?.let(onStageClick) },
                                )
                            }
                            itemsIndexed(stages, key = { _, stage -> stage.id }) { index, stage ->
                                TrainingStageCard(
                                    index = index,
                                    stage = stage,
                                    isRecommended = recommendedStage?.id == stage.id,
                                    onClick = { onStageClick(stage) },
                                )
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun TrainingStageCoursePanel(
    course: TrainingCourse,
    visual: TrainingCourseVisual,
    showBack: Boolean,
    stagesLoaded: Boolean,
    learnedStageCount: Int,
    totalStageCount: Int,
    totalPractices: Int,
    primaryActionStage: TrainingStage?,
    onBack: () -> Unit,
    onPrimaryActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val progress =
        if (totalStageCount > 0) {
            (learnedStageCount.toFloat() / totalStageCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    Column(
        modifier =
            modifier
                .width(300.dp)
                .fillMaxHeight()
                .background(scheme.surfaceContainerLow)
                .statusBarsPadding()
                .padding(20.dp)
                .testTag("training-stage-course-panel"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showBack) {
            TopPillButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = "返回课程",
                contentDescription = "返回训练课程",
                onClick = onBack,
            )
        }
        Card(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
            colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLowest),
        ) {
            CourseArtworkBanner(
                title = course.title,
                visual = visual,
                aspectRatio = 16f / 10f,
                compactBubble = true,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = scheme.primaryContainer,
                ) {
                    Text(
                        text = visual.categoryLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onPrimaryContainer,
                    )
                }
                if (totalStageCount > 0) {
                    Text(
                        text = "共 $totalStageCount 个阶段",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = course.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = scheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "课程进度",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(
                        text = "$learnedStageCount / $totalStageCount 阶段",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(scheme.primary),
                        )
                    }
                }
                val summaryText =
                    when {
                        !stagesLoaded -> "正在加载课程阶段..."
                        totalStageCount == 0 -> "该课程暂无训练阶段"
                        learnedStageCount < totalStageCount ->
                            "累计练习 $totalPractices 次 · 剩余 ${totalStageCount - learnedStageCount} 关待完成"
                        else -> "累计练习 $totalPractices 次 · 全部阶段已练习"
                    }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (primaryActionStage != null) {
            val actionLabel =
                if (primaryActionStage.learnedTimes == 0) {
                    "继续：${primaryActionStage.title}"
                } else {
                    "复习：${primaryActionStage.title}"
                }
            Button(
                onClick = onPrimaryActionClick,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("training-stage-continue"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = actionLabel,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CompactCourseSummaryCard(
    course: TrainingCourse,
    visual: TrainingCourseVisual,
    learnedStageCount: Int,
    totalStageCount: Int,
    totalPractices: Int,
    primaryActionStage: TrainingStage?,
    onPrimaryActionClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val progress =
        if (totalStageCount > 0) {
            (learnedStageCount.toFloat() / totalStageCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("training-stage-course-summary"),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(visual.coverRes),
                    contentDescription = course.title,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .width(84.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFE3EFEA)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = scheme.primaryContainer,
                        ) {
                            Text(
                                text = visual.categoryLabel,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = "$learnedStageCount/$totalStageCount 阶段",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(scheme.surfaceContainerHigh),
                    ) {
                        if (progress > 0f) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(scheme.primary),
                            )
                        }
                    }
                    Text(
                        text = "累计练习 $totalPractices 次 · 共 $totalStageCount 关",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            if (primaryActionStage != null) {
                val actionLabel =
                    if (primaryActionStage.learnedTimes == 0) {
                        "继续：${primaryActionStage.title}"
                    } else {
                        "复习：${primaryActionStage.title}"
                    }
                Button(
                    onClick = onPrimaryActionClick,
                    modifier = Modifier.fillMaxWidth().height(42.dp).testTag("training-stage-continue"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrainingStageCard(
    index: Int,
    stage: TrainingStage,
    isRecommended: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isLearned = stage.learnedTimes > 0
    val borderColor =
        when {
            isRecommended -> scheme.primary.copy(alpha = 0.55f)
            stage.isUnlocked -> scheme.outlineVariant.copy(alpha = 0.65f)
            else -> scheme.outlineVariant.copy(alpha = 0.35f)
        }
    val containerColor =
        if (stage.isUnlocked) scheme.surfaceContainerLowest else scheme.surfaceContainerLow

    Card(
        onClick = onClick,
        enabled = stage.isUnlocked && stage.totalParts > 0,
        modifier = Modifier.fillMaxWidth().testTag("training-stage-row-${stage.id}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isRecommended) 1.5.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StageIconBadge(
                    icon = stage.template.stageIcon(),
                    isUnlocked = stage.isUnlocked,
                    isRecommended = isRecommended,
                    isLearned = isLearned,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "第 ${(index + 1).toString().padStart(2, '0')} 关",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRecommended) scheme.primary else scheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stage.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (stage.isUnlocked) scheme.onSurface else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StageStatusChip(
                    isUnlocked = stage.isUnlocked,
                    isRecommended = isRecommended,
                    learnedTimes = stage.learnedTimes,
                )
            }
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (stage.isUnlocked) stage.template.stageSubtitle() else "完成前置关卡后解锁",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "共 ${stage.totalParts} 题",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StageIconBadge(
    icon: ImageVector,
    isUnlocked: Boolean,
    isRecommended: Boolean,
    isLearned: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor =
        when {
            !isUnlocked -> scheme.surfaceContainerHigh
            isRecommended -> scheme.primary
            isLearned -> SuccessContainer
            else -> scheme.surfaceContainerLow
        }
    val contentColor =
        when {
            !isUnlocked -> scheme.outline
            isRecommended -> scheme.onPrimary
            isLearned -> scheme.primary
            else -> scheme.onSurfaceVariant
        }
    Box(
        modifier =
            modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor)
                .semantics {
                    contentDescription = if (isUnlocked) "已解锁" else "已锁定"
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isUnlocked) icon else Icons.Outlined.Lock,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun StageStatusChip(
    isUnlocked: Boolean,
    isRecommended: Boolean,
    learnedTimes: Int,
) {
    val scheme = MaterialTheme.colorScheme
    when {
        !isUnlocked ->
            Surface(
                shape = CircleShape,
                color = scheme.surfaceContainerHigh,
            ) {
                Text(
                    text = "未解锁",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.outline,
                )
            }
        isRecommended ->
            Surface(
                shape = CircleShape,
                color = scheme.primary,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "建议学习",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        learnedTimes > 0 ->
            Surface(
                shape = CircleShape,
                color = SuccessContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "已练 $learnedTimes 次",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSuccessContainer,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        else ->
            Surface(
                shape = CircleShape,
                color = scheme.primaryContainer,
            ) {
                Text(
                    text = "可学习",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onPrimaryContainer,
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
    val helpDescription =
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
        }
    val progressFraction =
        (state.requestedPage.toFloat() / stage.totalParts.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(
        modifier = modifier.fillMaxSize().testTag("training-question-screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Single Clean Option A Top Bar
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(vertical = 10.dp),
        ) {
            TopPillButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = "返回",
                contentDescription = "返回训练阶段",
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 104.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stage.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            "${state.requestedPage}/${stage.totalParts}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier.width(148.dp).height(6.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
            if (isAuditoryChoice || isRecordingPractice) {
                TopPillButton(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    label = "帮助",
                    contentDescription = helpDescription,
                    onClick = { showHelp = true },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
        AnimatedContent(
            targetState = state.requestedPage to state.question,
            transitionSpec = {
                YuanyinMotion.questionPageTransition(forward = targetState.first >= initialState.first)
            },
            contentKey = { (page, question) -> page to question?.partId },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "training-question-page",
        ) { (_, animatedQuestion) ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    state.isLoading -> CircularProgressIndicator()
                    animatedQuestion != null ->
                        QuestionContent(
                            content = animatedQuestion.content,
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
        }
        if (!state.isLoading && isRecordingPractice && state.question != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (spoken != null) {
                    SpokenPracticeStatus(state.practice)
                } else if (guided != null) {
                    GuidedPracticeStatus(stage.template, state.practice)
                }
            }
        }
        val errorBanner =
            when {
                state.question != null && state.message != null -> state.message.text()
                playbackState.hasError -> "示范音播放失败，请重试。"
                state.practice.message != null -> state.practice.message.text()
                else -> null
            }
        if (errorBanner != null) {
            Surface(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    errorBanner,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        QuestionActionBar {
            ActionButton(
                onClick = onPrevious,
                enabled =
                    !state.isLoading &&
                        !state.practice.isRecording &&
                        !state.practice.isAnalyzing &&
                        state.requestedPage > 1,
                tone = QuestionActionTone.Outlined,
                label = "上一题",
                contentDescription = "上一题",
            ) {
                ActionIcon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
            }
            if (isAuditoryDiscrimination) {
                val isPlayingSequence = playbackState.isActive && playbackState.isSequence
                ActionButton(
                    onClick = onToggleSequence,
                    tone = QuestionActionTone.Primary,
                    label = if (isPlayingSequence) "停止" else "示范音",
                    contentDescription = if (isPlayingSequence) "停止示范音" else "播放全部示范音",
                    enabled = !state.isLoading && !state.isCompleting && state.question != null,
                ) {
                    if (playbackState.isSequence && playbackState.isPreparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(iconSize).testTag("auditory-sequence-buffering"),
                            color = LocalContentColor.current,
                            strokeWidth = 2.dp,
                        )
                    }
                    ActionIcon(
                        if (isPlayingSequence) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                    )
                }
            }
            if (isAuditoryIdentification) {
                ActionButton(
                    onClick = onToggleIdentificationPrompt,
                    tone = QuestionActionTone.Primary,
                    label = if (state.identification.isPromptPlaying) "停止" else "听题干",
                    contentDescription =
                        if (state.identification.isPromptPlaying) "停止题干音" else "播放题干音",
                    enabled = !state.isLoading && !state.isCompleting && state.question != null,
                ) {
                    ActionIcon(
                        if (state.identification.isPromptPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                    )
                }
            }
            if (isRecordingPractice && hasPracticePrompt) {
                val promptDescription =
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
                    }
                ActionButton(
                    onClick = onTogglePracticePrompt,
                    tone = QuestionActionTone.Tinted,
                    label = if (state.practice.isPromptPlaying) "停止" else "示范音",
                    contentDescription = promptDescription,
                    enabled = !state.practice.isRecording && !state.practice.isAnalyzing && !state.isCompleting,
                ) {
                    ActionIcon(
                        if (state.practice.isPromptPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                    )
                }
            }
            if (isRecordingPractice) {
                val recordDescription =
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
                    }
                ActionButton(
                    onClick = if (state.practice.isRecording) onStopPracticeRecording else requestPracticeRecording,
                    tone = QuestionActionTone.Record,
                    label = if (state.practice.isRecording) "停止" else "录音",
                    contentDescription = recordDescription,
                    enabled =
                        state.question != null &&
                            !state.isCompleting &&
                            !state.practice.isAnalyzing &&
                            (state.practice.isRecording || state.practice.isPromptCompleted || isWordLearning),
                ) {
                    ActionIcon(
                        if (state.practice.isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = null,
                    )
                }
                if (isLocalRecordingPlayback) {
                    ActionButton(
                        onClick = onTogglePracticeRecordingPlayback,
                        tone = QuestionActionTone.Outlined,
                        label = if (state.practice.isRecordingPlaybackPlaying) "停止" else "回放",
                        contentDescription =
                            if (state.practice.isRecordingPlaybackPlaying) {
                                "停止本地录音"
                            } else {
                                "播放本地录音"
                            },
                        enabled =
                            state.practice.hasRecorded &&
                                !state.practice.isRecording &&
                                !state.practice.isAnalyzing &&
                                !state.isCompleting,
                    ) {
                        ActionIcon(
                            if (state.practice.isRecordingPlaybackPlaying) {
                                Icons.Default.Stop
                            } else {
                                Icons.Default.PlayCircleOutline
                            },
                            contentDescription = null,
                        )
                    }
                }
            }
            if (isAuditoryChoice && state.requestedPage == stage.totalParts) {
                ActionButton(
                    onClick = onCompleteAuditory,
                    tone = QuestionActionTone.Tinted,
                    label = "完成",
                    contentDescription =
                        if (isAuditoryIdentification) {
                            "完成听觉辨识训练"
                        } else {
                            "完成听觉分辨训练"
                        },
                    enabled = !state.isLoading && !state.isCompleting && state.question != null,
                ) {
                    if (state.isCompleting) {
                        CircularProgressIndicator(Modifier.size(iconSize), strokeWidth = 2.dp)
                    } else {
                        ActionIcon(Icons.Default.Check, contentDescription = null)
                    }
                }
            } else if (isRecordingPractice && state.requestedPage == stage.totalParts) {
                val completeDescription =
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
                    }
                ActionButton(
                    onClick = onCompletePractice,
                    tone = QuestionActionTone.Tinted,
                    label = "完成",
                    contentDescription = completeDescription,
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
                        CircularProgressIndicator(Modifier.size(iconSize), strokeWidth = 2.dp)
                    } else {
                        ActionIcon(Icons.Default.Check, contentDescription = null)
                    }
                }
            } else {
                ActionButton(
                    onClick = onNext,
                    tone = QuestionActionTone.Outlined,
                    label = "下一题",
                    contentDescription = "下一题",
                    trailingIcon = true,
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
                    ActionIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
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
        is TrainingQuestionContent.Spoken -> SpokenTrainingContent(content)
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
                                shape = RoundedCornerShape(20.dp),
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    ),
                                border =
                                    if (active) {
                                        BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    },
                            ) {
                                Box {
                                    if (feedbackVideo != null) {
                                        val posterUrl =
                                            identification.successFeedbackPosterUrl
                                                ?.takeIf(String::isNotBlank)
                                                ?: option.imageUrl
                                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                            InternalMediaImage(
                                                imageUrl = posterUrl,
                                                contentDescription = "正确反馈海报",
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            InternalMediaVideo(
                                                videoUrl = feedbackVideo,
                                                mediaDescription = "正确反馈动画",
                                                modifier = Modifier.fillMaxSize(),
                                                repeat = false,
                                                showFullscreenToggle = false,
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
                                        Surface(
                                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                                            shape = CircleShape,
                                            color =
                                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(
                                                    alpha = 0.92f,
                                                ),
                                            border =
                                                BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                                ),
                                        ) {
                                            Icon(
                                                if (feedbackVideo != null) {
                                                    Icons.Filled.CheckCircle
                                                } else {
                                                    Icons.AutoMirrored.Filled.VolumeUp
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.padding(6.dp).size(20.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    option.label,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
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
                    ""
                } else if (hasImageGuideAudio) {
                    "点击图片播放标准音"
                } else {
                    content.instruction
                }
            val wordLines =
                if (isWord) {
                    content.instruction
                        .lines()
                        .map(String::trim)
                        .filter(String::isNotBlank)
                } else {
                    emptyList()
                }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                item {
                    Column(
                        modifier =
                            Modifier
                                .widthIn(max = 640.dp)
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
                            style =
                                if (isWord) {
                                    MaterialTheme.typography.bodyLarge
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                            fontWeight = if (isWord) FontWeight.Medium else FontWeight.SemiBold,
                            color =
                                if (isWord) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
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
                    Surface(
                        modifier =
                            Modifier
                                .widthIn(max = if (isPronunciationPractice) 960.dp else 760.dp)
                                .fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        shadowElevation = 2.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (isPronunciationPractice) {
                                PronunciationGuideMedia(
                                    content = content,
                                    syllable = isSyllable,
                                    videoStarted = guideVideoStarted,
                                    videoEnabled = !practice.isRecording && !practice.isAnalyzing,
                                    onStartVideo = { guideVideoStarted = true },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Box(
                                    Modifier
                                        .widthIn(max = if (isWord) 400.dp else 520.dp)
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
                                        ).clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .testTag("guided-media")
                                        .then(
                                            if (hasImageGuideAudio) {
                                                Modifier.clickable(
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
                                        template == StageTemplate.DurationTraining &&
                                            practice.durationSeconds != null ->
                                            key(practice.durationFeedbackSequence) {
                                                InternalMediaVideo(
                                                    videoUrl = content.animationUrl,
                                                    mediaDescription = "音长训练反馈动画",
                                                    modifier = Modifier.fillMaxSize(),
                                                    repeat = false,
                                                    maxPlaybackDurationMillis =
                                                        (practice.durationSeconds * 1_000)
                                                            .roundToLong()
                                                            .coerceAtLeast(1),
                                                )
                                            }
                                        template == StageTemplate.PitchControl &&
                                            practice.pitchFeedbackSeconds != null ->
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
                                            VideoPosterPlayButton(
                                                enabled = content.animationUrl.isNotBlank(),
                                                contentDescription = "播放动作指导视频",
                                                onClick = { guideVideoStarted = true },
                                                modifier = Modifier.align(Alignment.Center),
                                            )
                                        }
                                        else -> {
                                            InternalMediaImage(
                                                imageUrl = content.imageUrl.ifBlank { content.posterUrl },
                                                contentDescription = content.title,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                            )
                                            if (hasImageGuideAudio) {
                                                Surface(
                                                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                                                    shape = CircleShape,
                                                    color =
                                                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(
                                                            alpha = 0.94f,
                                                        ),
                                                    border =
                                                        BorderStroke(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                        ),
                                                    shadowElevation = 1.dp,
                                                ) {
                                                    Row(
                                                        modifier =
                                                            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Icon(
                                                            Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                        Text(
                                                            "点击图片听示范",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (wordLines.isNotEmpty()) {
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(
                                                enabled = practiceGuideEnabled,
                                                onClickLabel = "播放词语标准音",
                                                onClick = onPracticeGuideClick,
                                            ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (wordLines.size >= 2) {
                                        Text(
                                            text = wordLines.first(),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 28.sp,
                                            lineHeight = 36.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = wordLines.drop(1).joinToString(" "),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.displayLarge,
                                            textAlign = TextAlign.Center,
                                        )
                                    } else {
                                        Text(
                                            text = wordLines.first(),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.displayMedium,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidedPracticeStatus(
    template: StageTemplate,
    practice: TrainingPracticeUiState,
) {
    when {
        practice.isRecording -> {
            Column(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusFeedbackPill(
                    text =
                        if (template != StageTemplate.DurationTraining) {
                            "录音中，最长10秒"
                        } else {
                            "录音中，最长5秒"
                        },
                    tone = StatusPillTone.Recording,
                )
                LinearProgressIndicator(
                    progress = { practice.inputLevelPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
        practice.isAnalyzing ->
            StatusFeedbackPill(
                text =
                    when {
                        template in NEW_BREATH_TEMPLATES -> "正在检测有效声音..."
                        template == StageTemplate.PronounceTraining -> "正在检测有效声音..."
                        template == StageTemplate.SyllablePronunciation -> "正在检测有效声音..."
                        template == StageTemplate.WordLearning -> "正在检测有效声音..."
                        template == StageTemplate.PitchControl -> "正在分析音高..."
                        template == StageTemplate.ToneTraining -> "正在分析声调..."
                        else -> "正在分析音长..."
                    },
                tone = StatusPillTone.Analyzing,
            )
        template == StageTemplate.BreathTraining && practice.breathTriggered ->
            StatusFeedbackPill("已达到训练标准", StatusPillTone.Success)
        template == StageTemplate.DurationTraining && practice.durationSeconds != null ->
            StatusFeedbackPill(
                "检测音长 ${String.format(Locale.ROOT, "%.1f", practice.durationSeconds)} 秒",
                StatusPillTone.Success,
            )
        template == StageTemplate.PitchControl && practice.pitchHz != null ->
            StatusFeedbackPill(
                "检测音高 ${String.format(Locale.ROOT, "%.1f", practice.pitchHz)} Hz",
                StatusPillTone.Success,
            )
        template == StageTemplate.ToneTraining && practice.detectedTone != null ->
            StatusFeedbackPill(
                text =
                    "检测为第${practice.detectedTone.chineseToneOrdinal()}声，" +
                        if (practice.isToneCorrect == true) "发音正确" else "请再试一次",
                tone =
                    if (practice.isToneCorrect == true) {
                        StatusPillTone.Success
                    } else {
                        StatusPillTone.Warning
                    },
            )
        template in LOCAL_RECORDING_PLAYBACK_TEMPLATES && practice.isRecordingPlaybackPlaying ->
            StatusFeedbackPill("正在播放本地录音", StatusPillTone.Success)
        template in LOCAL_RECORDING_PLAYBACK_TEMPLATES && practice.hasRecorded ->
            StatusFeedbackPill("录音有效，可播放确认", StatusPillTone.Success)
        practice.hasRecorded -> StatusFeedbackPill("本题录音已完成", StatusPillTone.Success)
        template == StageTemplate.WordLearning ->
            StatusFeedbackPill("播放标准音或点击麦克风朗读当前词语", StatusPillTone.Neutral)
        !practice.isPromptCompleted ->
            StatusFeedbackPill("请等待提示音播放完成", StatusPillTone.Neutral)
        template == StageTemplate.BreathTraining ->
            StatusFeedbackPill("点击麦克风并持续吹气", StatusPillTone.Neutral)
        template in NEW_BREATH_TEMPLATES ->
            StatusFeedbackPill("点击麦克风开始录音", StatusPillTone.Neutral)
        template == StageTemplate.PronounceTraining ->
            StatusFeedbackPill("观看指导视频后，点击麦克风练习发音", StatusPillTone.Neutral)
        template == StageTemplate.SyllablePronunciation ->
            StatusFeedbackPill("观看指导视频后，点击麦克风练习音节发音", StatusPillTone.Neutral)
        template == StageTemplate.PitchControl ->
            StatusFeedbackPill("请按上方提示发音，录音后可查看音高", StatusPillTone.Neutral)
        template == StageTemplate.ToneTraining ->
            StatusFeedbackPill("点击麦克风，按照图片中的拼音发音", StatusPillTone.Neutral)
        else -> StatusFeedbackPill("点击麦克风并尽可能持续发音", StatusPillTone.Neutral)
    }
}

@Composable
private fun SpokenTrainingContent(content: TrainingQuestionContent.Spoken) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(YuanyinLayout.sectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YuanyinLayout.sectionSpacing, Alignment.CenterVertically),
    ) {
        item {
            Surface(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                shadowElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        content.phrase,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        content.instruction,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpokenPracticeStatus(practice: TrainingPracticeUiState) {
    when {
        practice.isRecording -> {
            Column(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusFeedbackPill("正在录音，点击停止按钮结束", StatusPillTone.Recording)
                LinearProgressIndicator(
                    progress = { practice.inputLevelPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
        practice.isAnalyzing -> StatusFeedbackPill("正在分析录音…", StatusPillTone.Analyzing)
        practice.strength != null ->
            StatusFeedbackPill(
                "本次声强读数 ${String.format(Locale.ROOT, "%.1f", practice.strength)}",
                StatusPillTone.Success,
            )
        practice.hasRecorded -> StatusFeedbackPill("已检测到声音，可以回放本次录音", StatusPillTone.Success)
    }
}

private enum class StatusPillTone {
    Neutral,
    Recording,
    Analyzing,
    Success,
    Warning,
}

@Composable
private fun StatusFeedbackPill(
    text: String,
    tone: StatusPillTone,
) {
    val containerColor =
        when (tone) {
            StatusPillTone.Success -> SuccessContainer
            StatusPillTone.Recording -> MaterialTheme.colorScheme.secondaryContainer
            StatusPillTone.Analyzing -> MaterialTheme.colorScheme.surfaceContainerHigh
            StatusPillTone.Warning -> MaterialTheme.colorScheme.errorContainer
            StatusPillTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerLow
        }
    val contentColor =
        when (tone) {
            StatusPillTone.Success -> OnSuccessContainer
            StatusPillTone.Recording -> MaterialTheme.colorScheme.onSecondaryContainer
            StatusPillTone.Analyzing -> MaterialTheme.colorScheme.onSurfaceVariant
            StatusPillTone.Warning -> MaterialTheme.colorScheme.onErrorContainer
            StatusPillTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        shape = CircleShape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (tone) {
                StatusPillTone.Success ->
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = SuccessGreen,
                    )
                StatusPillTone.Analyzing ->
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                StatusPillTone.Recording ->
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                else -> Unit
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
            if (tone == StatusPillTone.Success) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    listOf(8.dp, 12.dp, 8.dp, 15.dp, 9.dp).forEach { barHeight ->
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(barHeight)
                                .clip(CircleShape)
                                .background(SuccessGreen),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier =
            modifier.height(44.dp).semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            },
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            label,
            modifier = Modifier.padding(start = 6.dp).clearAndSetSemantics {},
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun VideoPosterPlayButton(
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier.size(64.dp).semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
        contentColor = Color.White,
        shadowElevation = 4.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
            )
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
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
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
    Surface(
        modifier = modifier.testTag("pronounce-image"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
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
    Surface(
        modifier = modifier.testTag("$tagPrefix-video"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Box(Modifier.fillMaxSize()) {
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
                VideoPosterPlayButton(
                    enabled = videoEnabled && content.animationUrl.isNotBlank(),
                    contentDescription = "播放$videoDescription",
                    onClick = onStartVideo,
                    modifier = Modifier.align(Alignment.Center),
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

private fun StageTemplate.stageIcon(): ImageVector =
    when (this) {
        StageTemplate.AuditoryDiscrimination -> Icons.Outlined.Hearing
        StageTemplate.AuditoryIdentification,
        StageTemplate.SoundEvaluation,
        -> Icons.Outlined.GraphicEq
        StageTemplate.BreathTraining,
        StageTemplate.NewBreathOneTraining,
        StageTemplate.NewBreathTwoTraining,
        -> Icons.Outlined.Air
        StageTemplate.DurationTraining,
        StageTemplate.DurationEvaluation,
        -> Icons.Outlined.Timer
        StageTemplate.PitchControl,
        StageTemplate.PitchEvaluation,
        -> Icons.AutoMirrored.Outlined.ShowChart
        StageTemplate.PronounceTraining,
        StageTemplate.SyllablePronunciation,
        -> Icons.Outlined.RecordVoiceOver
        StageTemplate.ToneTraining,
        StageTemplate.CurrentEvaluationResult,
        StageTemplate.FluencyEvaluation,
        StageTemplate.QualityEvaluationUp,
        -> Icons.Outlined.MusicNote
        StageTemplate.WordLearning,
        StageTemplate.ClearEvaluation,
        StageTemplate.QualityEvaluationDown,
        -> Icons.AutoMirrored.Outlined.MenuBook
    }

private fun StageTemplate.stageSubtitle(): String =
    when (this) {
        StageTemplate.AuditoryDiscrimination -> "辨别声音异同"
        StageTemplate.AuditoryIdentification -> "听音定位目标音素"
        StageTemplate.BreathTraining -> "稳定呼气与发声节律"
        StageTemplate.NewBreathOneTraining -> "基础呼吸动作练习"
        StageTemplate.NewBreathTwoTraining -> "深呼吸控制练习"
        StageTemplate.DurationTraining -> "控制发声持续时长"
        StageTemplate.PitchControl -> "高低音域平稳过渡"
        StageTemplate.PronounceTraining -> "口型与清晰度模仿"
        StageTemplate.SyllablePronunciation -> "音节拼读与清晰发音"
        StageTemplate.ToneTraining -> "四声调值准确切换"
        StageTemplate.WordLearning -> "日常词汇巩固应用"
        else -> "按提示完成专项练习"
    }
