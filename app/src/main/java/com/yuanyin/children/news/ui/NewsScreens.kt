package com.yuanyin.children.news.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuanyin.children.R
import com.yuanyin.children.news.model.NewsDetail
import com.yuanyin.children.news.model.NewsSummary
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.YuanyinLayout

private val LegacyNewsBlue = Color(0xFF03A9F4)
private val LegacyHelpRed = Color(0xFFD32F2F)

@Composable
fun NewsListScreen(
    uiState: NewsListUiState,
    onRetry: () -> Unit,
    onNewsClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        !uiState.hasLoaded || (uiState.isLoading && uiState.news.isEmpty()) ->
            NewsLoadingState(modifier)
        uiState.message != null ->
            NewsMessageState(
                message = uiState.message.displayText(isDetail = false),
                onRetry = onRetry,
                modifier = modifier,
            )
        uiState.news.isEmpty() ->
            NewsMessageOnlyState(message = "当前暂无资讯。", modifier = modifier)
        else ->
            NewsList(
                news = uiState.news,
                isRefreshing = uiState.isLoading,
                onRetry = onRetry,
                onNewsClick = onNewsClick,
                modifier = modifier,
            )
    }
}

@Composable
private fun NewsList(
    news: List<NewsSummary>,
    isRefreshing: Boolean,
    onRetry: () -> Unit,
    onNewsClick: (Int) -> Unit,
    modifier: Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = YuanyinLayout.sectionSpacing),
        verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onRetry, enabled = !isRefreshing) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新资讯")
                    }
                }
            }
        }
        items(items = news, key = NewsSummary::id) { item ->
            NewsCard(news = item, onClick = { onNewsClick(item.id) })
        }
    }
}

@Composable
private fun NewsCard(
    news: NewsSummary,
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
                imageUrl = news.imageUrl,
                contentDescription = news.title,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
            )
            Text(
                text = listOf(news.title, news.time).filter(String::isNotBlank).joinToString(" "),
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (news.content.isNotBlank()) {
            Text(
                text = news.content,
                modifier = Modifier.padding(12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsDetailScreen(
    uiState: NewsDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    var showHelp by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("资讯详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { showHelp = true }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "帮助",
                            tint = LegacyHelpRed,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = LegacyNewsBlue,
                        navigationIconContentColor = Color.White,
                        titleContentColor = Color.White,
                        actionIconContentColor = Color.White,
                    ),
            )
        },
    ) { contentPadding ->
        when {
            uiState.isLoading -> NewsLoadingState(Modifier.padding(contentPadding))
            uiState.message != null ->
                NewsMessageState(
                    message = uiState.message.displayText(isDetail = true),
                    onRetry = onRetry,
                    modifier = Modifier.padding(contentPadding),
                )
            uiState.news != null ->
                NewsDetailContent(
                    news = uiState.news,
                    modifier = Modifier.padding(contentPadding),
                )
            else -> NewsLoadingState(Modifier.padding(contentPadding))
        }
    }

    if (showHelp) {
        NewsHelpDialog(onDismiss = { showHelp = false })
    }
}

@Composable
fun ExpandedNewsBrowser(
    listUiState: NewsListUiState,
    detailUiState: NewsDetailUiState?,
    onListRetry: () -> Unit,
    onNewsClick: (Int) -> Unit,
    onDetailRetry: () -> Unit,
    onCloseDetail: () -> Unit,
) {
    if (detailUiState == null) {
        NewsListScreen(
            uiState = listUiState,
            onRetry = onListRetry,
            onNewsClick = onNewsClick,
        )
        return
    }
    Row(Modifier.fillMaxSize()) {
        NewsListScreen(
            uiState = listUiState,
            onRetry = onListRetry,
            onNewsClick = onNewsClick,
            modifier = Modifier.weight(0.46f).padding(end = YuanyinLayout.inlineSpacing),
        )
        Box(Modifier.weight(0.54f).fillMaxSize()) {
            NewsDetailPane(detailUiState, onDetailRetry, onCloseDetail)
        }
    }
}

@Composable
private fun NewsDetailPane(
    uiState: NewsDetailUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    var showHelp by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "资讯详情",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "关闭资讯详情")
            }
            IconButton(onClick = { showHelp = true }) {
                Icon(Icons.Default.Info, contentDescription = "帮助", tint = LegacyHelpRed)
            }
        }
        HorizontalDivider()
        Box(Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> NewsLoadingState(Modifier)
                uiState.message != null ->
                    NewsMessageState(
                        message = uiState.message.displayText(isDetail = true),
                        onRetry = onRetry,
                        modifier = Modifier,
                    )
                uiState.news != null -> NewsDetailContent(uiState.news, Modifier)
                else -> NewsMessageOnlyState("选择资讯查看详情", Modifier)
            }
        }
    }
    if (showHelp) {
        NewsHelpDialog(onDismiss = { showHelp = false })
    }
}

@Composable
private fun NewsDetailContent(
    news: NewsDetail,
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
        verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
    ) {
        item {
            Text(
                text = news.title,
                modifier =
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        if (news.time.isNotBlank()) {
            item {
                Text(news.time, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (news.content.isNotBlank()) {
            item {
                Text(
                    text = news.content,
                    modifier =
                        Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(news.images) { image ->
            Column(
                modifier =
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                InternalMediaImage(
                    imageUrl = image.url,
                    contentDescription = image.title.ifBlank { news.title },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(6.dp)),
                )
                if (image.title.isNotBlank()) {
                    Text(
                        text = image.title,
                        modifier = Modifier.padding(top = 6.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.news_qr_code),
                    contentDescription = "缘音种声二维码",
                    modifier = Modifier.size(132.dp),
                )
                Text("缘音种声", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun NewsHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("帮助") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("联系人：张嘉玲")
                Text("联系电话：0755-86392177")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
    )
}

@Composable
private fun NewsLoadingState(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun NewsMessageOnlyState(
    message: String,
    modifier: Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NewsMessageState(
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

private fun NewsMessage.displayText(isDetail: Boolean): String =
    when (this) {
        NewsMessage.NotFound -> if (isDetail) "未找到该资讯。" else "当前暂无资讯。"
        NewsMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
        NewsMessage.Timeout -> "资讯加载超时，请稍后重试。"
        NewsMessage.InvalidResponse -> "服务器返回了无法识别的资讯数据。"
        NewsMessage.Unexpected -> "资讯加载失败，请稍后重试。"
    }
