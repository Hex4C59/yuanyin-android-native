package com.yuanyin.children.core.audio

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class VisibleAudioCaptureBoundary(
    private val audioCapture: InterruptibleAudioCapture,
    private val scope: CoroutineScope,
) : DefaultLifecycleObserver {
    override fun onStop(owner: LifecycleOwner) {
        if (audioCapture.state.value is AudioCaptureState.Recording) {
            scope.launch { audioCapture.interrupt(AudioError.AppBackgrounded) }
        }
    }
}
