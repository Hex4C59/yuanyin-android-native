package com.yuanyin.children.course.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.YuanyinLayout
import java.math.BigDecimal

private val LegacyCourseBlue = Color(0xFF03A9F4)

@Composable
fun CourseListScreen(
    uiState: CourseListUiState,
    onRetry: () -> Unit,
    onCourseClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        !uiState.hasLoaded || (uiState.isLoading && uiState.courses.isEmpty()) ->
            LoadingState(modifier)
        uiState.message != null ->
            CourseMessageState(
                message = uiState.message.displayText(isDetail = false),
                onRetry = onRetry,
                modifier = modifier,
            )
        uiState.courses.isEmpty() ->
            MessageOnlyState(message = "当前暂无课程。", modifier = modifier)
        else ->
            CourseGrid(
                courses = uiState.courses,
                isRefreshing = uiState.isLoading,
                onRetry = onRetry,
                onCourseClick = onCourseClick,
                modifier = modifier,
            )
    }
}

@Composable
private fun CourseGrid(
    courses: List<CourseSummary>,
    isRefreshing: Boolean,
    onRetry: () -> Unit,
    onCourseClick: (Int) -> Unit,
    modifier: Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 168.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = YuanyinLayout.sectionSpacing),
        horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
        verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing)) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 88.dp)
                            .background(LegacyCourseBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "敬请期待",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("找课程", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = onRetry, enabled = !isRefreshing) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "刷新课程")
                        }
                    }
                }
            }
        }
        items(items = courses, key = CourseSummary::id) { course ->
            CourseCard(course = course, onClick = { onCourseClick(course.id) })
        }
    }
}

@Composable
private fun CourseCard(
    course: CourseSummary,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box {
            InternalMediaImage(
                imageUrl = course.imageUrl,
                contentDescription = course.title,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f),
            )
            Text(
                text = course.title,
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(course.price.asPrice(), color = MaterialTheme.colorScheme.primary)
            Text("专题数：${course.stageCount}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    uiState: CourseDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("课程详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = LegacyCourseBlue,
                        navigationIconContentColor = Color.White,
                        titleContentColor = Color.White,
                    ),
            )
        },
    ) { contentPadding ->
        when {
            uiState.isLoading -> LoadingState(Modifier.padding(contentPadding))
            uiState.message != null ->
                CourseMessageState(
                    message = uiState.message.displayText(isDetail = true),
                    onRetry = onRetry,
                    modifier = Modifier.padding(contentPadding),
                )
            uiState.course != null ->
                CourseDetailContent(
                    course = uiState.course,
                    modifier = Modifier.padding(contentPadding),
                )
            else -> LoadingState(Modifier.padding(contentPadding))
        }
    }
}

@Composable
fun ExpandedCourseBrowser(
    listUiState: CourseListUiState,
    detailUiState: CourseDetailUiState?,
    onListRetry: () -> Unit,
    onCourseClick: (Int) -> Unit,
    onDetailRetry: () -> Unit,
    onCloseDetail: () -> Unit,
) {
    if (detailUiState == null) {
        CourseListScreen(
            uiState = listUiState,
            onRetry = onListRetry,
            onCourseClick = onCourseClick,
        )
        return
    }
    Row(Modifier.fillMaxSize()) {
        CourseListScreen(
            uiState = listUiState,
            onRetry = onListRetry,
            onCourseClick = onCourseClick,
            modifier = Modifier.weight(0.54f).padding(end = YuanyinLayout.inlineSpacing),
        )
        Box(Modifier.weight(0.46f).fillMaxSize()) {
            CourseDetailPane(detailUiState, onDetailRetry, onCloseDetail)
        }
    }
}

@Composable
private fun CourseDetailPane(
    uiState: CourseDetailUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "课程详情",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "关闭课程详情")
            }
        }
        HorizontalDivider()
        Box(Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> LoadingState(Modifier)
                uiState.message != null ->
                    CourseMessageState(
                        message = uiState.message.displayText(isDetail = true),
                        onRetry = onRetry,
                        modifier = Modifier,
                    )
                uiState.course != null -> CourseDetailContent(uiState.course, Modifier)
                else -> MessageOnlyState("选择课程查看详情", Modifier)
            }
        }
    }
}

@Composable
private fun CourseDetailContent(
    course: CourseDetail,
    modifier: Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = YuanyinLayout.pageHorizontalPadding,
                end = YuanyinLayout.pageHorizontalPadding,
                top = YuanyinLayout.sectionSpacing,
                bottom = YuanyinLayout.sectionSpacing,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YuanyinLayout.sectionSpacing),
    ) {
        item {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
            ) {
                InternalMediaImage(
                    imageUrl = course.imageUrl,
                    contentDescription = course.title,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(6.dp)),
                )
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(course.price.asPrice(), color = MaterialTheme.colorScheme.primary)
                    if (course.createdAt.isNotBlank()) {
                        Text(course.createdAt, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                CourseSection(title = "| 课程介绍", body = course.description)
                CourseSection(title = "| 课程内容", body = course.content)
            }
        }
    }
}

@Composable
private fun CourseSection(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text(
            text = body.ifBlank { "暂无内容" },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun LoadingState(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun MessageOnlyState(
    message: String,
    modifier: Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CourseMessageState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onRetry, modifier = Modifier.padding(top = YuanyinLayout.inlineSpacing)) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Text("重试", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private fun CourseMessage.displayText(isDetail: Boolean): String =
    when (this) {
        CourseMessage.NotFound -> if (isDetail) "未找到该课程。" else "当前暂无课程。"
        CourseMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
        CourseMessage.Timeout -> "课程加载超时，请稍后重试。"
        CourseMessage.InvalidResponse -> "服务器返回了无法识别的课程数据。"
        CourseMessage.Unexpected -> "课程加载失败，请稍后重试。"
    }

private fun Double.asPrice(): String = "￥${BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()}"
