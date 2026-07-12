package com.yuanyin.children.ui

import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import okhttp3.OkHttpClient

val LocalAuthenticatedMediaHttpClient = compositionLocalOf<OkHttpClient?> { null }

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun InternalMediaVideo(
    videoUrl: String,
    mediaDescription: String,
    modifier: Modifier = Modifier,
) {
    val okHttpClient = requireNotNull(LocalAuthenticatedMediaHttpClient.current)
    val approvedUrl = requireNotNull(videoUrl.approvedInternalMediaUrlOrNull()?.takeIf(String::isNotBlank))
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val videoPlayer =
        remember(context, approvedUrl, okHttpClient) {
            ExoPlayer
                .Builder(context)
                .build()
                .apply {
                    repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
                    volume = 0f
                    setMediaSource(
                        DefaultMediaSourceFactory(OkHttpDataSource.Factory(okHttpClient))
                            .createMediaSource(MediaItem.fromUri(approvedUrl)),
                    )
                    prepare()
                    playWhenReady = true
                }
        }
    DisposableEffect(videoPlayer) {
        onDispose { videoPlayer.release() }
    }
    DisposableEffect(lifecycleOwner, videoPlayer) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> videoPlayer.play()
                    Lifecycle.Event.ON_STOP -> videoPlayer.pause()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                useController = false
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                player = videoPlayer
                contentDescription = mediaDescription
            }
        },
        modifier = modifier,
        update = { it.player = videoPlayer },
    )
}
