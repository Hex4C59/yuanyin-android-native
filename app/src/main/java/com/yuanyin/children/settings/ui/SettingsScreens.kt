package com.yuanyin.children.settings.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.yuanyin.children.BuildConfig
import com.yuanyin.children.R
import com.yuanyin.children.ui.YuanyinLayout
import java.util.Locale

private val LegacySettingsBlue = Color(0xFF03A9F4)

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onAbout: () -> Unit,
) {
    var showClearConfirmation by rememberSaveable { mutableStateOf(false) }
    SettingsScaffold("设置", onBack) {
        Column(Modifier.fillMaxWidth()) {
            SettingsSwitchRow("仅Wi-Fi联网", uiState.wifiOnly, onWifiOnlyChange)
            HorizontalDivider()
            SettingsValueRow("下载路径", "手机默认缓存")
            HorizontalDivider()
            SettingsValueRow(
                label = "清除缓存",
                value = if (uiState.isLoadingCache) "计算中" else formatCacheSize(uiState.cacheSizeBytes),
                enabled = !uiState.isClearingCache,
                onClick = { showClearConfirmation = true },
            )
            HorizontalDivider()
            SettingsValueRow("关于", "", onClick = onAbout)
            HorizontalDivider()
            when (uiState.message) {
                SettingsMessage.CacheCleared -> Text("缓存清除完毕", Modifier.padding(16.dp), color = LegacySettingsBlue)
                SettingsMessage.CacheClearFailed ->
                    Text("缓存清除失败，请重试。", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
                null -> Unit
            }
        }
    }
    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("清除缓存") },
            text = { Text("确定清除已缓存的图片和临时文件？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmation = false
                        onClearCache()
                    },
                ) { Text("清除") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text("取消") }
            },
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    SettingsScaffold("关于", onBack) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.app_logo_with_name),
                contentDescription = "缘音",
                modifier = Modifier.fillMaxWidth(0.62f).widthIn(max = 360.dp),
                contentScale = ContentScale.FillWidth,
            )
            Text("版本 ${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "缘音是一款家用言语康复训练软件，支持构音、听觉辨识、声调和词汇学习。",
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            HorizontalDivider(Modifier.padding(vertical = 24.dp))
            Text("联系我们", modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium)
            Text(
                "电话：0795-53481265",
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(32.dp))
            Text("Copyright 2017", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsValueRow(
    label: String,
    value: String,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (value.isNotEmpty()) Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onClick != null) {
            if (!enabled) {
                CircularProgressIndicator(Modifier.padding(start = 12.dp).size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = LegacySettingsBlue,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                    ),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Box(
                Modifier
                    .widthIn(max = YuanyinLayout.contentMaxWidth)
                    .fillMaxSize()
                    .padding(horizontal = YuanyinLayout.pageHorizontalPadding),
            ) { content() }
        }
    }
}

fun formatCacheSize(bytes: Long): String {
    val megabytes = bytes.coerceAtLeast(0) / (1024.0 * 1024.0)
    return String.format(Locale.ROOT, "%.2f M", megabytes)
}
