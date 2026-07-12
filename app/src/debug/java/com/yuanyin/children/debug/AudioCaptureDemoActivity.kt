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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioPlaybackEvent
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.AudioRecording
import com.yuanyin.children.core.audio.AudioSource
import com.yuanyin.children.core.audio.InterruptibleAudioCapture
import com.yuanyin.children.settings.data.SettingsRepository
import com.yuanyin.children.ui.theme.YuanyinTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AudioCaptureDemoActivity : ComponentActivity() {
    private val viewModel: AudioCaptureDemoViewModel by viewModels {
        val container = (application as YuanyinApplication).appContainer
        AudioCaptureDemoViewModel.factory(
            container.audioFileStore,
            container.audioCapture,
            container.audioPlayback,
            container.settingsRepository,
            intent.getStringExtra(EXTRA_REMOTE_AUDIO_URL),
        )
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

    private companion object {
        const val EXTRA_REMOTE_AUDIO_URL = "remote_audio_url"
    }
}

private data class DemoUiState(
    val captureState: AudioCaptureState = AudioCaptureState.Idle,
    val playbackState: AudioPlaybackState = AudioPlaybackState.Idle,
    val lastRecording: AudioRecording? = null,
    val remoteAvailable: Boolean = false,
    val result: String = "等待录音",
)

private class AudioCaptureDemoViewModel(
    private val fileStore: AudioFileStore,
    private val audioCapture: InterruptibleAudioCapture,
    private val audioPlayback: AudioPlayback,
    private val settingsRepository: SettingsRepository,
    private val remoteAudioUrl: String?,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DemoUiState(remoteAvailable = remoteAudioUrl != null))
    val uiState: StateFlow<DemoUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            audioCapture.state.collect { state ->
                mutableUiState.update { it.copy(captureState = state) }
            }
        }
        viewModelScope.launch {
            audioCapture.events.collect { event ->
                mutableUiState.update { current ->
                    when (event) {
                        is AudioCaptureEvent.Completed ->
                            current.copy(
                                lastRecording = event.recording,
                                result = "完成：${event.recording.byteCount} 字节，${event.recording.durationMillis} 毫秒",
                            )
                        is AudioCaptureEvent.Interrupted ->
                            current.copy(result = "录音中断：${event.error.displayName}")
                    }
                }
            }
        }
        viewModelScope.launch {
            audioPlayback.state.collect { state ->
                mutableUiState.update { current ->
                    current.copy(
                        playbackState = state,
                        result =
                            if (state is AudioPlaybackState.Failed) {
                                "播放失败：${state.error.displayName}"
                            } else {
                                current.result
                            },
                    )
                }
            }
        }
        viewModelScope.launch {
            audioPlayback.events.collect { event ->
                mutableUiState.update { current ->
                    when (event) {
                        is AudioPlaybackEvent.Completed -> current.copy(result = "播放完成")
                        is AudioPlaybackEvent.Interrupted ->
                            current.copy(result = "播放中断：${event.error.displayName}")
                    }
                }
            }
        }
    }

    fun start() {
        viewModelScope.launch {
            when (val file = fileStore.createTemporary(AudioFilePurpose.Recording, AudioContainer.RawPcm)) {
                is AudioFileResult.Failure ->
                    mutableUiState.update { it.copy(result = "无法创建录音文件") }
                is AudioFileResult.Success -> {
                    when (
                        val result =
                            audioCapture.start(
                                file.file,
                                AudioCaptureConfiguration.speechAnalysis(bufferSizeBytes = 4_096),
                            )
                    ) {
                        is AudioOperationResult.Failure ->
                            mutableUiState.update { it.copy(result = "无法录音：${result.error.displayName}") }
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
                    mutableUiState.update {
                        it.copy(
                            lastRecording = result.recording,
                            result = "完成：${result.recording.byteCount} 字节，${result.recording.durationMillis} 毫秒",
                        )
                    }
                is AudioOperationResult.Failure ->
                    mutableUiState.update { it.copy(result = "停止失败：${result.error.displayName}") }
                AudioOperationResult.Accepted -> Unit
            }
        }
    }

    fun interruptForBackground() {
        viewModelScope.launch {
            audioCapture.interrupt(AudioError.AppBackgrounded)
            if (audioPlayback.state.value is AudioPlaybackState.Playing) audioPlayback.pause()
        }
    }

    fun togglePlayback() {
        viewModelScope.launch {
            when (audioPlayback.state.value) {
                is AudioPlaybackState.Playing -> audioPlayback.pause()
                is AudioPlaybackState.Paused -> audioPlayback.resume()
                else -> {
                    val recording = mutableUiState.value.lastRecording
                    if (recording == null) {
                        mutableUiState.update { it.copy(result = "请先完成一段录音") }
                    } else {
                        audioPlayback.play(AudioSource.Local(recording.file))
                    }
                }
            }
        }
    }

    fun stopPlayback() {
        viewModelScope.launch { audioPlayback.stop() }
    }

    fun playRemote() {
        val url = remoteAudioUrl ?: return
        viewModelScope.launch {
            mutableUiState.update { it.copy(result = "正在加载内网音频") }
            audioPlayback.play(AudioSource.Remote(url))
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val cleared = settingsRepository.clearCache()
            mutableUiState.update { current ->
                current.copy(
                    lastRecording = if (cleared) null else current.lastRecording,
                    result = if (cleared) "缓存已清除" else "缓存清除失败",
                )
            }
        }
    }

    fun permissionDenied() {
        mutableUiState.update { it.copy(result = "无法录音：没有麦克风权限") }
    }

    companion object {
        fun factory(
            fileStore: AudioFileStore,
            audioCapture: InterruptibleAudioCapture,
            audioPlayback: AudioPlayback,
            settingsRepository: SettingsRepository,
            remoteAudioUrl: String?,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AudioCaptureDemoViewModel(
                        fileStore,
                        audioCapture,
                        audioPlayback,
                        settingsRepository,
                        remoteAudioUrl,
                    ) as T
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
    val playing = uiState.playbackState is AudioPlaybackState.Playing
    val paused = uiState.playbackState is AudioPlaybackState.Paused
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("音频平台验收", style = MaterialTheme.typography.headlineSmall)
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
        Row(
            Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = viewModel::togglePlayback, enabled = !recording && uiState.lastRecording != null) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                Text(
                    if (playing) {
                        "暂停"
                    } else if (paused) {
                        "继续"
                    } else {
                        "播放"
                    },
                    Modifier.padding(start = 8.dp),
                )
            }
            if (playing || paused) {
                Button(onClick = viewModel::stopPlayback) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Text("停止", Modifier.padding(start = 8.dp))
                }
            }
        }
        Button(
            onClick = viewModel::playRemote,
            enabled = !recording && uiState.remoteAvailable,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Icon(Icons.Default.CloudDownload, contentDescription = null)
            Text("播放内网", Modifier.padding(start = 8.dp))
        }
        Button(
            onClick = viewModel::clearCache,
            modifier = Modifier.padding(top = 12.dp),
        ) {
            Icon(Icons.Default.DeleteSweep, contentDescription = null)
            Text("清除缓存", Modifier.padding(start = 8.dp))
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
            AudioError.AudioFocusDenied -> "音频焦点被占用"
            AudioError.Network -> "内网音频不可用"
            AudioError.UnsupportedFormat -> "音频格式不支持"
            else -> "设备或文件错误"
        }
