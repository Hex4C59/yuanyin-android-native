package com.yuanyin.children.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuanyin.children.history.model.EvaluationHistoryItem
import com.yuanyin.children.history.model.LearningHistoryItem
import com.yuanyin.children.ui.YuanyinLayout
import com.yuanyin.children.ui.YuanyinTopBar
import java.math.BigDecimal

@Composable
fun LearningHistoryScreen(
    uiState: LearningHistoryUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    HistoryScaffold("学习记录", onBack) {
        when {
            !uiState.hasLoaded || (uiState.isLoading && uiState.items.isEmpty()) -> HistoryLoadingState()
            uiState.message != null -> HistoryMessageState(uiState.message, onRetry)
            uiState.items.isEmpty() -> HistoryEmptyState()
            else ->
                LazyColumn(Modifier.fillMaxSize()) {
                    items(uiState.items, key = { "${it.courseId}-${it.templateId}-${it.dateTime}" }) { item ->
                        LearningHistoryRow(item)
                    }
                }
        }
    }
}

@Composable
fun EvaluationHistoryScreen(
    uiState: EvaluationHistoryUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    HistoryScaffold("评估记录", onBack) {
        when {
            !uiState.hasLoaded || (uiState.isLoading && uiState.items.isEmpty()) -> HistoryLoadingState()
            uiState.message != null -> HistoryMessageState(uiState.message, onRetry)
            uiState.items.isEmpty() -> HistoryEmptyState()
            else ->
                LazyColumn(Modifier.fillMaxSize()) {
                    items(uiState.items, key = EvaluationHistoryItem::id) { item ->
                        EvaluationHistoryRow(item)
                    }
                }
        }
    }
}

@Composable
private fun HistoryScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            YuanyinTopBar(title = title, onBack = onBack)
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = YuanyinLayout.pageHorizontalPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = YuanyinLayout.contentMaxWidth).fillMaxSize()) { content() }
        }
    }
}

@Composable
private fun LearningHistoryRow(item: LearningHistoryItem) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 16.dp)) {
        Text(item.courseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(item.dateTime, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("已学习${item.learnedTimes}次", color = MaterialTheme.colorScheme.primary)
        }
    }
    HorizontalDivider()
}

@Composable
private fun EvaluationHistoryRow(item: EvaluationHistoryItem) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.templateName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(
                "${item.score.displayScore()}分",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            item.dateTime,
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider()
}

@Composable
private fun HistoryLoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun HistoryEmptyState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("没有记录项", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HistoryMessageState(
    message: HistoryMessage,
    onRetry: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message.displayText(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) { Text("重试") }
    }
}

private fun HistoryMessage.displayText(): String =
    when (this) {
        HistoryMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
        HistoryMessage.Timeout -> "服务器连接超时，请稍后重试。"
        HistoryMessage.InvalidResponse -> "服务器返回了无法识别的记录数据。"
        HistoryMessage.Unexpected -> "记录加载失败，请稍后重试。"
    }

private fun Double.displayScore(): String = BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()
