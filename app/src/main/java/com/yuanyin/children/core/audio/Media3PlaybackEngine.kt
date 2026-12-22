package com.yuanyin.children.core.audio

import android.content.Context
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class Media3PlaybackEngine(
    context: Context,
    private val okHttpClient: OkHttpClient,
) : PlaybackEngine {
    private val appContext = context.applicationContext
    private val cacheDirectory = File(appContext.cacheDir, CACHE_DIRECTORY)
    private val databaseProvider = StandaloneDatabaseProvider(appContext)
    private var cache: SimpleCache? = null
    private var player: ExoPlayer? = null
    private var currentUri: String? = null

    override var listener: PlaybackEngine.Listener? = null

    override val positionMillis: Long
        get() = player?.currentPosition?.coerceAtLeast(0) ?: 0

    override val durationMillis: Long?
        get() = player?.duration?.takeIf { it != C.TIME_UNSET && it >= 0 }

    override suspend fun warmUp() {
        if (player != null && cache != null) return
        // Playback serializes creation with stop, release and cache clearing. Finish acquiring
        // resources even on cancellation so they stay owned and can be released normally.
        withContext(NonCancellable + Dispatchers.IO) {
            if (cache == null) cache = createCache()
            if (player == null) player = createPlayer()
        }
    }

    override fun prepare(uri: String) {
        currentUri = uri
        ensurePlayer()
        val mediaItem = MediaItem.fromUri(uri)
        val mediaSourceFactory =
            DefaultMediaSourceFactory(
                if (uri.isHttpUrl()) createCachedDataSourceFactory() else createUpstreamDataSourceFactory(),
            )
        player?.apply {
            playWhenReady = false
            setMediaSource(mediaSourceFactory.createMediaSource(mediaItem))
            prepare()
        }
    }

    override fun pause() {
        player?.pause()
    }

    override fun play() {
        player?.play()
    }

    override fun seekTo(positionMillis: Long) {
        player?.seekTo(positionMillis)
    }

    override fun stop() {
        currentUri = null
        player?.stop()
        player?.clearMediaItems()
    }

    override fun clearCache() {
        releasePlayerAndCache()
        check(cacheDirectory.deleteRecursively() || !cacheDirectory.exists()) { "Media cache could not be cleared" }
    }

    override fun release() {
        releasePlayerAndCache()
    }

    private fun createCache(): SimpleCache {
        check(cacheDirectory.mkdirs() || cacheDirectory.isDirectory) { "Media cache directory is unavailable" }
        return SimpleCache(
            cacheDirectory,
            LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
            databaseProvider,
        )
    }

    private fun createPlayer(): ExoPlayer =
        ExoPlayer
            .Builder(appContext)
            .setLooper(Looper.getMainLooper())
            .setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true,
            ).setHandleAudioBecomingNoisy(true)
            .build()
            .apply { addListener(PlayerListener()) }

    private fun createUpstreamDataSourceFactory(): DefaultDataSource.Factory =
        DefaultDataSource.Factory(appContext, OkHttpDataSource.Factory(okHttpClient))

    private fun createCachedDataSourceFactory(): CacheDataSource.Factory {
        val activeCache = cache ?: createCache().also { cache = it }
        return CacheDataSource
            .Factory()
            .setCache(activeCache)
            .setUpstreamDataSourceFactory(createUpstreamDataSourceFactory())
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private fun releasePlayerAndCache() {
        currentUri = null
        player?.release()
        player = null
        cache?.release()
        cache = null
    }

    private fun ensurePlayer() {
        if (player != null) return
        player = createPlayer()
    }

    private inner class PlayerListener : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> listener?.onReady()
                Player.STATE_ENDED -> listener?.onCompleted()
                Player.STATE_IDLE,
                Player.STATE_BUFFERING,
                -> Unit
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            listener?.onPlayingChanged(isPlaying)
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            if (playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                listener?.onInterrupted(AudioError.AudioFocusDenied)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            listener?.onError(error.toAudioError(currentUri))
        }
    }

    private companion object {
        const val CACHE_DIRECTORY = "media3"
        const val MAX_CACHE_BYTES = 64L * 1024 * 1024
    }
}

private fun PlaybackException.toAudioError(uri: String?): AudioError =
    when (errorCode) {
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        -> AudioError.UnsupportedFormat
        PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
        -> AudioError.DeviceUnavailable
        else ->
            if (errorCodeName.startsWith("ERROR_CODE_IO_")) {
                if (uri?.isHttpUrl() == true) AudioError.Network else AudioError.FileIo
            } else {
                AudioError.Unknown
            }
    }

private fun String.isHttpUrl(): Boolean = startsWith("http://") || startsWith("https://")
