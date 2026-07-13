package com.yuanyin.children.ui

import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

val LocalAuthenticatedMediaHttpClient = compositionLocalOf<OkHttpClient?> { null }

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun InternalMediaVideo(
    videoUrl: String,
    mediaDescription: String,
    modifier: Modifier = Modifier,
    muted: Boolean = true,
    repeat: Boolean = true,
    showControls: Boolean = false,
    autoPlay: Boolean = true,
    maxPlaybackDurationMillis: Long? = null,
    onPlaybackCompleted: () -> Unit = {},
    onPlaybackError: () -> Unit = {},
) {
    require(maxPlaybackDurationMillis == null || maxPlaybackDurationMillis > 0)
    val okHttpClient = requireNotNull(LocalAuthenticatedMediaHttpClient.current)
    val approvedUrl = requireNotNull(videoUrl.approvedInternalMediaUrlOrNull()?.takeIf(String::isNotBlank))
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnPlaybackCompleted by rememberUpdatedState(onPlaybackCompleted)
    val currentOnPlaybackError by rememberUpdatedState(onPlaybackError)
    var videoState by remember(approvedUrl) { mutableStateOf(InternalVideoState.Loading) }
    val videoPlayer =
        remember(context, approvedUrl, okHttpClient, muted, repeat, autoPlay) {
            ExoPlayer
                .Builder(context)
                .build()
                .apply {
                    repeatMode =
                        if (repeat) {
                            androidx.media3.common.Player.REPEAT_MODE_ONE
                        } else {
                            androidx.media3.common.Player.REPEAT_MODE_OFF
                        }
                    volume = if (muted) 0f else 1f
                    setMediaSource(
                        DefaultMediaSourceFactory(OkHttpDataSource.Factory(okHttpClient))
                            .createMediaSource(MediaItem.fromUri(approvedUrl)),
                    )
                    addListener(
                        object : Player.Listener {
                            override fun onRenderedFirstFrame() {
                                videoState = InternalVideoState.Playing
                            }

                            override fun onPlayerError(error: PlaybackException) {
                                videoState = InternalVideoState.Failed
                                currentOnPlaybackError()
                            }

                            override fun onPlaybackStateChanged(playbackState: Int) {
                                if (playbackState == Player.STATE_ENDED && videoState != InternalVideoState.Completed) {
                                    videoState = InternalVideoState.Completed
                                    currentOnPlaybackCompleted()
                                }
                            }
                        },
                    )
                    prepare()
                    playWhenReady = autoPlay
                }
        }
    LaunchedEffect(videoPlayer, videoState, maxPlaybackDurationMillis) {
        if (videoState != InternalVideoState.Playing || maxPlaybackDurationMillis == null) return@LaunchedEffect
        val mediaDuration = videoPlayer.duration.takeIf { it > 0 }
        val playbackDuration = mediaDuration?.let { minOf(it, maxPlaybackDurationMillis) } ?: maxPlaybackDurationMillis
        delay(playbackDuration)
        if (videoState == InternalVideoState.Playing) {
            videoPlayer.pause()
            videoState = InternalVideoState.Completed
            currentOnPlaybackCompleted()
        }
    }
    DisposableEffect(videoPlayer) {
        onDispose { videoPlayer.release() }
    }
    DisposableEffect(lifecycleOwner, videoPlayer) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> if (autoPlay) videoPlayer.play()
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
                useController = showControls
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                player = videoPlayer
            }
        },
        modifier =
            modifier.semantics {
                contentDescription = mediaDescription
                stateDescription = videoState.description
            },
        update = {
            it.player = videoPlayer
            it.useController = showControls
        },
    )
}

private enum class InternalVideoState(
    val description: String,
) {
    Loading("视频加载中"),
    Playing("视频已开始播放"),
    Completed("视频播放完成"),
    Failed("视频播放失败"),
}
