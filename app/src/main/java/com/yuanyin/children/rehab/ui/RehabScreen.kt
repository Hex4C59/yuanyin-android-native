package com.yuanyin.children.rehab.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.yuanyin.children.rehab.model.RehabVowel
import com.yuanyin.children.ui.InternalMediaVideo
import com.yuanyin.children.ui.LocalAuthenticatedMediaHttpClient

@Composable
fun RehabScreen(
    uiState: RehabUiState,
    onDemoCompleted: () -> Unit,
    onVowelSelected: (RehabVowel) -> Unit,
    onNextVowel: () -> Unit,
    onRecord: () -> Unit,
    onStopRecording: () -> Unit,
    onPermissionDenied: () -> Unit,
    onRetryUpload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resultVideoUrl = uiState.currentResultVideoUrl
    val nextVowel = uiState.nextVowel
    var videoPlaybackFailed by remember(uiState.currentVowel) { mutableStateOf(false) }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onRecord() else onPermissionDenied()
        }
    val requestRecording = {
        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            onRecord()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .testTag("rehab-screen")
                .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().testTag("rehab-header"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("元音康复", style = MaterialTheme.typography.headlineSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "当前元音",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    uiState.currentVowel.displayLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        RehabVowelProgress(
            uiState = uiState,
            onVowelSelected = onVowelSelected,
        )

        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("rehab-media-area"),
        ) {
            if (maxWidth >= 840.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    RehabDemoPanel(
                        uiState = uiState,
                        videoPlaybackFailed = videoPlaybackFailed,
                        onDemoCompleted = onDemoCompleted,
                        onPlaybackFailed = { videoPlaybackFailed = true },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    RehabResultPanel(
                        uiState = uiState,
                        resultVideoUrl = resultVideoUrl,
                        onRetryUpload = onRetryUpload,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RehabDemoPanel(
                        uiState = uiState,
                        videoPlaybackFailed = videoPlaybackFailed,
                        onDemoCompleted = onDemoCompleted,
                        onPlaybackFailed = { videoPlaybackFailed = true },
                        modifier = Modifier.weight(1f),
                    )
                    RehabResultPanel(
                        uiState = uiState,
                        resultVideoUrl = resultVideoUrl,
                        onRetryUpload = onRetryUpload,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        when {
            uiState.isComplete -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        "六个元音已完成",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            nextVowel != null -> {
                FilledTonalButton(
                    onClick = onNextVowel,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("下一项  ${nextVowel.displayLabel}")
                }
            }
        }

        Button(
            onClick = if (uiState.isRecording) onStopRecording else requestRecording,
            enabled = uiState.isRecording || uiState.canRecord,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("rehab-record-action"),
            shape = RoundedCornerShape(6.dp),
        ) {
            Icon(
                imageVector = if (uiState.isRecording) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = null,
            )
            Text(
                text = if (uiState.isRecording) "停止录音" else "开始录音",
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Text(
            text = if (uiState.isRecording) "录音中，5秒后自动停止" else "单次录音最长5秒",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RehabVowelProgress(
    uiState: RehabUiState,
    onVowelSelected: (RehabVowel) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        RehabVowel.entries.forEach { vowel ->
            val completed = vowel in uiState.completedVideoUrls
            FilterChip(
                selected = vowel == uiState.currentVowel,
                onClick = { onVowelSelected(vowel) },
                label = { Text(vowel.displayLabel) },
                enabled = uiState.canSelectVowel(vowel),
                leadingIcon =
                    if (completed) {
                        {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "${vowel.displayLabel}元音已完成",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
            )
        }
    }
}

@Composable
private fun RehabDemoPanel(
    uiState: RehabUiState,
    videoPlaybackFailed: Boolean,
    onDemoCompleted: () -> Unit,
    onPlaybackFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RehabMediaPanel(title = "标准示范", modifier = modifier) {
        if (LocalAuthenticatedMediaHttpClient.current != null) {
            InternalMediaVideo(
                videoUrl = uiState.currentVowel.referenceVideoUrl,
                mediaDescription = "${uiState.currentVowel.displayLabel}元音标准示范",
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                muted = false,
                repeat = false,
                showControls = true,
                autoPlay = false,
                onPlaybackCompleted = onDemoCompleted,
                onPlaybackError = onPlaybackFailed,
            )
        } else {
            VideoPlaceholder("视频准备中")
        }
        Text(
            text =
                when {
                    videoPlaybackFailed -> "示范视频播放失败"
                    uiState.isDemoCompleted -> "示范已完成"
                    else -> "示范未完成"
                },
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (videoPlaybackFailed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
    }
}

@Composable
private fun RehabResultPanel(
    uiState: RehabUiState,
    resultVideoUrl: String?,
    onRetryUpload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RehabMediaPanel(title = "我的发音轨迹", modifier = modifier) {
        when {
            resultVideoUrl != null && LocalAuthenticatedMediaHttpClient.current != null -> {
                InternalMediaVideo(
                    videoUrl = resultVideoUrl,
                    mediaDescription = "${uiState.currentVowel.displayLabel}元音发音轨迹",
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    muted = false,
                    repeat = false,
                    showControls = true,
                    autoPlay = false,
                )
            }
            uiState.isPreparingUpload || uiState.isUploading -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(if (uiState.isUploading) "正在生成发音轨迹" else "正在准备录音")
                    }
                }
            }
            else -> VideoPlaceholder("尚未生成轨迹")
        }

        uiState.message?.let {
            Text(
                text = it.displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (uiState.canRetry) {
            FilledTonalButton(onClick = onRetryUpload) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Text("重试上传", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun RehabMediaPanel(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun VideoPlaceholder(label: String) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.GraphicEq,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                label,
                modifier = Modifier.padding(start = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val RehabMessage.displayText: String
    get() =
        when (this) {
            RehabMessage.CompleteDemoFirst -> "请先完整播放标准示范"
            RehabMessage.PermissionDenied -> "未获得麦克风权限"
            RehabMessage.RecordingBusy -> "录音设备正在使用"
            RehabMessage.RecordingUnavailable -> "当前无法使用录音设备"
            RehabMessage.RecordingInterrupted -> "录音已中断，请重新录音"
            RehabMessage.FileError -> "录音文件处理失败，请重新录音"
            RehabMessage.Offline -> "网络不可用，请检查连接后重试"
            RehabMessage.Timeout -> "轨迹生成超时，可重试本次上传"
            RehabMessage.SessionExpired -> "登录状态已过期，请重新登录"
            RehabMessage.RecordingTooShort -> "有效发音时长不足，请按照标准示范持续发音后重新录音"
            RehabMessage.ServiceRejected -> "轨迹服务未接受本次录音，可重试上传"
            RehabMessage.InvalidResponse -> "轨迹结果无效，可重试上传"
            RehabMessage.Unexpected -> "操作失败，请稍后重试"
        }
