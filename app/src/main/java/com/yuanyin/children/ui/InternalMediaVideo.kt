package com.yuanyin.children.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.yuanyin.children.R
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import android.graphics.Color as AndroidColor

val LocalAuthenticatedMediaHttpClient = compositionLocalOf<OkHttpClient?> { null }

private const val PUBLIC_MEDIA_HOST = "emotionannotation.siat.ac.cn"
private const val REHAB_REFERENCE_PATH_PREFIX =
    "/lansys/local-media/ai/reference_video_by_vowel/current_reference/"

private fun OkHttpClient.withRehabReferenceRangeWorkaround(): OkHttpClient =
    newBuilder()
        .addNetworkInterceptor { chain ->
            val request = chain.request()
            val stripsBrokenPublicRange =
                request.header("Range") != null &&
                    request.url.host == PUBLIC_MEDIA_HOST &&
                    request.url.encodedPath.startsWith(REHAB_REFERENCE_PATH_PREFIX)
            // 公网代理会给 Range 响应转发完整文件；改用 200 后由 Media3 自行跳过目标偏移。
            chain.proceed(
                if (stripsBrokenPublicRange) {
                    request.newBuilder().removeHeader("Range").build()
                } else {
                    request
                },
            )
        }.build()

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
    var isFullscreen by remember(approvedUrl) { mutableStateOf(false) }
    val mediaHttpClient = remember(okHttpClient) { okHttpClient.withRehabReferenceRangeWorkaround() }
    val videoPlayer =
        remember(context, approvedUrl, mediaHttpClient, muted, repeat, autoPlay) {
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
                        DefaultMediaSourceFactory(OkHttpDataSource.Factory(mediaHttpClient))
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
    Box(modifier) {
        InternalMediaPlayerView(
            videoPlayer = videoPlayer,
            mediaDescription = mediaDescription,
            videoState = videoState,
            showControls = showControls,
            attached = !isFullscreen,
            modifier = Modifier.fillMaxSize(),
            backgroundColor = android.graphics.Color.TRANSPARENT,
        )
        if (!isFullscreen) {
            FullscreenToggle(
                contentDescription = "全屏播放$mediaDescription",
                fullscreen = false,
                onClick = { isFullscreen = true },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            )
        }
    }
    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
        ) {
            FullscreenSystemBarsEffect()
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .testTag("fullscreen-media-video"),
            ) {
                InternalMediaPlayerView(
                    videoPlayer = videoPlayer,
                    mediaDescription = mediaDescription,
                    videoState = videoState,
                    showControls = showControls,
                    attached = true,
                    modifier = Modifier.fillMaxSize(),
                    backgroundColor = android.graphics.Color.BLACK,
                )
                FullscreenToggle(
                    contentDescription = "退出全屏播放$mediaDescription",
                    fullscreen = true,
                    onClick = { isFullscreen = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                )
            }
        }
    }
}

@Composable
@androidx.annotation.OptIn(UnstableApi::class)
@SuppressLint("InflateParams")
private fun InternalMediaPlayerView(
    videoPlayer: ExoPlayer,
    mediaDescription: String,
    videoState: InternalVideoState,
    showControls: Boolean,
    attached: Boolean,
    modifier: Modifier,
    backgroundColor: Int,
) {
    AndroidView(
        factory = { context ->
            (LayoutInflater.from(context).inflate(R.layout.internal_media_player_view, null) as PlayerView).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                useController = showControls
                setBackgroundColor(backgroundColor)
                setShutterBackgroundColor(backgroundColor)
                player = videoPlayer.takeIf { attached }
            }
        },
        modifier =
            modifier.semantics {
                contentDescription = mediaDescription
                stateDescription = videoState.description
            },
        update = {
            it.player = videoPlayer.takeIf { attached }
            it.useController = showControls
            it.setBackgroundColor(backgroundColor)
            it.setShutterBackgroundColor(backgroundColor)
        },
    )
}

@Composable
private fun FullscreenToggle(
    contentDescription: String,
    fullscreen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.background(Color.Black.copy(alpha = 0.62f), CircleShape),
    ) {
        Icon(
            imageVector = if (fullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
            contentDescription = contentDescription,
            tint = Color.White,
        )
    }
}

@Composable
private fun FullscreenSystemBarsEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.apply {
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
            )
            setBackgroundDrawable(AndroidColor.BLACK.toDrawable())
            WindowCompat.setDecorFitsSystemWindows(this, false)
            WindowCompat.getInsetsController(this, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            window?.let {
                WindowCompat.getInsetsController(it, view).show(WindowInsetsCompat.Type.systemBars())
                WindowCompat.setDecorFitsSystemWindows(it, true)
            }
        }
    }
}

private enum class InternalVideoState(
    val description: String,
) {
    Loading("视频加载中"),
    Playing("视频已开始播放"),
    Completed("视频播放完成"),
    Failed("视频播放失败"),
}
