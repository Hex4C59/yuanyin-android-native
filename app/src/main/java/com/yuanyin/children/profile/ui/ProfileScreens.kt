package com.yuanyin.children.profile.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.yuanyin.children.R
import com.yuanyin.children.profile.model.UserProfile
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.YuanyinLayout

private val LegacyProfileBlue = Color(0xFF03A9F4)
private val LegacyLogoutCoral = Color(0xFFF96D73)

@Composable
fun ProfileHomeScreen(
    uiState: ProfileUiState,
    onRetry: () -> Unit,
    onProfileClick: () -> Unit,
    onLearningHistoryClick: () -> Unit,
    onEvaluationHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
    modifier: Modifier = Modifier,
) {
    when {
        uiState.isLoading || (uiState.profile == null && uiState.message == null) -> ProfileLoadingState(modifier)
        uiState.message != null -> ProfileMessageState(uiState.message, onRetry, modifier)
        uiState.profile != null ->
            ProfileHomeContent(
                profile = uiState.profile,
                onProfileClick = onProfileClick,
                onLearningHistoryClick = onLearningHistoryClick,
                onEvaluationHistoryClick = onEvaluationHistoryClick,
                onSettingsClick = onSettingsClick,
                onLogout = onLogout,
                isSigningOut = isSigningOut,
                modifier = modifier,
            )
    }
}

@Composable
private fun ProfileHomeContent(
    profile: UserProfile,
    onProfileClick: () -> Unit,
    onLearningHistoryClick: () -> Unit,
    onEvaluationHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(LegacyProfileBlue)
                    .clickable(onClick = onProfileClick)
                    .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatar(profile, Modifier.size(76.dp))
            Column(Modifier.weight(1f).padding(start = 18.dp)) {
                Text(profile.name.ifBlank { "未设置" }, color = Color.White, style = MaterialTheme.typography.titleLarge)
                val summary =
                    listOf(
                        profile.province,
                        profile.birthday,
                        profile.sex,
                    ).filter(String::isNotBlank).joinToString("  ")
                if (summary.isNotBlank()) {
                    Text(
                        summary,
                        modifier = Modifier.padding(top = 8.dp),
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "查看个人资料", tint = Color.White)
        }

        Column(Modifier.fillMaxWidth().padding(top = 16.dp).background(MaterialTheme.colorScheme.surface)) {
            ProfileMenuRow(Icons.Outlined.PersonOutline, "个人资料", onProfileClick)
            HorizontalDivider()
            ProfileMenuRow(Icons.Outlined.School, "学习记录", onLearningHistoryClick)
            HorizontalDivider()
            ProfileMenuRow(Icons.AutoMirrored.Outlined.Article, "评估记录", onEvaluationHistoryClick)
            HorizontalDivider()
            ProfileMenuRow(Icons.Outlined.Settings, "设置", onSettingsClick)
        }

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onLogout,
            enabled = !isSigningOut,
            modifier = Modifier.fillMaxWidth(0.8f).widthIn(max = 480.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LegacyLogoutCoral),
            shape = RoundedCornerShape(4.dp),
        ) {
            if (isSigningOut) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text("退出登录")
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = LegacyProfileBlue)
        Text(label, modifier = Modifier.weight(1f).padding(start = 16.dp), style = MaterialTheme.typography.bodyLarge)
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDetailScreen(
    uiState: ProfileUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAvatarClick: () -> Unit = {},
    onNicknameClick: () -> Unit = {},
    onSexClick: () -> Unit = {},
    onBurdenTypeClick: () -> Unit = {},
    onBirthdayClick: () -> Unit = {},
    onProvinceClick: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("个人资料") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = LegacyProfileBlue,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                    ),
            )
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = YuanyinLayout.pageHorizontalPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = YuanyinLayout.contentMaxWidth).fillMaxSize()) {
                when {
                    uiState.isLoading || (uiState.profile == null && uiState.message == null) -> ProfileLoadingState()
                    uiState.message != null -> ProfileMessageState(uiState.message, onRetry)
                    uiState.profile != null ->
                        ProfileDetailContent(
                            profile = uiState.profile,
                            onAvatarClick = onAvatarClick,
                            onNicknameClick = onNicknameClick,
                            onSexClick = onSexClick,
                            onBurdenTypeClick = onBurdenTypeClick,
                            onBirthdayClick = onBirthdayClick,
                            onProvinceClick = onProvinceClick,
                        )
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailContent(
    profile: UserProfile,
    onAvatarClick: () -> Unit,
    onNicknameClick: () -> Unit,
    onSexClick: () -> Unit,
    onBurdenTypeClick: () -> Unit,
    onBirthdayClick: () -> Unit,
    onProvinceClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 18.dp)) {
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            ProfileAvatar(profile, Modifier.size(92.dp).clickable(onClick = onAvatarClick))
        }
        EditableProfileField("昵称", profile.name, onNicknameClick)
        EditableProfileField("病种", profile.burdenType, onBurdenTypeClick)
        EditableProfileField("性别", profile.sex, onSexClick)
        EditableProfileField("生日", profile.birthday, onBirthdayClick)
        EditableProfileField("地域", profile.province, onProvinceClick)
    }
}

@Composable
private fun EditableProfileField(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(58.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value.ifBlank { "未设置" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.padding(start = 8.dp),
            tint = MaterialTheme.colorScheme.outline,
        )
    }
    HorizontalDivider()
}

@Composable
private fun ProfileAvatar(
    profile: UserProfile,
    modifier: Modifier,
) {
    if (profile.avatarUrl.isBlank()) {
        Image(
            painter = painterResource(R.drawable.default_avatar),
            contentDescription = "头像",
            modifier = modifier.clip(CircleShape).background(Color.White),
            contentScale = ContentScale.Crop,
        )
    } else {
        InternalMediaImage(profile.avatarUrl, "头像", modifier.clip(CircleShape), ContentScale.Crop)
    }
}

@Composable
private fun ProfileLoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun ProfileMessageState(
    message: ProfileMessage,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message.displayText(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) { Text("重试") }
    }
}

private fun ProfileMessage.displayText(): String =
    when (this) {
        ProfileMessage.Offline -> "网络不可用，请确认设备已连接缘音内网。"
        ProfileMessage.Timeout -> "服务器连接超时，请稍后重试。"
        ProfileMessage.InvalidResponse -> "服务器返回了无法识别的个人资料。"
        ProfileMessage.Unexpected -> "个人资料加载失败，请稍后重试。"
    }
