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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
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
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.yuanyin.children.R
import com.yuanyin.children.core.media.MediaVideoPlayerFactory
import com.yuanyin.children.core.media.MediaVideoRequest
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import kotlinx.coroutines.delay
import kotlin.math.roundToLong
import android.graphics.Color as AndroidColor

val LocalMediaVideoPlayerFactory = compositionLocalOf<MediaVideoPlayerFactory?> { null }

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun InternalMediaVideo(
    videoUrl: String,
    mediaDescription: String,
    modifier: Modifier = Modifier,
    muted: Boolean = true,
    repeat: Boolean = true,
    showControls: Boolean = false,
    showFullscreenToggle: Boolean = true,
    autoPlay: Boolean = true,
    maxPlaybackDurationMillis: Long? = null,
    playbackSpeed: Float = 1f,
    onFirstFrameRendered: () -> Unit = {},
    onPlaybackCompleted: () -> Unit = {},
    onPlaybackError: () -> Unit = {},
) {
    require(maxPlaybackDurationMillis == null || maxPlaybackDurationMillis > 0)
    require(playbackSpeed.isFinite() && playbackSpeed > 0f)
    val playerFactory = requireNotNull(LocalMediaVideoPlayerFactory.current)
    val approvedUrl = requireNotNull(videoUrl.approvedInternalMediaUrlOrNull()?.takeIf(String::isNotBlank))
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFirstFrameRendered by rememberUpdatedState(onFirstFrameRendered)
    val currentOnPlaybackCompleted by rememberUpdatedState(onPlaybackCompleted)
    val currentOnPlaybackError by rememberUpdatedState(onPlaybackError)
    var videoState by remember(approvedUrl, playbackSpeed) { mutableStateOf(InternalVideoState.Loading) }
    var isFullscreen by remember(approvedUrl) { mutableStateOf(false) }
    var isViewAttached by remember(approvedUrl, playbackSpeed) { mutableStateOf(false) }
    val videoPlayer =
        remember(playerFactory, approvedUrl, muted, repeat, autoPlay, playbackSpeed) {
            playerFactory
                .create(
                    MediaVideoRequest(
                        url = approvedUrl,
                        muted = muted,
                        repeat = repeat,
                        playbackSpeed = playbackSpeed,
                    ),
                ).apply {
                    addListener(
                        object : Player.Listener {
                            override fun onRenderedFirstFrame() {
                                if (videoState == InternalVideoState.Loading) {
                                    videoState = InternalVideoState.Playing
                                    currentOnFirstFrameRendered()
                                }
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
                    playWhenReady = false
                    prepare()
                }
        }
    LaunchedEffect(videoPlayer, autoPlay, isViewAttached) {
        if (autoPlay && isViewAttached && videoState != InternalVideoState.Completed) {
            videoPlayer.playWhenReady = true
        }
    }
    LaunchedEffect(videoPlayer, videoState, maxPlaybackDurationMillis, playbackSpeed) {
        if (videoState != InternalVideoState.Playing || maxPlaybackDurationMillis == null) return@LaunchedEffect
        val reachedCutoff =
            awaitMediaPlaybackCutoff(
                player = videoPlayer,
                maxPlaybackDurationMillis = maxPlaybackDurationMillis,
                playbackSpeed = playbackSpeed,
            )
        if (reachedCutoff && videoState == InternalVideoState.Playing) {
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
                    Lifecycle.Event.ON_START -> {
                        if (autoPlay && isViewAttached && videoState != InternalVideoState.Completed) {
                            videoPlayer.play()
                        }
                    }
                    Lifecycle.Event.ON_STOP -> videoPlayer.pause()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val showInlinePlayer =
        when (videoState) {
            InternalVideoState.Playing,
            InternalVideoState.Completed,
            -> true
            InternalVideoState.Loading -> showControls
            InternalVideoState.Failed -> false
        }
    Box(modifier) {
        InternalMediaPlayerView(
            videoPlayer = videoPlayer,
            mediaDescription = mediaDescription,
            videoState = videoState,
            showControls = showControls,
            attached = !isFullscreen && videoState != InternalVideoState.Failed,
            onAttached = { isViewAttached = true },
            modifier = Modifier.fillMaxSize().alpha(if (showInlinePlayer) 1f else HIDDEN_SURFACE_ALPHA),
            backgroundColor = android.graphics.Color.TRANSPARENT,
        )
        if (showFullscreenToggle && !isFullscreen && videoState != InternalVideoState.Failed) {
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
    videoPlayer: Player,
    mediaDescription: String,
    videoState: InternalVideoState,
    showControls: Boolean,
    attached: Boolean,
    modifier: Modifier,
    backgroundColor: Int,
    onAttached: () -> Unit = {},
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
                if (attached) onAttached()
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
            if (attached) onAttached()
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

internal suspend fun awaitMediaPlaybackCutoff(
    player: Player,
    maxPlaybackDurationMillis: Long,
    playbackSpeed: Float,
    pollIntervalMillis: Long = MEDIA_CUTOFF_POLL_INTERVAL_MILLIS,
): Boolean {
    require(maxPlaybackDurationMillis > 0L)
    require(playbackSpeed.isFinite() && playbackSpeed > 0f)
    require(pollIntervalMillis > 0L)
    val startedPositionMillis = player.currentPosition.coerceAtLeast(0L)
    var elapsedActiveMillis = 0L
    var lastObservedPositionMillis = startedPositionMillis
    while (true) {
        val state = player.playbackState
        if (state == Player.STATE_ENDED || state == Player.STATE_IDLE) return false
        val mediaDuration = player.duration.takeIf { it > 0L }
        val targetMediaMillis =
            mediaDuration?.let { minOf(it, maxPlaybackDurationMillis) } ?: maxPlaybackDurationMillis
        val currentPosition = player.currentPosition.coerceAtLeast(0L)
        if (currentPosition >= targetMediaMillis) return true
        if (currentPosition > lastObservedPositionMillis) {
            lastObservedPositionMillis = currentPosition
        }
        delay(pollIntervalMillis)
        if (player.isPlaying) {
            elapsedActiveMillis += pollIntervalMillis
            val remainingMediaMillis = (targetMediaMillis - startedPositionMillis).coerceAtLeast(1L)
            val fallbackWallMillis =
                (remainingMediaMillis / playbackSpeed.toDouble())
                    .roundToLong()
                    .coerceAtLeast(1L) + MEDIA_CUTOFF_FALLBACK_GRACE_MILLIS
            if (lastObservedPositionMillis == startedPositionMillis && elapsedActiveMillis >= fallbackWallMillis) {
                return true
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

private const val HIDDEN_SURFACE_ALPHA = 0.01f
private const val MEDIA_CUTOFF_POLL_INTERVAL_MILLIS = 24L
private const val MEDIA_CUTOFF_FALLBACK_GRACE_MILLIS = 2_000L
