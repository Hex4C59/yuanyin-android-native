package com.yuanyin.children.evaluation.ui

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.EvaluationStage
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.YuanyinLayout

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
    when {
        cognitiveState.group != null ->
            CognitiveAssessmentScreen(
                state = cognitiveState,
                onBack = onCognitiveBack,
                onRetry = onCognitiveRetry,
                onPrevious = onPreviousQuestion,
                onNext = onNextQuestion,
                onPlayTitleAudio = onPlayTitleAudio,
                onPlayQuestionAudio = onPlayQuestionAudio,
                modifier = modifier,
            )
        stageState.template != null ->
            EvaluationStageScreen(
                state = stageState,
                onBack = onTemplateBack,
                onRetry = onTemplateRetry,
                modifier = modifier,
            )
        else ->
            EvaluationCatalogScreen(
                state = catalogState,
                onRetry = onRetryCatalog,
                onTemplateClick = onTemplateClick,
                onCognitiveClick = onCognitiveClick,
                modifier = modifier,
            )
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
            shape = RoundedCornerShape(6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            content()
        }
    } else {
        Card(
            onClick = onClick,
            modifier = cardModifier,
            shape = RoundedCornerShape(6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InternalMediaImage(
            imageUrl = template.imageUrl,
            contentDescription = title,
            modifier = Modifier.width(176.dp).fillMaxHeight(),
            contentScale = ContentScale.Fit,
        )
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                statusText,
                color =
                    if (template.isCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                style = MaterialTheme.typography.labelMedium,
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
        modifier = Modifier.fillMaxWidth().height(132.dp).testTag("cognitive-group-${group.id}"),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.width(88.dp).fillMaxHeight().background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${group.questionCount} 题 · 约 ${group.estimatedMinutes} 分钟",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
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
private fun EvaluationStageScreen(
    state: EvaluationStageUiState,
    onBack: () -> Unit,
    onRetry: (EvaluationTemplate) -> Unit,
    modifier: Modifier,
) {
    val template = requireNotNull(state.template)
    Column(modifier.fillMaxSize().testTag("evaluation-stage-screen")) {
        AssessmentBackRow(template.name, onBack)
        when {
            state.isLoading -> LoadingState(Modifier.weight(1f))
            state.message != null -> MessageState(state.message, { onRetry(template) }, Modifier.weight(1f))
            state.catalog == null || state.catalog.stages.isEmpty() -> CenteredText("暂无评估阶段。", Modifier.weight(1f))
            else ->
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(360.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(vertical = YuanyinLayout.inlineSpacing),
                    horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                    verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                ) {
                    items(state.catalog.stages, key = EvaluationStage::id) { stage -> EvaluationStageCard(stage) }
                }
        }
    }
}

@Composable
private fun EvaluationStageCard(stage: EvaluationStage) {
    Card(
        modifier = Modifier.fillMaxWidth().height(132.dp).testTag("evaluation-stage-${stage.id}"),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            InternalMediaImage(
                imageUrl = stage.imageUrl,
                contentDescription = stage.name,
                modifier = Modifier.width(148.dp).fillMaxHeight(),
                contentScale = ContentScale.Fit,
            )
            Column(
                Modifier.weight(1f).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(stage.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "共 ${stage.totalParts} 项 · 已评估 ${stage.evaluationCount} 次",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (stage.lastEvaluatedAt.isNotBlank()) {
                    Text(
                        "最近评估：${stage.lastEvaluatedAt}",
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
                CognitiveQuestionContent(
                    question = requireNotNull(state.currentQuestion),
                    activeAudioUrl = state.activeAudioUrl,
                    isAudioActive = state.isAudioActive,
                    onPlayTitleAudio = onPlayTitleAudio,
                    onPlayQuestionAudio = onPlayQuestionAudio,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
            QuestionVisual(question, contentModifier)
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
        modifier = modifier.padding(vertical = 14.dp),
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
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (question.imageUrl.isNotBlank()) {
                InternalMediaImage(
                    imageUrl = question.imageUrl,
                    contentDescription = question.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
            if (supportsDrawing) {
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
                            color = Color(0xFF00796B),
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

@Composable
private fun QuestionNavigation(
    current: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious, enabled = current > 1) {
            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "上一题")
        }
        Text("$current / $total", fontWeight = FontWeight.Medium)
        IconButton(onClick = onNext, enabled = current < total) {
            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "下一题")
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
        EvaluationMessage.Unexpected -> "加载评估失败，请稍后重试。"
    }

private data class DrawStroke(
    val start: Offset,
    val end: Offset,
)
