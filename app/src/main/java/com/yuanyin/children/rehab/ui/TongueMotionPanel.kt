package com.yuanyin.children.rehab.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
    onViewerStatus: (Boolean, String?) -> Unit = { _, _ -> },
) {
    val owner = LocalLifecycleOwner.current
    var viewer by remember { mutableStateOf<TongueMotionWebView?>(null) }
    val statusCallback by rememberUpdatedState(onViewerStatus)
    val payload =
        remember(vowel, result) {
            JSONObject()
                .put("vowel", vowel.code)
                .apply {
                    result?.let { put("motion", JSONObject(Json.encodeToString(TongueMotion.serializer(), it.motion))) }
                }.toString()
        }
    LaunchedEffect(payload) { statusCallback(false, null) }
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
    AndroidView(
        factory = { context ->
            TongueMotionWebView(context)
                .also {
                    it.onViewerStatus = { loaded, failure -> statusCallback(loaded, failure) }
                    viewer = it
                }.view
        },
        update = { (it.tag as TongueMotionWebView).showMotion(payload, positionMillis) },
        onRelease = { (it.tag as? TongueMotionWebView)?.releaseViewer() },
        modifier =
            modifier.fillMaxSize().testTag("rehab-motion-viewer").semantics {
                contentDescription = "正常参考与本次录音的完整舌体动画"
            },
    )
}
