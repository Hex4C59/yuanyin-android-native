package com.yuanyin.children.rehab.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yuanyin.children.core.media.TongueMotionWebView
import com.yuanyin.children.rehab.model.RehabVowel
import com.yuanyin.children.rehab.model.TongueMotion
import com.yuanyin.children.rehab.model.TongueMotionResult
import kotlinx.serialization.json.Json
import org.json.JSONObject

@Composable
fun TongueMotionPanel(
    vowel: RehabVowel,
    result: TongueMotionResult?,
    positionMillis: Long,
    modifier: Modifier = Modifier,
) {
    val owner = LocalLifecycleOwner.current
    var viewer by remember { mutableStateOf<TongueMotionWebView?>(null) }
    var ready by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val payload =
        remember(vowel, result) {
            JSONObject()
                .put("vowel", vowel.code)
                .apply {
                    result?.let { put("motion", JSONObject(Json.encodeToString(TongueMotion.serializer(), it.motion))) }
                }.toString()
        }
    DisposableEffect(owner, viewer) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_STOP -> viewer?.onPause()
                    Lifecycle.Event.ON_START -> viewer?.onResume()
                    else -> Unit
                }
            }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) viewer?.onResume()
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    Column(modifier.testTag("rehab-motion-viewer").semantics { contentDescription = "正常参考与本次录音的完整舌体动画" }) {
        if (!ready && error == null) {
            Text("正在加载舌体动画", style = MaterialTheme.typography.bodySmall)
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            AndroidView(
                factory = { context ->
                    TongueMotionWebView(context)
                        .also {
                            it.onViewerStatus = { loaded, failure ->
                                ready = loaded
                                error = failure
                            }
                            viewer = it
                        }.view
                },
                update = { (it.tag as TongueMotionWebView).showMotion(payload, positionMillis) },
                onRelease = { (it.tag as? TongueMotionWebView)?.releaseViewer() },
                modifier = Modifier.fillMaxSize(),
            )
        }
        error?.let { Text("舌体动画暂不可用：$it", color = MaterialTheme.colorScheme.error) }
    }
}
