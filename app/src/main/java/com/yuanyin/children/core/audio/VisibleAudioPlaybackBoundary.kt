package com.yuanyin.children.core.audio

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class VisibleAudioPlaybackBoundary(
    private val audioPlayback: AudioPlayback,
    private val scope: CoroutineScope,
) : DefaultLifecycleObserver {
    override fun onStop(owner: LifecycleOwner) {
        when (audioPlayback.state.value) {
            is AudioPlaybackState.Preloading -> scope.launch { audioPlayback.stop() }
            is AudioPlaybackState.Playing -> scope.launch { audioPlayback.pause() }
            else -> Unit
        }
    }
}
