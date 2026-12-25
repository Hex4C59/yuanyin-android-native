package com.yuanyin.children.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// 部分平板兼容窗口没有上报底部手势条，仍需保留一段安全距离。
@Composable
internal fun Modifier.questionBottomInsets(minimum: Dp = 16.dp): Modifier =
    windowInsetsPadding(
        WindowInsets.safeContent.only(WindowInsetsSides.Bottom).union(WindowInsets(bottom = minimum)),
    )

internal enum class QuestionActionTone {
    Outlined,
    Tinted,
    Primary,
    Record,
}

@Composable
internal fun QuestionActionBar(content: @Composable QuestionActionScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val short = maxHeight < 300.dp
        val large = !short && maxWidth >= 552.dp
        val showLabels = !short && maxWidth >= 660.dp
        val wideLabels = maxWidth >= 900.dp
        // 宽屏显示带中文标签的大触控按钮；窄屏或低矮窗口优先保留 48dp 以上触控范围，避免重叠。
        val actions =
            when {
                large ->
                    QuestionActionScope(
                        buttonHeight = 68.dp,
                        iconSize = if (showLabels) 26.dp else 36.dp,
                        showLabels = showLabels,
                        wideLabels = wideLabels,
                    )
                !short && maxWidth >= 300.dp ->
                    QuestionActionScope(
                        buttonHeight = 56.dp,
                        iconSize = 28.dp,
                        showLabels = false,
                        wideLabels = false,
                    )
                else ->
                    QuestionActionScope(
                        buttonHeight = 48.dp,
                        iconSize = 24.dp,
                        showLabels = false,
                        wideLabels = false,
                    )
            }
        FlowRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .questionBottomInsets(if (large) 32.dp else 16.dp)
                    .padding(horizontal = if (large) 12.dp else 0.dp, vertical = if (short) 4.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            actions.content()
        }
    }
}

internal class QuestionActionScope(
    private val buttonHeight: Dp,
    val iconSize: Dp,
    private val showLabels: Boolean,
    private val wideLabels: Boolean,
) {
    @Composable
    fun ActionButton(
        onClick: () -> Unit,
        enabled: Boolean,
        prominent: Boolean = false,
        tone: QuestionActionTone = if (prominent) QuestionActionTone.Primary else QuestionActionTone.Outlined,
        label: String? = null,
        contentDescription: String? = null,
        trailingIcon: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        val colors = MaterialTheme.colorScheme
        val isHeroAction = tone == QuestionActionTone.Record || tone == QuestionActionTone.Primary
        val containerColor =
            when (tone) {
                QuestionActionTone.Record -> colors.secondary
                QuestionActionTone.Primary -> colors.primary
                QuestionActionTone.Tinted -> colors.primaryContainer
                QuestionActionTone.Outlined -> colors.surfaceContainerLowest
            }
        val contentColor =
            when (tone) {
                QuestionActionTone.Record -> colors.onSecondary
                QuestionActionTone.Primary -> colors.onPrimary
                QuestionActionTone.Tinted -> colors.onPrimaryContainer
                QuestionActionTone.Outlined -> colors.onSurface
            }
        val border =
            if (tone == QuestionActionTone.Outlined) {
                BorderStroke(
                    1.dp,
                    if (enabled) colors.outlineVariant else colors.outlineVariant.copy(alpha = 0.45f),
                )
            } else {
                null
            }
        val shape = if (isHeroAction) CircleShape else RoundedCornerShape(16.dp)
        val displayLabel = label?.takeIf { showLabels }
        val minWidth =
            when {
                displayLabel == null -> buttonHeight
                isHeroAction && wideLabels -> 164.dp
                isHeroAction -> 132.dp
                wideLabels -> 124.dp
                else -> 104.dp
            }
        val horizontalPadding =
            when {
                displayLabel == null -> 0.dp
                isHeroAction && wideLabels -> 28.dp
                isHeroAction -> 20.dp
                wideLabels -> 20.dp
                else -> 14.dp
            }
        val buttonModifier =
            Modifier
                .defaultMinSize(minWidth = minWidth, minHeight = buttonHeight)
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics(mergeDescendants = true) {
                            this.contentDescription = contentDescription
                        }
                    } else {
                        Modifier
                    },
                )
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = buttonModifier,
            shape = shape,
            border = border,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor =
                        if (tone == QuestionActionTone.Outlined) {
                            colors.surfaceContainerLow
                        } else {
                            colors.surfaceContainerHigh
                        },
                    disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.42f),
                ),
            elevation =
                if (isHeroAction && enabled) {
                    ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp)
                } else {
                    ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
                },
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 0.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!trailingIcon) {
                    content()
                }
                if (displayLabel != null) {
                    Text(
                        text = displayLabel,
                        style =
                            if (isHeroAction) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                if (trailingIcon) {
                    content()
                }
            }
        }
    }

    @Composable
    fun ActionIcon(
        imageVector: ImageVector,
        contentDescription: String?,
    ) {
        Icon(imageVector, contentDescription, modifier = Modifier.size(iconSize))
    }
}
