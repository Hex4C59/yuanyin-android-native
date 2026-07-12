package com.yuanyin.children.debug

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.YuanyinApplication
import com.yuanyin.children.core.audio.AudioCaptureConfiguration
import com.yuanyin.children.core.audio.AudioCaptureEvent
import com.yuanyin.children.core.audio.AudioCaptureState
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioError
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.InterruptibleAudioCapture
import com.yuanyin.children.ui.theme.YuanyinTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AudioCaptureDemoActivity : ComponentActivity() {
    private val viewModel: AudioCaptureDemoViewModel by viewModels {
        val container = (application as YuanyinApplication).appContainer
        AudioCaptureDemoViewModel.factory(container.audioFileStore, container.audioCapture)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            YuanyinTheme { AudioCaptureDemoScreen(viewModel) }
        }
    }

    override fun onStop() {
        viewModel.interruptForBackground()
        super.onStop()
    }
}

private data class DemoUiState(
    val captureState: AudioCaptureState = AudioCaptureState.Idle,
    val result: String = "等待录音",
)

private class AudioCaptureDemoViewModel(
    private val fileStore: AudioFileStore,
    private val audioCapture: InterruptibleAudioCapture,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DemoUiState())
    val uiState: StateFlow<DemoUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            audioCapture.state.collect { state ->
                mutableUiState.value = mutableUiState.value.copy(captureState = state)
            }
        }
        viewModelScope.launch {
            audioCapture.events.collect { event ->
                mutableUiState.value =
                    when (event) {
                        is AudioCaptureEvent.Completed ->
                            DemoUiState(
                                result = "完成：${event.recording.byteCount} 字节，${event.recording.durationMillis} 毫秒",
                            )
                        is AudioCaptureEvent.Interrupted -> DemoUiState(result = "录音中断：${event.error.displayName}")
                    }
            }
        }
    }

    fun start() {
        viewModelScope.launch {
            when (val file = fileStore.createTemporary(AudioFilePurpose.Recording, AudioContainer.RawPcm)) {
                is AudioFileResult.Failure -> mutableUiState.value = DemoUiState(result = "无法创建录音文件")
                is AudioFileResult.Success -> {
                    when (
                        val result =
                            audioCapture.start(
                                file.file,
                                AudioCaptureConfiguration.speechAnalysis(bufferSizeBytes = 4_096),
                            )
                    ) {
                        is AudioOperationResult.Failure ->
                            mutableUiState.value = DemoUiState(result = "无法录音：${result.error.displayName}")
                        else -> Unit
                    }
                }
            }
        }
    }

    fun stop() {
        viewModelScope.launch {
            when (val result = audioCapture.stop()) {
                is AudioOperationResult.RecordingReady ->
                    mutableUiState.value =
                        DemoUiState(
                            result = "完成：${result.recording.byteCount} 字节，${result.recording.durationMillis} 毫秒",
                        )
                is AudioOperationResult.Failure ->
                    mutableUiState.value = DemoUiState(result = "停止失败：${result.error.displayName}")
                AudioOperationResult.Accepted -> Unit
            }
        }
    }

    fun interruptForBackground() {
        viewModelScope.launch { audioCapture.interrupt(AudioError.AppBackgrounded) }
    }

    fun permissionDenied() {
        mutableUiState.value = DemoUiState(result = "无法录音：没有麦克风权限")
    }

    companion object {
        fun factory(
            fileStore: AudioFileStore,
            audioCapture: InterruptibleAudioCapture,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AudioCaptureDemoViewModel(fileStore, audioCapture) as T
            }
    }
}

@Composable
private fun AudioCaptureDemoScreen(viewModel: AudioCaptureDemoViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                viewModel.start()
            } else {
                viewModel.permissionDenied()
            }
        }
    val recording = uiState.captureState is AudioCaptureState.Recording
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("录音平台验收", style = MaterialTheme.typography.headlineSmall)
        Text(uiState.result, Modifier.padding(vertical = 24.dp))
        Button(
            onClick = {
                if (recording) {
                    viewModel.stop()
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
        ) {
            Icon(if (recording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
            Text(if (recording) "停止" else "录音", Modifier.padding(start = 8.dp))
        }
    }
}

private val AudioError.displayName: String
    get() =
        when (this) {
            AudioError.PermissionDenied -> "没有麦克风权限"
            AudioError.Busy -> "已有录音任务"
            AudioError.InputDeviceChanged -> "输入设备变化"
            AudioError.AppBackgrounded -> "应用进入后台"
            else -> "设备或文件错误"
        }
