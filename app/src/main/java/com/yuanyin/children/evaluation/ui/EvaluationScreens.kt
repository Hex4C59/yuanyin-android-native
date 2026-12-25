package com.yuanyin.children.evaluation.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.InternalMediaVideo
import com.yuanyin.children.ui.QuestionActionBar
import com.yuanyin.children.ui.YuanyinLayout
import com.yuanyin.children.ui.questionBottomInsets
import com.yuanyin.children.ui.theme.OnSuccessContainer
import com.yuanyin.children.ui.theme.SuccessContainer
import com.yuanyin.children.ui.theme.YuanyinMotion
import kotlin.math.roundToInt

@Composable
fun EvaluationScreen(
    catalogState: EvaluationCatalogUiState,
    stageState: EvaluationStageUiState,
    cognitiveState: CognitiveUiState,
    onVisible: () -> Unit,
    onRetryCatalog: () -> Unit,
    onTemplateClick: (EvaluationTemplate) -> Unit,
    onTemplateBack: () -> Unit,
    onTemplateRetry: (EvaluationTemplate) -> Unit,
    onPlayEvaluationSample: () -> Unit,
    onStartEvaluationRecording: () -> Unit,
    onStopEvaluationRecording: () -> Unit,
    onEvaluationPermissionDenied: () -> Unit,
    onRetryEvaluationSubmission: () -> Unit,
    onCognitiveClick: (CognitiveGroup) -> Unit,
    onCognitiveBack: () -> Unit,
    onCognitiveRetry: (CognitiveGroup) -> Unit,
    onPreviousQuestion: () -> Unit,
    onNextQuestion: () -> Unit,
    onPlayTitleAudio: () -> Unit,
    onPlayQuestionAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) { onVisible() }
    val evalLevel =
        when {
            cognitiveState.group != null -> 2
            stageState.template != null -> 1
            else -> 0
        }
    AnimatedContent(
        targetState = evalLevel,
        transitionSpec = { YuanyinMotion.hierarchyTransition(forward = targetState > initialState) },
        modifier = modifier,
        label = "evaluation-hierarchy",
    ) { level ->
        when {
            level == 2 && cognitiveState.group != null ->
                CognitiveAssessmentScreen(
                    state = cognitiveState,
                    onBack = onCognitiveBack,
                    onRetry = onCognitiveRetry,
                    onPrevious = onPreviousQuestion,
                    onNext = onNextQuestion,
                    onPlayTitleAudio = onPlayTitleAudio,
                    onPlayQuestionAudio = onPlayQuestionAudio,
                    modifier = Modifier.fillMaxSize(),
                )
            level == 1 && stageState.template != null ->
                EvaluationExecutionScreen(
                    state = stageState,
                    onBack = onTemplateBack,
                    onRetry = onTemplateRetry,
                    onPlaySample = onPlayEvaluationSample,
                    onStartRecording = onStartEvaluationRecording,
                    onStopRecording = onStopEvaluationRecording,
                    onPermissionDenied = onEvaluationPermissionDenied,
                    onRetrySubmission = onRetryEvaluationSubmission,
                    modifier = Modifier.fillMaxSize(),
                )
            else ->
                EvaluationCatalogScreen(
                    state = catalogState,
                    onRetry = onRetryCatalog,
                    onTemplateClick = onTemplateClick,
                    onCognitiveClick = onCognitiveClick,
                    modifier = Modifier.fillMaxSize(),
                )
        }
    }
}

@Composable
private fun EvaluationCatalogScreen(
    state: EvaluationCatalogUiState,
    onRetry: () -> Unit,
    onTemplateClick: (EvaluationTemplate) -> Unit,
    onCognitiveClick: (CognitiveGroup) -> Unit,
    modifier: Modifier,
) {
    val collectionTemplates = state.templates.filter(EvaluationTemplate::isCollection)
    val directTemplates = state.templates.filterNot(EvaluationTemplate::isCollection)
    val resultSource = collectionTemplates.firstOrNull()
    when {
        !state.hasLoaded || (state.isLoading && state.templates.isEmpty() && state.cognitiveGroups.isEmpty()) ->
            LoadingState(modifier)
        state.message != null -> MessageState(state.message, onRetry, modifier)
        state.templates.isEmpty() && state.cognitiveGroups.isEmpty() -> CenteredText("暂无可用评估。", modifier)
        else ->
            LazyVerticalGrid(
                columns = GridCells.Adaptive(340.dp),
                modifier = modifier.fillMaxSize().testTag("evaluation-catalog"),
                contentPadding = PaddingValues(vertical = YuanyinLayout.inlineSpacing),
                horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
            ) {
                if (directTemplates.isNotEmpty()) {
                    if (collectionTemplates.isEmpty()) {
                        item(span = {
                            androidx.compose.foundation.lazy.grid
                                .GridItemSpan(maxLineSpan)
                        }) {
                            SectionTitle("发音评估")
                        }
                    }
                    items(
                        items = directTemplates,
                        key = { "speech-${it.id}" },
                    ) { template ->
                        EvaluationTemplateCard(
                            template = template,
                            onClick = { onTemplateClick(template) },
                        )
                    }
                }
                if (resultSource != null) {
                    item(key = "evaluation-result") {
                        EvaluationTemplateCard(
                            template = resultSource,
                            title = "评估结果",
                            description = "完成评估后查看结果",
                            statusText = if (resultSource.isCompleted) "已生成" else "尚未生成",
                            onClick = null,
                            testTag = "evaluation-result",
                        )
                    }
                }
                if (state.cognitiveGroups.isNotEmpty()) {
                    item(span = {
                        androidx.compose.foundation.lazy.grid
                            .GridItemSpan(maxLineSpan)
                    }) {
                        SectionTitle("认知评估")
                    }
                    items(state.cognitiveGroups, key = { "cognitive-${it.id}" }) { group ->
                        CognitiveGroupCard(group, { onCognitiveClick(group) })
                    }
                }
            }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun EvaluationTemplateCard(
    template: EvaluationTemplate,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    title: String = template.name,
    description: String = "发音能力单项评估",
    statusText: String = if (template.isCompleted) "已评估" else "未评估",
    testTag: String = "evaluation-template-${template.id}",
) {
    val cardModifier = modifier.fillMaxWidth().height(136.dp).testTag(testTag)
    val content: @Composable () -> Unit = {
        EvaluationTemplateCardContent(
            template = template,
            title = title,
            description = description,
            statusText = statusText,
        )
    }
    if (onClick == null) {
        Card(
            modifier = cardModifier,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        ) {
            content()
        }
    } else {
        Card(
            onClick = onClick,
            modifier = cardModifier,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        ) {
            content()
        }
    }
}

@Composable
private fun EvaluationTemplateCardContent(
    template: EvaluationTemplate,
    title: String,
    description: String,
    statusText: String,
) {
    val visual = resolveEvaluationVisual(title, description)
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (template.isCompleted) {
                            SuccessContainer
                        } else {
                            scheme.primaryContainer.copy(alpha = 0.72f)
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = title,
                modifier = Modifier.size(32.dp),
                tint = if (template.isCompleted) OnSuccessContainer else scheme.primary,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = CircleShape,
                    color =
                        if (template.isCompleted) {
                            SuccessContainer
                        } else {
                            scheme.surfaceContainerLow
                        },
                ) {
                    Text(
                        statusText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        color =
                            if (template.isCompleted) {
                                OnSuccessContainer
                            } else {
                                scheme.onSurfaceVariant
                            },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Text(
                visual.subtitle,
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CognitiveGroupCard(
    group: CognitiveGroup,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(128.dp).testTag("cognitive-group-${group.id}"),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    group.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${group.questionCount} 题 · 约 ${group.estimatedMinutes} 分钟",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                )
                if (group.description.isNotBlank()) {
                    Text(
                        group.description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun EvaluationExecutionScreen(
    state: EvaluationStageUiState,
    onBack: () -> Unit,
    onRetry: (EvaluationTemplate) -> Unit,
    onPlaySample: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPermissionDenied: () -> Unit,
    onRetrySubmission: () -> Unit,
    modifier: Modifier,
) {
    val template = requireNotNull(state.template)
    val context = LocalContext.current
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onStartRecording() else onPermissionDenied()
        }
    val requestRecording = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            onStartRecording()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    Column(modifier.fillMaxSize().questionBottomInsets().testTag("evaluation-execution-screen")) {
        AssessmentBackRow(template.name, onBack)
        when {
            state.isLoading -> LoadingState(Modifier.weight(1f))
            state.exercise == null && state.message != null ->
                MessageState(state.message, { onRetry(template) }, Modifier.weight(1f))
            state.exercise == null -> CenteredText("暂无评估题目。", Modifier.weight(1f))
            else ->
                EvaluationExerciseContent(
                    state = state,
                    onPlaySample = onPlaySample,
                    onRecord = requestRecording,
                    onStopRecording = onStopRecording,
                    onRetrySubmission = onRetrySubmission,
                    modifier = Modifier.weight(1f),
                )
        }
    }
}

@Composable
private fun EvaluationExerciseContent(
    state: EvaluationStageUiState,
    onPlaySample: () -> Unit,
    onRecord: () -> Unit,
    onStopRecording: () -> Unit,
    onRetrySubmission: () -> Unit,
    modifier: Modifier,
) {
    val exercise = requireNotNull(state.exercise)
    var selectedOption by rememberSaveable(exercise.partId) { mutableStateOf<String?>(null) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val compact = maxWidth < 340.dp
        val visual: @Composable (Modifier) -> Unit = { visualModifier ->
            Card(
                modifier = visualModifier.aspectRatio(4f / 3f).testTag("evaluation-visual"),
                shape = RoundedCornerShape(6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(
                    Modifier.fillMaxSize().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (exercise.options.isNotEmpty()) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(if (compact) 100.dp else 120.dp),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(exercise.options, key = { it.label }) { option ->
                                val isSelected = selectedOption == option.label
                                Card(
                                    onClick = { selectedOption = option.label },
                                    modifier =
                                        Modifier
                                            .height(148.dp)
                                            .semantics { selected = isSelected }
                                            .testTag("evaluation-option-${option.label}"),
                                    shape = RoundedCornerShape(16.dp),
                                    border =
                                        if (isSelected) {
                                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                        } else {
                                            BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            )
                                        },
                                    colors =
                                        CardDefaults.cardColors(
                                            containerColor =
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                                },
                                        ),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        InternalMediaImage(
                                            imageUrl = option.imageUrl,
                                            contentDescription = option.label,
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp)),
                                            contentScale = ContentScale.Fit,
                                        )
                                        Text(
                                            option.label,
                                            color =
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val showFeedbackVideo =
                                exercise.animationUrl.isNotBlank() && state.feedbackAnimationDurationMillis != null
                            var feedbackVideoRendered by
                                remember(exercise.animationUrl, state.feedbackAnimationSequence, showFeedbackVideo) {
                                    mutableStateOf(false)
                                }
                            if (showFeedbackVideo) {
                                key(state.feedbackAnimationSequence) {
                                    InternalMediaVideo(
                                        videoUrl = exercise.animationUrl,
                                        mediaDescription = "${exercise.stage.name}反馈动画",
                                        modifier = Modifier.fillMaxSize(),
                                        repeat = false,
                                        playbackSpeed = state.feedbackAnimationSpeed,
                                        maxPlaybackDurationMillis = state.feedbackAnimationDurationMillis,
                                        onFirstFrameRendered = { feedbackVideoRendered = true },
                                        onPlaybackError = { feedbackVideoRendered = false },
                                    )
                                }
                            }
                            if (exercise.posterUrl.isNotBlank() && (!showFeedbackVideo || !feedbackVideoRendered)) {
                                InternalMediaImage(
                                    imageUrl = exercise.posterUrl,
                                    contentDescription = exercise.stage.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                )
                            } else if (!showFeedbackVideo && exercise.posterUrl.isBlank()) {
                                Icon(
                                    Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(72.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        val controls: @Composable (Modifier) -> Unit = { controlsModifier ->
            val scheme = MaterialTheme.colorScheme
            val stageVisual = resolveEvaluationVisual(exercise.stage.name, "发音能力单项评估")
            val (statusLabel, statusContainer, statusContent) =
                when {
                    state.isCompleted -> Triple("已完成", SuccessContainer, OnSuccessContainer)
                    state.isRecording -> Triple("录音中", scheme.secondaryContainer, scheme.onSecondaryContainer)
                    state.isProcessing -> Triple("分析中", scheme.primaryContainer, scheme.onPrimaryContainer)
                    state.isSubmitting -> Triple("提交中", scheme.primaryContainer, scheme.onPrimaryContainer)
                    state.canRetrySubmission -> Triple("待重试", scheme.errorContainer, scheme.onErrorContainer)
                    else -> Triple("待评估", scheme.surfaceContainerLow, scheme.onSurfaceVariant)
                }
            Surface(
                modifier = controlsModifier.testTag("evaluation-controls"),
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f)),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compact) 16.dp else 28.dp,
                                vertical = if (compact) 20.dp else 26.dp,
                            ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.primaryContainer.copy(alpha = 0.72f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = stageVisual.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = scheme.onPrimaryContainer,
                                )
                                Text(
                                    text = stageVisual.badgeTag,
                                    color = scheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = statusContainer,
                        ) {
                            Text(
                                text = statusLabel,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                color = statusContent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = exercise.instruction,
                            modifier = Modifier.fillMaxWidth(),
                            style =
                                if (compact) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.headlineSmall
                                },
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        if (exercise.promptText.isBlank()) {
                            Text(
                                text = stageVisual.subtitle,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (exercise.promptText.isNotBlank()) {
                        val promptLines =
                            exercise.promptText
                                .lines()
                                .map(String::trim)
                                .filter(String::isNotBlank)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (promptLines.size >= 2) {
                                    Text(
                                        text = promptLines.first(),
                                        color = scheme.primary,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = promptLines.drop(1).joinToString(" "),
                                        color = scheme.onSurface,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                    )
                                } else {
                                    Text(
                                        text = exercise.promptText,
                                        color = scheme.onSurface,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    if (state.isRecording) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.secondaryContainer.copy(alpha = 0.45f),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "正在采集声音，完成后点击停止录音",
                                    color = scheme.onSecondaryContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                LinearProgressIndicator(
                                    progress = { state.inputLevelPercent / 100f },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .testTag("evaluation-input-level"),
                                    color = scheme.secondary,
                                    trackColor = scheme.secondaryContainer,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {},
                                )
                            }
                        }
                    }

                    state.score?.let { score ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = SuccessContainer,
                            border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.16f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                    tint = scheme.primary,
                                )
                                Text(
                                    text =
                                        if (exercise.stage.template ==
                                            com.yuanyin.children.core.stage.StageTemplate.DurationEvaluation
                                        ) {
                                            "检测音长 %.1f 秒".format(score)
                                        } else if (score > 0f) {
                                            "本次得分 ${score.roundToInt()}"
                                        } else {
                                            "录音已完成"
                                        },
                                    color = OnSuccessContainer,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    state.message?.let { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.errorContainer,
                        ) {
                            Text(
                                text = message.text(),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                color = scheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (exercise.sampleAudioUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = onPlaySample,
                                enabled = !state.isRecording && !state.isSubmitting,
                                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "播放标准音",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Button(
                            onClick =
                                when {
                                    state.isRecording -> onStopRecording
                                    state.canRetrySubmission -> onRetrySubmission
                                    else -> onRecord
                                },
                            enabled = !state.isProcessing && !state.isSubmitting && !state.isCompleted,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("evaluation-record"),
                            shape = RoundedCornerShape(14.dp),
                            colors =
                                if (state.isRecording) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = scheme.secondary,
                                        contentColor = scheme.onSecondary,
                                    )
                                } else {
                                    ButtonDefaults.buttonColors()
                                },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                if (state.isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text =
                                    when {
                                        state.isCompleted -> "评估已完成"
                                        state.isProcessing -> "正在分析"
                                        state.isSubmitting -> "正在提交"
                                        state.canRetrySubmission -> "重新提交"
                                        state.isRecording -> "停止录音"
                                        else -> "开始录音"
                                    },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        if (wide) {
            Box(
                Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier.fillMaxWidth().widthIn(max = 1320.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    visual(Modifier.weight(1.15f).widthIn(max = 760.dp))
                    controls(Modifier.weight(0.85f).widthIn(max = 500.dp).verticalScroll(rememberScrollState()))
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (compact) 0.dp else 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                visual(Modifier.widthIn(max = 620.dp).fillMaxWidth().heightIn(max = 440.dp))
                controls(Modifier.widthIn(max = 620.dp).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CognitiveAssessmentScreen(
    state: CognitiveUiState,
    onBack: () -> Unit,
    onRetry: (CognitiveGroup) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPlayTitleAudio: () -> Unit,
    onPlayQuestionAudio: () -> Unit,
    modifier: Modifier,
) {
    val group = requireNotNull(state.group)
    Column(modifier.fillMaxSize().testTag("cognitive-question-screen")) {
        AssessmentBackRow(group.name, onBack)
        when {
            state.isLoading -> LoadingState(Modifier.weight(1f))
            state.message != null && state.questionSet == null ->
                MessageState(state.message, { onRetry(group) }, Modifier.weight(1f))
            state.questionSet == null || state.currentQuestion == null ->
                CenteredText("暂无评估题目。", Modifier.weight(1f))
            else -> {
                AnimatedContent(
                    targetState = state.currentIndex to requireNotNull(state.currentQuestion),
                    transitionSpec = {
                        YuanyinMotion.questionPageTransition(forward = targetState.first >= initialState.first)
                    },
                    contentKey = { (index, question) -> index to question.id },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    label = "cognitive-question-page",
                ) { (_, animatedQuestion) ->
                    CognitiveQuestionContent(
                        question = animatedQuestion,
                        activeAudioUrl = state.activeAudioUrl,
                        isAudioActive = state.isAudioActive,
                        onPlayTitleAudio = onPlayTitleAudio,
                        onPlayQuestionAudio = onPlayQuestionAudio,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                QuestionNavigation(
                    current = state.currentIndex + 1,
                    total = state.questionSet.questions.size,
                    onPrevious = onPrevious,
                    onNext = onNext,
                )
            }
        }
    }
}

@Composable
private fun AssessmentBackRow(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            modifier =
                Modifier.height(42.dp).semantics(mergeDescendants = true) {
                    contentDescription = "返回"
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
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("返回", modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge)
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CognitiveQuestionContent(
    question: CognitiveQuestion,
    activeAudioUrl: String?,
    isAudioActive: Boolean,
    onPlayTitleAudio: () -> Unit,
    onPlayQuestionAudio: () -> Unit,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier) {
        val wide = maxWidth >= 760.dp
        val content: @Composable (Modifier) -> Unit = { contentModifier ->
            QuestionVisual(question, contentModifier.testTag("cognitive-visual"))
        }
        if (wide) {
            Row(
                Modifier.fillMaxSize().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.sectionSpacing),
            ) {
                QuestionDetails(
                    question,
                    activeAudioUrl,
                    isAudioActive,
                    onPlayTitleAudio,
                    onPlayQuestionAudio,
                    Modifier.weight(0.8f).fillMaxHeight(),
                )
                content(Modifier.weight(1.2f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                QuestionDetails(
                    question,
                    activeAudioUrl,
                    isAudioActive,
                    onPlayTitleAudio,
                    onPlayQuestionAudio,
                    Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                content(Modifier.fillMaxWidth().height(360.dp))
            }
        }
    }
}

@Composable
private fun QuestionDetails(
    question: CognitiveQuestion,
    activeAudioUrl: String?,
    isAudioActive: Boolean,
    onPlayTitleAudio: () -> Unit,
    onPlayQuestionAudio: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.testTag("cognitive-details").padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                question.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (question.titleAudioUrl.isNotBlank()) {
                FilledTonalIconButton(onClick = onPlayTitleAudio) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "播放题目标题")
                }
            }
        }
        if (question.goal.isNotBlank()) {
            Text(question.goal, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
        if (question.description.isNotBlank()) Text(question.description, style = MaterialTheme.typography.bodyLarge)
        if (question.contentText.isNotBlank()) {
            Text(question.contentText, style = MaterialTheme.typography.titleMedium)
        }
        if (question.questionRemark.isNotBlank()) {
            Text(question.questionRemark, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (question.questionAudioUrl.isNotBlank()) {
            Button(onClick = onPlayQuestionAudio) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(
                    if (isAudioActive && activeAudioUrl == question.questionAudioUrl) "正在播放" else "播放题目语音",
                )
            }
        }
        question.answerSeconds?.let {
            Text(
                "作答时间：$it 秒",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun QuestionVisual(
    question: CognitiveQuestion,
    modifier: Modifier,
) {
    val supportsDrawing = question.type.startsWith("draw", ignoreCase = true)
    if (question.imageUrl.isBlank() && !supportsDrawing) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                question.contentText.ifBlank { question.description },
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        return
    }
    val strokes = remember(question.id) { mutableStateListOf<DrawStroke>() }
    var lastOffset by remember(question.id) { mutableStateOf<Offset?>(null) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (supportsDrawing) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "撤销")
                }
                IconButton(onClick = { strokes.clear() }) {
                    Icon(Icons.Default.Clear, contentDescription = "清空")
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        ) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (question.imageUrl.isNotBlank()) {
                    InternalMediaImage(
                        imageUrl = question.imageUrl,
                        contentDescription = question.title,
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                if (supportsDrawing) {
                    val strokeColor = MaterialTheme.colorScheme.primary
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(question.id) {
                            detectDragGestures(
                                onDragStart = { lastOffset = it },
                                onDragEnd = { lastOffset = null },
                                onDragCancel = { lastOffset = null },
                                onDrag = { change, _ ->
                                    val start = lastOffset ?: change.position
                                    val end = change.position
                                    strokes += DrawStroke(start, end)
                                    lastOffset = end
                                    change.consume()
                                },
                            )
                        },
                    ) {
                        strokes.forEach { stroke ->
                            drawLine(
                                color = strokeColor,
                                start = stroke.start,
                                end = stroke.end,
                                strokeWidth = 5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionNavigation(
    current: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    QuestionActionBar {
        ActionButton(
            onClick = onPrevious,
            enabled = current > 1,
            label = "上一题",
            contentDescription = "上一题",
        ) {
            ActionIcon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null)
        }
        Text("$current / $total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        ActionButton(
            onClick = onNext,
            enabled = current < total,
            label = "下一题",
            contentDescription = "下一题",
            trailingIcon = true,
        ) {
            ActionIcon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null)
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun CenteredText(
    text: String,
    modifier: Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(text) }
}

@Composable
private fun MessageState(
    message: EvaluationMessage,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message.text())
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text("重试") }
    }
}

private fun EvaluationMessage.text(): String =
    when (this) {
        EvaluationMessage.Offline -> "网络不可用，请检查连接。"
        EvaluationMessage.Timeout -> "请求超时，请稍后重试。"
        EvaluationMessage.InvalidResponse -> "评估数据异常，请稍后重试。"
        EvaluationMessage.AudioPlaybackFailed -> "题目语音播放失败。"
        EvaluationMessage.PermissionDenied -> "需要麦克风权限才能开始评估。"
        EvaluationMessage.RecordingUnavailable -> "录音设备暂不可用，请稍后重试。"
        EvaluationMessage.RecordingInterrupted -> "录音已中断，请重新录制。"
        EvaluationMessage.RecordingTooShort -> "录音时间太短，请重新录制。"
        EvaluationMessage.AnalysisFailed -> "录音分析失败，请重新录制。"
        EvaluationMessage.SubmissionFailed -> "评估提交失败，请检查网络后重试。"
        EvaluationMessage.Unexpected -> "加载评估失败，请稍后重试。"
    }

private data class DrawStroke(
    val start: Offset,
    val end: Offset,
)
