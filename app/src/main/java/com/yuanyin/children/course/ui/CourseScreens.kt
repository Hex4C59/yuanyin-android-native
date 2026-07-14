package com.yuanyin.children.course.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.YuanyinLayout
import com.yuanyin.children.ui.YuanyinTopBar
import java.math.BigDecimal

@Composable
fun CourseListScreen(
    uiState: CourseListUiState,
    onRetry: () -> Unit,
    onCourseClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    purchaseUiState: CoursePurchaseUiState = CoursePurchaseUiState(),
    onToggleCourseSelection: (Int) -> Unit = {},
    onSelectAll: (Boolean) -> Unit = {},
    onRequestPurchase: (List<Int>) -> Unit = {},
    onConfirmPurchase: () -> Unit = {},
    onDismissPurchase: () -> Unit = {},
    onClearPurchaseMessage: () -> Unit = {},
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
                purchaseUiState = purchaseUiState,
                onToggleCourseSelection = onToggleCourseSelection,
                onSelectAll = onSelectAll,
                onRequestPurchase = onRequestPurchase,
                modifier = modifier,
            )
    }
    CoursePurchaseDialogs(
        courses = uiState.courses.map(CourseSummary::toPurchaseItem),
        uiState = purchaseUiState,
        onConfirm = onConfirmPurchase,
        onDismiss = onDismissPurchase,
        onClearMessage = onClearPurchaseMessage,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseGrid(
    courses: List<CourseSummary>,
    isRefreshing: Boolean,
    onRetry: () -> Unit,
    onCourseClick: (Int) -> Unit,
    purchaseUiState: CoursePurchaseUiState,
    onToggleCourseSelection: (Int) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onRequestPurchase: (List<Int>) -> Unit,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns =
            when {
                maxWidth >= YuanyinLayout.listDetailMinWidth -> GridCells.Fixed(4)
                maxWidth >= 600.dp -> GridCells.Fixed(3)
                maxWidth >= 336.dp -> GridCells.Fixed(2)
                else -> GridCells.Fixed(1)
            }
        Column(Modifier.fillMaxSize()) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    if (!isRefreshing) {
                        onRetry()
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                LazyVerticalGrid(
                    columns = columns,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = YuanyinLayout.inlineSpacing),
                    horizontalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                    verticalArrangement = Arrangement.spacedBy(YuanyinLayout.inlineSpacing),
                ) {
                    items(items = courses, key = CourseSummary::id) { course ->
                        CourseCard(
                            course = course,
                            selected = course.id in purchaseUiState.selectedCourseIds,
                            onClick = { onCourseClick(course.id) },
                            onToggleSelection = { onToggleCourseSelection(course.id) },
                            onPurchase = { onRequestPurchase(listOf(course.id)) },
                        )
                    }
                }
            }
            CoursePurchaseBar(
                courses = courses,
                uiState = purchaseUiState,
                onSelectAll = onSelectAll,
                onPurchase = onRequestPurchase,
            )
        }
    }
}

@Composable
private fun CourseCard(
    course: CourseSummary,
    selected: Boolean,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onPurchase: () -> Unit,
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
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            ) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onToggleSelection() },
                    modifier = Modifier.semantics { contentDescription = "选择${course.title}" },
                )
            }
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
        FilledTonalButton(
            onClick = onPurchase,
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
        ) {
            Icon(Icons.Default.ShoppingCart, contentDescription = null)
            Text("直接购买", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
fun CourseDetailScreen(
    uiState: CourseDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    purchaseUiState: CoursePurchaseUiState = CoursePurchaseUiState(),
    onRequestPurchase: (List<Int>) -> Unit = {},
    onConfirmPurchase: () -> Unit = {},
    onDismissPurchase: () -> Unit = {},
    onClearPurchaseMessage: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            YuanyinTopBar(title = "课程详情", onBack = onBack)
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
                    onPurchase = { onRequestPurchase(listOf(uiState.course.id)) },
                    modifier = Modifier.padding(contentPadding),
                )
            else -> LoadingState(Modifier.padding(contentPadding))
        }
    }
    CoursePurchaseDialogs(
        courses = listOfNotNull(uiState.course?.toPurchaseItem()),
        uiState = purchaseUiState,
        onConfirm = onConfirmPurchase,
        onDismiss = onDismissPurchase,
        onClearMessage = onClearPurchaseMessage,
    )
}

@Composable
fun ExpandedCourseBrowser(
    listUiState: CourseListUiState,
    detailUiState: CourseDetailUiState?,
    onListRetry: () -> Unit,
    onCourseClick: (Int) -> Unit,
    onDetailRetry: () -> Unit,
    onCloseDetail: () -> Unit,
    purchaseUiState: CoursePurchaseUiState = CoursePurchaseUiState(),
    onToggleCourseSelection: (Int) -> Unit = {},
    onSelectAll: (Boolean) -> Unit = {},
    onRequestPurchase: (List<Int>) -> Unit = {},
    onConfirmPurchase: () -> Unit = {},
    onDismissPurchase: () -> Unit = {},
    onClearPurchaseMessage: () -> Unit = {},
) {
    if (detailUiState == null) {
        CourseListScreen(
            uiState = listUiState,
            onRetry = onListRetry,
            onCourseClick = onCourseClick,
            purchaseUiState = purchaseUiState,
            onToggleCourseSelection = onToggleCourseSelection,
            onSelectAll = onSelectAll,
            onRequestPurchase = onRequestPurchase,
            onConfirmPurchase = onConfirmPurchase,
            onDismissPurchase = onDismissPurchase,
            onClearPurchaseMessage = onClearPurchaseMessage,
        )
        return
    }
    CourseDetailPane(
        uiState = detailUiState,
        onRetry = onDetailRetry,
        onClose = onCloseDetail,
        onPurchase = { onRequestPurchase(listOfNotNull(detailUiState.courseId)) },
    )
    CoursePurchaseDialogs(
        courses = listOfNotNull(detailUiState.course?.toPurchaseItem()),
        uiState = purchaseUiState,
        onConfirm = onConfirmPurchase,
        onDismiss = onDismissPurchase,
        onClearMessage = onClearPurchaseMessage,
    )
}

@Composable
private fun CourseDetailPane(
    uiState: CourseDetailUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onPurchase: () -> Unit,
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
                uiState.course != null -> CourseDetailContent(uiState.course, onPurchase, Modifier)
                else -> MessageOnlyState("选择课程查看详情", Modifier)
            }
        }
    }
}

@Composable
private fun CourseDetailContent(
    course: CourseDetail,
    onPurchase: () -> Unit,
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
                Button(onClick = onPurchase, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null)
                    Text("直接购买", modifier = Modifier.padding(start = 8.dp))
                }
                CourseSection(title = "| 课程介绍", body = course.description)
                CourseSection(title = "| 课程内容", body = course.content)
            }
        }
    }
}

@Composable
private fun CoursePurchaseBar(
    courses: List<CourseSummary>,
    uiState: CoursePurchaseUiState,
    onSelectAll: (Boolean) -> Unit,
    onPurchase: (List<Int>) -> Unit,
) {
    val selectedCourses = courses.filter { it.id in uiState.selectedCourseIds }
    val allSelected = courses.isNotEmpty() && selectedCourses.size == courses.size
    Surface(tonalElevation = 2.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(8.dp)) {
            val selectionControl: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = allSelected,
                        onCheckedChange = { onSelectAll(!allSelected) },
                    )
                    Text("全选")
                }
            }
            val summary: @Composable () -> Unit = {
                Text(
                    "已选 ${selectedCourses.size} 门 · ${selectedCourses.sumOf { it.price }.asPrice()}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val purchaseButton: @Composable () -> Unit = {
                Button(
                    onClick = { onPurchase(selectedCourses.map(CourseSummary::id)) },
                    enabled = selectedCourses.isNotEmpty() && !uiState.isSubmitting,
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null)
                    Text("购买", modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (maxWidth < 520.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        selectionControl()
                        Spacer(Modifier.weight(1f))
                        summary()
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        purchaseButton()
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    selectionControl()
                    summary()
                    Spacer(Modifier.weight(1f))
                    purchaseButton()
                }
            }
        }
    }
}

@Composable
private fun CoursePurchaseDialogs(
    courses: List<CoursePurchaseItem>,
    uiState: CoursePurchaseUiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onClearMessage: () -> Unit,
) {
    if (uiState.confirmationCourseIds.isNotEmpty()) {
        val selectedCourses =
            uiState.confirmationCourseIds.map { id ->
                courses.firstOrNull { it.id == id } ?: CoursePurchaseItem(id, "课程 #$id", 0.0)
            }
        AlertDialog(
            onDismissRequest = { if (!uiState.isSubmitting) onDismiss() },
            title = { Text("确认购买") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("已选择 ${selectedCourses.size} 门课程，标价合计 ${selectedCourses.sumOf { it.price }.asPrice()}。")
                    Text("当前为免费领取，不会产生扣款。", fontWeight = FontWeight.SemiBold)
                    selectedCourses.take(3).forEach { Text("· ${it.title}") }
                    if (selectedCourses.size > 3) Text("另有 ${selectedCourses.size - 3} 门课程")
                    uiState.message?.takeIf { it != CoursePurchaseMessage.Success }?.let { message ->
                        Text(message.displayText(), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = onConfirm, enabled = !uiState.isSubmitting) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("确认领取")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss, enabled = !uiState.isSubmitting) { Text("取消") }
            },
        )
    } else if (uiState.message == CoursePurchaseMessage.Success) {
        AlertDialog(
            onDismissRequest = onClearMessage,
            title = { Text("购买成功") },
            text = { Text("课程已加入“我的课程”，可以前往训练页面开始学习。") },
            confirmButton = { TextButton(onClick = onClearMessage) { Text("知道了") } },
        )
    }
}

private data class CoursePurchaseItem(
    val id: Int,
    val title: String,
    val price: Double,
)

private fun CourseSummary.toPurchaseItem(): CoursePurchaseItem = CoursePurchaseItem(id, title, price)

private fun CourseDetail.toPurchaseItem(): CoursePurchaseItem = CoursePurchaseItem(id, title, price)

private fun CoursePurchaseMessage.displayText(): String =
    when (this) {
        CoursePurchaseMessage.Success -> "购买成功。"
        CoursePurchaseMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
        CoursePurchaseMessage.Timeout -> "购买请求超时，请重试。"
        CoursePurchaseMessage.Rejected -> "课程暂时无法购买，请刷新后重试。"
        CoursePurchaseMessage.InvalidResponse -> "服务器返回了无法识别的购买结果。"
        CoursePurchaseMessage.Unexpected -> "购买失败，请稍后重试。"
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
