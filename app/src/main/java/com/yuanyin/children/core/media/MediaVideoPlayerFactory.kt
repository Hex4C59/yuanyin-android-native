package com.yuanyin.children.core.media

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import okhttp3.OkHttpClient

data class MediaVideoRequest(
    val url: String,
    val muted: Boolean,
    val repeat: Boolean,
    val playbackSpeed: Float = 1f,
) {
    init {
        require(playbackSpeed.isFinite() && playbackSpeed > 0f)
    }
}

fun interface MediaVideoPlayerFactory {
    fun create(request: MediaVideoRequest): Player
}

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class Media3VideoPlayerFactory(
    context: Context,
    authenticatedHttpClient: OkHttpClient,
) : MediaVideoPlayerFactory {
    private val appContext = context.applicationContext
    private val mediaHttpClient =
        authenticatedHttpClient
            .newBuilder()
            .addNetworkInterceptor(RehabReferenceRangeInterceptor())
            .build()

    override fun create(request: MediaVideoRequest): Player {
        val approvedUrl = requireNotNull(request.url.approvedInternalMediaUrlOrNull()?.takeIf(String::isNotBlank))
        return ExoPlayer
            .Builder(appContext)
            .build()
            .apply {
                repeatMode = if (request.repeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                volume = if (request.muted) 0f else 1f
                if (request.playbackSpeed != 1f) setPlaybackSpeed(request.playbackSpeed)
                setMediaSource(
                    DefaultMediaSourceFactory(OkHttpDataSource.Factory(mediaHttpClient))
                        .createMediaSource(MediaItem.fromUri(approvedUrl)),
                )
            }
    }
}
