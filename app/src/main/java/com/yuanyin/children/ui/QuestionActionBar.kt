package com.yuanyin.children.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// 部分平板兼容窗口没有上报底部手势条，仍需保留一段安全距离。
@Composable
internal fun Modifier.questionBottomInsets(minimum: Dp = 16.dp): Modifier =
    windowInsetsPadding(
        WindowInsets.safeContent.only(WindowInsetsSides.Bottom).union(WindowInsets(bottom = minimum)),
    )

@Composable
internal fun QuestionActionBar(content: @Composable QuestionActionScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val short = maxHeight < 300.dp
        val large = !short && maxWidth >= 552.dp
        // 一行最多五个操作。小窗口优先保留题面和 48dp 触控范围，极窄时允许换行。
        val actions =
            when {
                large -> QuestionActionScope(68.dp, 38.dp)
                !short && maxWidth >= 300.dp -> QuestionActionScope(56.dp, 32.dp)
                else -> QuestionActionScope(48.dp, 28.dp)
            }
        FlowRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .questionBottomInsets(if (large) 32.dp else 16.dp)
                    .padding(horizontal = if (large) 12.dp else 0.dp, vertical = if (short) 4.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            actions.content()
        }
    }
}

internal class QuestionActionScope(
    private val buttonSize: Dp,
    val iconSize: Dp,
) {
    @Composable
    fun ActionButton(
        onClick: () -> Unit,
        enabled: Boolean,
        prominent: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        val colors = MaterialTheme.colorScheme
        FilledIconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(buttonSize),
            colors =
                IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (prominent) colors.primary else colors.surfaceVariant,
                    contentColor = if (prominent) colors.onPrimary else colors.onSurfaceVariant,
                ),
        ) { content() }
    }

    @Composable
    fun ActionIcon(
        imageVector: ImageVector,
        contentDescription: String,
    ) {
        Icon(imageVector, contentDescription, modifier = Modifier.size(iconSize))
    }
}
