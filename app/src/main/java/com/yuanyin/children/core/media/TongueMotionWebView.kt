package com.yuanyin.children.core.media

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yuanyin.children.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream

/** Displays only bundled PSD graphics. Network, credentials and microphone stay native. */
@SuppressLint("SetJavaScriptEnabled")
class TongueMotionWebView(
    context: Context,
) : WebView(context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val baseUrl = BuildConfig.API_BASE_URL + "bundled-tongue-viewer/"
    private var loaded = false
    private var released = false
    private var payload = "{\"vowel\":\"a\"}"
    private var positionMillis = 0L
    var onViewerStatus: (Boolean, String?) -> Unit = { _, _ -> }

    init {
        settings.javaScriptEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.domStorageEnabled = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.mediaPlaybackRequiresUserGesture = true
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        webViewClient =
            object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean = true

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? =
                    if (request.url.scheme == "data") {
                        null
                    } else {
                        WebResourceResponse(
                            "text/plain",
                            "UTF-8",
                            403,
                            "Blocked",
                            emptyMap(),
                            ByteArrayInputStream(byteArrayOf()),
                        )
                    }

                override fun onPageFinished(
                    view: WebView,
                    url: String,
                ) {
                    if (released || url != baseUrl) return
                    loaded = true
                    applyPayload()
                    pollStatus(0)
                }
            }
        scope.launch {
            try {
                val html =
                    withContext(Dispatchers.IO) {
                        context.applicationContext.assets
                            .open("tongue-motion/index.html")
                            .bufferedReader()
                            .use { it.readText() }
                    }
                if (!released) loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: java.io.IOException) {
                if (!released) onViewerStatus(false, "舌体动画素材读取失败")
            }
        }
    }

    fun showMotion(
        json: String,
        position: Long,
    ) {
        if (released) return
        if (payload != json) {
            payload = json
            if (loaded) {
                applyPayload()
                pollStatus(0)
            }
        }
        positionMillis = position.coerceAtLeast(0)
        if (loaded) evaluateJavascript("window.TongueViewer && window.TongueViewer.seek($positionMillis)", null)
    }

    private fun applyPayload() {
        evaluateJavascript("window.TongueViewer && window.TongueViewer.load($payload)", null)
    }

    private fun pollStatus(attempt: Int) {
        if (released) return
        evaluateJavascript("window.TongueViewer ? JSON.stringify(window.TongueViewer.status()) : null") { encoded ->
            if (released) return@evaluateJavascript
            val status =
                runCatching {
                    val decoded = org.json.JSONTokener(encoded).nextValue() as? String
                    decoded?.let(::JSONObject)
                }.getOrNull()
            val ready = status?.optBoolean("ready") == true
            val error = status?.optString("error")?.takeUnless { it.isBlank() || it == "null" }
            if (ready || error != null) {
                onViewerStatus(ready && error == null, error)
            } else if (attempt < 50) {
                postDelayed({ pollStatus(attempt + 1) }, 200)
            } else {
                onViewerStatus(false, "舌体动画加载超时")
            }
        }
    }

    fun releaseViewer() {
        released = true
        scope.cancel()
        stopLoading()
        removeAllViews()
        destroy()
    }
}
