package com.yuanyin.children.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelDestination(
    val label: String,
    val emptyLabel: String,
    val icon: ImageVector,
) {
    Training("训练", "暂无训练计划", Icons.Outlined.RecordVoiceOver),
    Rehabilitation("康复", "暂无康复项目", Icons.Outlined.FavoriteBorder),
    Courses("课程", "暂无课程", Icons.Outlined.School),
    News("资讯", "暂无资讯", Icons.AutoMirrored.Outlined.Article),
    Profile("我的", "账户已登录", Icons.Outlined.PersonOutline),
    ;

    companion object {
        // 暂时隐藏康复，保留枚举值以兼容旧版保存的导航状态。
        val visible = entries - Rehabilitation
    }
}
