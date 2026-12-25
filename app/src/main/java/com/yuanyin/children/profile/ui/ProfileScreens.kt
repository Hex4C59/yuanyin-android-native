package com.yuanyin.children.profile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuanyin.children.R
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.profile.model.UserProfile
import com.yuanyin.children.ui.InternalMediaImage
import com.yuanyin.children.ui.YuanyinLayout
import com.yuanyin.children.ui.YuanyinTopBar

private val ProfileCardShape = RoundedCornerShape(20.dp)
private const val PROFILE_SUMMARY_TAG = "profile-summary"
private const val PROFILE_ACTIONS_TAG = "profile-actions"
private const val PROFILE_LOGOUT_TAG = "profile-logout"

@Composable
fun ProfileHomeScreen(
    uiState: ProfileUiState,
    modifier: Modifier = Modifier,
    userMode: UserMode = UserMode.Elder,
    onRetry: () -> Unit,
    onProfileClick: () -> Unit,
    onLearningHistoryClick: () -> Unit,
    onEvaluationHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onUserModeChange: (UserMode) -> Unit = {},
    isSelectingUserMode: Boolean = false,
    userModeSelectionFailed: Boolean = false,
    onDismissUserModeSelectionFailure: () -> Unit = {},
    onLogout: () -> Unit,
    isSigningOut: Boolean,
) {
    var isModeDialogVisible by remember { mutableStateOf(false) }
    var requestedMode by remember(userMode, isModeDialogVisible) { mutableStateOf(userMode) }
    var hasSubmittedMode by remember(isModeDialogVisible) { mutableStateOf(false) }

    LaunchedEffect(userMode, isSelectingUserMode, hasSubmittedMode) {
        if (hasSubmittedMode && !isSelectingUserMode && requestedMode == userMode) {
            isModeDialogVisible = false
            hasSubmittedMode = false
        }
    }

    when {
        uiState.isLoading || (uiState.profile == null && uiState.message == null) -> ProfileLoadingState(modifier)
        uiState.message != null -> ProfileMessageState(uiState.message, onRetry, modifier)
        uiState.profile != null ->
            ProfileHomeContent(
                profile = uiState.profile,
                userMode = userMode,
                onProfileClick = onProfileClick,
                onLearningHistoryClick = onLearningHistoryClick,
                onEvaluationHistoryClick = onEvaluationHistoryClick,
                onSettingsClick = onSettingsClick,
                onUserModeClick = {
                    onDismissUserModeSelectionFailure()
                    isModeDialogVisible = true
                },
                onLogout = onLogout,
                isSigningOut = isSigningOut,
                modifier = modifier,
            )
    }

    if (isModeDialogVisible) {
        UserModeSelectionDialog(
            currentMode = userMode,
            requestedMode = requestedMode,
            isSaving = isSelectingUserMode,
            hasFailed = userModeSelectionFailed,
            onModeSelected = {
                requestedMode = it
                hasSubmittedMode = false
                onDismissUserModeSelectionFailure()
            },
            onConfirm = {
                hasSubmittedMode = true
                onUserModeChange(requestedMode)
            },
            onDismiss = {
                if (!isSelectingUserMode) {
                    isModeDialogVisible = false
                    onDismissUserModeSelectionFailure()
                }
            },
        )
    }
}

@Composable
private fun ProfileHomeContent(
    profile: UserProfile,
    userMode: UserMode,
    onProfileClick: () -> Unit,
    onLearningHistoryClick: () -> Unit,
    onEvaluationHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onUserModeClick: () -> Unit,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val expanded = maxWidth >= YuanyinLayout.listDetailMinWidth
        val portraitTablet = maxWidth >= 600.dp && maxHeight >= 700.dp
        val scrollState = rememberScrollState()

        if (expanded) {
            if (maxHeight >= 480.dp) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(Modifier.width(312.dp).fillMaxHeight()) {
                        ProfileSummaryCard(
                            profile = profile,
                            userMode = userMode,
                            expanded = true,
                            onClick = onProfileClick,
                            onUserModeClick = onUserModeClick,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            fillsHeight = true,
                        )
                        Spacer(Modifier.height(20.dp))
                        ProfileLogoutButton(
                            onLogout = onLogout,
                            isSigningOut = isSigningOut,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    ProfileActionGrid(
                        onProfileClick = onProfileClick,
                        onLearningHistoryClick = onLearningHistoryClick,
                        onEvaluationHistoryClick = onEvaluationHistoryClick,
                        onSettingsClick = onSettingsClick,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fillsHeight = true,
                    )
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(scrollState)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(Modifier.width(312.dp)) {
                            ProfileSummaryCard(
                                profile = profile,
                                userMode = userMode,
                                expanded = true,
                                onClick = onProfileClick,
                                onUserModeClick = onUserModeClick,
                            )
                            Spacer(Modifier.height(20.dp))
                            ProfileLogoutButton(
                                onLogout = onLogout,
                                isSigningOut = isSigningOut,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        ProfileActionGrid(
                            onProfileClick = onProfileClick,
                            onLearningHistoryClick = onLearningHistoryClick,
                            onEvaluationHistoryClick = onEvaluationHistoryClick,
                            onSettingsClick = onSettingsClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        } else if (portraitTablet) {
            val actionCardHeight = if (maxHeight >= 960.dp) 200.dp else 168.dp
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    ProfileSummaryCard(
                        profile = profile,
                        userMode = userMode,
                        expanded = false,
                        onClick = onProfileClick,
                        onUserModeClick = onUserModeClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(20.dp))
                    ProfileActionGrid(
                        onProfileClick = onProfileClick,
                        onLearningHistoryClick = onLearningHistoryClick,
                        onEvaluationHistoryClick = onEvaluationHistoryClick,
                        onSettingsClick = onSettingsClick,
                        modifier = Modifier.fillMaxWidth(),
                        cardHeight = actionCardHeight,
                    )
                    Spacer(Modifier.height(20.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ProfileLogoutButton(
                            onLogout = onLogout,
                            isSigningOut = isSigningOut,
                            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                        )
                    }
                }
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProfileSummaryCard(
                    profile = profile,
                    userMode = userMode,
                    expanded = false,
                    onClick = onProfileClick,
                    onUserModeClick = onUserModeClick,
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                ProfileActionGrid(
                    onProfileClick = onProfileClick,
                    onLearningHistoryClick = onLearningHistoryClick,
                    onEvaluationHistoryClick = onEvaluationHistoryClick,
                    onSettingsClick = onSettingsClick,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                )
                Spacer(Modifier.height(20.dp))
                ProfileLogoutButton(
                    onLogout = onLogout,
                    isSigningOut = isSigningOut,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ProfileSummaryCard(
    profile: UserProfile,
    userMode: UserMode,
    expanded: Boolean,
    onClick: () -> Unit,
    onUserModeClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillsHeight: Boolean = false,
) {
    val summary =
        listOf(
            profile.province,
            profile.birthday,
            profile.sex,
        ).filter(String::isNotBlank).joinToString("  ")

    Card(
        onClick = onClick,
        modifier = modifier.testTag(PROFILE_SUMMARY_TAG),
        shape = ProfileCardShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        if (expanded) {
            Column(
                modifier =
                    if (fillsHeight) {
                        Modifier.fillMaxSize().padding(24.dp)
                    } else {
                        Modifier.fillMaxWidth().heightIn(min = 260.dp).padding(24.dp)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(3.dp, MaterialTheme.colorScheme.primaryContainer),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    ProfileAvatar(profile, Modifier.padding(4.dp).size(92.dp))
                }
                Text(
                    text = profile.name.ifBlank { "未设置" },
                    modifier = Modifier.padding(top = 16.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                ProfileModeLabel(
                    userMode = userMode,
                    onClick = onUserModeClick,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        modifier = Modifier.padding(top = 10.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                Surface(
                    modifier = Modifier.padding(top = 18.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "查看资料",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "查看个人资料",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    ProfileAvatar(profile, Modifier.padding(3.dp).size(72.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 18.dp)) {
                    Text(
                        text = profile.name.ifBlank { "未设置" },
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ProfileModeLabel(
                        userMode = userMode,
                        onClick = onUserModeClick,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            modifier = Modifier.padding(top = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "查看个人资料",
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
private fun ProfileModeLabel(
    userMode: UserMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = userMode.modeLabel, style = MaterialTheme.typography.labelLarge)
            Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = "切换使用模式",
                modifier = Modifier.padding(start = 6.dp).size(18.dp),
            )
        }
    }
}

@Composable
private fun UserModeSelectionDialog(
    currentMode: UserMode,
    requestedMode: UserMode,
    isSaving: Boolean,
    hasFailed: Boolean,
    onModeSelected: (UserMode) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("切换使用模式") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("切换后，课程和训练内容会按所选模式刷新。")
                val colors = MaterialTheme.colorScheme
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    UserMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = requestedMode == mode,
                            onClick = { onModeSelected(mode) },
                            enabled = !isSaving,
                            shape = SegmentedButtonDefaults.itemShape(index, UserMode.entries.size),
                            colors =
                                SegmentedButtonDefaults.colors(
                                    activeContainerColor = colors.primaryContainer,
                                    activeContentColor = colors.onPrimaryContainer,
                                    inactiveContainerColor = colors.surfaceContainerLow,
                                    inactiveContentColor = colors.onSurfaceVariant,
                                    activeBorderColor = colors.outlineVariant,
                                    inactiveBorderColor = colors.outlineVariant,
                                ),
                            label = { Text(mode.modeLabel) },
                        )
                    }
                }
                if (hasFailed) {
                    Text(
                        text = "模式切换未生效，请稍后重试。",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isSaving && requestedMode != currentMode,
            ) {
                if (isSaving) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("确认切换")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") }
        },
    )
}

@Composable
private fun ProfileActionGrid(
    onProfileClick: () -> Unit,
    onLearningHistoryClick: () -> Unit,
    onEvaluationHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillsHeight: Boolean = false,
    cardHeight: Dp = 128.dp,
) {
    Column(
        modifier =
            if (fillsHeight) {
                modifier.fillMaxHeight().testTag(PROFILE_ACTIONS_TAG)
            } else {
                modifier.testTag(PROFILE_ACTIONS_TAG)
            },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier =
                if (fillsHeight) {
                    Modifier.fillMaxWidth().weight(1f)
                } else {
                    Modifier.fillMaxWidth()
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProfileActionCard(
                icon = Icons.Outlined.PersonOutline,
                label = "个人资料",
                subtitle = "头像与基础信息",
                onClick = onProfileClick,
                modifier = Modifier.weight(1f),
                fillsHeight = fillsHeight,
                cardHeight = cardHeight,
            )
            ProfileActionCard(
                icon = Icons.Outlined.School,
                label = "学习记录",
                subtitle = "课程练习次数",
                onClick = onLearningHistoryClick,
                modifier = Modifier.weight(1f),
                fillsHeight = fillsHeight,
                cardHeight = cardHeight,
            )
        }
        Row(
            modifier =
                if (fillsHeight) {
                    Modifier.fillMaxWidth().weight(1f)
                } else {
                    Modifier.fillMaxWidth()
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProfileActionCard(
                icon = Icons.AutoMirrored.Outlined.Article,
                label = "评估记录",
                subtitle = "历史发音得分",
                onClick = onEvaluationHistoryClick,
                modifier = Modifier.weight(1f),
                fillsHeight = fillsHeight,
                cardHeight = cardHeight,
            )
            ProfileActionCard(
                icon = Icons.Outlined.Settings,
                label = "设置",
                subtitle = "网络、缓存与关于",
                onClick = onSettingsClick,
                modifier = Modifier.weight(1f),
                fillsHeight = fillsHeight,
                cardHeight = cardHeight,
            )
        }
    }
}

@Composable
private fun ProfileActionCard(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillsHeight: Boolean = false,
    cardHeight: Dp = 128.dp,
) {
    Card(
        onClick = onClick,
        modifier =
            if (fillsHeight) {
                modifier.fillMaxHeight().testTag("profile-action-$label")
            } else {
                modifier.height(cardHeight).testTag("profile-action-$label")
            },
        shape = ProfileCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Text(
                text = label,
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ProfileLogoutButton(
    onLogout: () -> Unit,
    isSigningOut: Boolean,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onLogout,
        enabled = !isSigningOut,
        modifier = modifier.heightIn(min = 50.dp).testTag(PROFILE_LOGOUT_TAG),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.secondary,
            ),
        shape = CircleShape,
    ) {
        if (isSigningOut) {
            CircularProgressIndicator(
                Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.secondary,
            )
        } else {
            Text("退出登录", style = MaterialTheme.typography.labelLarge)
        }
    }
}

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
            YuanyinTopBar(title = "个人资料", onBack = onBack)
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
