package com.yuanyin.children.settings.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuanyin.children.BuildConfig
import com.yuanyin.children.R
import com.yuanyin.children.ui.YuanyinLayout
import com.yuanyin.children.ui.YuanyinTopBar
import java.util.Locale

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
                SettingsMessage.CacheCleared ->
                    Text(
                        "缓存清除完毕",
                        Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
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
    val scheme = MaterialTheme.colorScheme
    SettingsScaffold("关于", onBack) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(88.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = scheme.primary,
                    shadowElevation = 2.dp,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "缘音",
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(scheme.primary),
                    )
                }
                Text(
                    text = "缘音",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
                Text(
                    text = "言语康复训练助手",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scheme.primaryContainer,
                ) {
                    Text(
                        text = "版本 ${BuildConfig.VERSION_NAME}",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onPrimaryContainer,
                    )
                }
            }

            Card(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.65f)),
                colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLowest),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        "缘音是一款家用言语康复训练软件，支持构音、听觉辨识、声调和词汇学习。",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurface,
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "联系我们",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        Text(
                            "电话：0795-53481265",
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Copyright © 2026",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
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

@Composable
private fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            YuanyinTopBar(title = title, onBack = onBack)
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
