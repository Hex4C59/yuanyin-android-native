package com.yuanyin.children.evaluation.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector

data class EvaluationVisual(
    val icon: ImageVector,
    val subtitle: String,
    val badgeTag: String,
)

fun resolveEvaluationVisual(
    title: String,
    defaultDescription: String,
): EvaluationVisual =
    when {
        title.contains("评估结果") || title.contains("结果") ->
            EvaluationVisual(
                icon = Icons.Outlined.Assessment,
                subtitle = defaultDescription,
                badgeTag = "综合报告",
            )
        title.contains("声强") || title.contains("音量") ->
            EvaluationVisual(
                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                subtitle = "检测发声响度与音量控制稳定性",
                badgeTag = "响度指标",
            )
        title.contains("音长") || title.contains("持续") ->
            EvaluationVisual(
                icon = Icons.Outlined.Timer,
                subtitle = "检测气息支撑与持续发声时长",
                badgeTag = "气息时长",
            )
        title.contains("音高") || title.contains("声调") ->
            EvaluationVisual(
                icon = Icons.Outlined.AutoGraph,
                subtitle = "检测基频变化与音高调节能力",
                badgeTag = "音高曲线",
            )
        title.contains("嗓音") || title.contains("音质") ->
            EvaluationVisual(
                icon = Icons.Outlined.GraphicEq,
                subtitle = "检测嗓音清澈度与声带振动质量",
                badgeTag = "嗓音特征",
            )
        title.contains("清晰度") || title.contains("构音") ->
            EvaluationVisual(
                icon = Icons.Outlined.RecordVoiceOver,
                subtitle = "检测声韵母构音准确度与清晰度",
                badgeTag = "构音清晰",
            )
        title.contains("流利") || title.contains("语速") ->
            EvaluationVisual(
                icon = Icons.Outlined.Speed,
                subtitle = "检测连续表达节律与语流顺畅度",
                badgeTag = "语流节律",
            )
        else ->
            EvaluationVisual(
                icon = Icons.Outlined.GraphicEq,
                subtitle = defaultDescription,
                badgeTag = "发音评估",
            )
    }
