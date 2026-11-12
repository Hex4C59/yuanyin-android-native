package com.yuanyin.children.rehab.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
    onPlaybackAction: (RehabPlaybackAction) -> Unit = {},
) {
    val context = LocalContext.current
    var motionReady by remember { mutableStateOf(false) }
    var motionError by remember { mutableStateOf<String?>(null) }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it) onRecord() else onPermissionDenied()
        }
    val busy = uiState.isRecording || uiState.isPreparingUpload || uiState.isUploading
    Column(
        modifier.fillMaxSize().padding(vertical = 10.dp).testTag("rehab-screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth().testTag("rehab-header"), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("元音康复", style = MaterialTheme.typography.headlineSmall)
            Text("当前元音 ${uiState.currentVowel.displayLabel}", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            when {
                motionError != null -> "舌体动画暂不可用：$motionError"
                !motionReady -> "正在加载舌体动画"
                else -> "左侧为正常参考，录音生成后可在右侧对比舌运动"
            },
            style = MaterialTheme.typography.bodySmall,
            color =
                if (motionError !=
                    null
                ) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
        Row(Modifier.fillMaxWidth().testTag("rehab-vowel-progress"), horizontalArrangement = Arrangement.SpaceBetween) {
            RehabVowel.entries.forEach { vowel ->
                FilterChip(
                    selected = vowel == uiState.currentVowel,
                    onClick = { onVowelSelected(vowel) },
                    enabled = uiState.canSelectVowel(vowel),
                    label = {
                        Text(
                            if (vowel in
                                uiState.completedMotions
                            ) {
                                "✓ ${vowel.displayLabel}"
                            } else {
                                vowel.displayLabel
                            },
                        )
                    },
                    modifier = Modifier.testTag("rehab-vowel-${vowel.code}"),
                )
            }
        }
        TongueMotionPanel(
            vowel = uiState.currentVowel,
            result = uiState.currentMotionResult.takeUnless { busy },
            positionMillis = uiState.playbackPositionMillis,
            modifier = Modifier.fillMaxWidth().weight(1f),
            onViewerStatus = { ready, error ->
                motionReady = ready
                motionError = error
            },
        )
        Text(
            if (uiState.isDemoCompleted) "示范已完成" else "先完整播放标准示范，再开始录音",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { onPlaybackAction(RehabPlaybackAction.Reference) },
                enabled = !busy,
                modifier = Modifier.weight(1f),
            ) {
                Text("播放标准示范")
            }
            FilledTonalButton(
                onClick = { onPlaybackAction(RehabPlaybackAction.Recording) },
                enabled = !busy && uiState.currentMotionResult != null,
                modifier = Modifier.weight(1f),
            ) { Text("回看本次录音") }
            FilledTonalButton(
                onClick = { onPlaybackAction(RehabPlaybackAction.Toggle) },
                enabled = !busy && !uiState.isPlaybackPreparing,
                modifier = Modifier.weight(1f),
            ) { Text(if (uiState.isPlaying) "暂停" else "播放") }
        }
        Slider(
            value =
                if (uiState.playbackDurationMillis > 0) {
                    (uiState.playbackPositionMillis.toFloat() / uiState.playbackDurationMillis).coerceIn(0f, 1f)
                } else {
                    0f
                },
            onValueChange = { onPlaybackAction(RehabPlaybackAction.Seek(it)) },
            enabled = !busy && uiState.playbackDurationMillis > 0,
            modifier = Modifier.fillMaxWidth().testTag("rehab-motion-progress"),
        )
        if (uiState.isPreparingUpload || uiState.isUploading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(if (uiState.isUploading) "正在生成本次舌运动" else "正在准备录音")
        }
        uiState.message?.let { Text(it.displayText, color = MaterialTheme.colorScheme.error) }
        if (uiState.canRetry) {
            FilledTonalButton(onClick = onRetryUpload) { Text("重试上传") }
        }
        uiState.nextVowel?.let { next ->
            FilledTonalButton(onClick = onNextVowel, modifier = Modifier.fillMaxWidth()) {
                Text("下一项 ${next.displayLabel}")
            }
        }
        if (uiState.isComplete) Text("六个元音已完成")
        Button(
            onClick = {
                if (uiState.isRecording) {
                    onStopRecording()
                } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    onRecord()
                } else {
                    permission.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            enabled = uiState.isRecording || uiState.canRecord,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("rehab-record-action"),
        ) { Text(if (uiState.isRecording) "停止录音" else "开始录音") }
        Text(
            if (uiState.isRecording) "录音中，3秒后自动停止" else "单次录音最长3秒",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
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
