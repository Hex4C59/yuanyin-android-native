package com.yuanyin.children.core.media

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yuanyin.children.BuildConfig
import org.json.JSONObject
import java.io.ByteArrayInputStream

/** Displays only bundled PSD graphics. Network, credentials and microphone stay native. */
@SuppressLint("SetJavaScriptEnabled")
class TongueMotionWebView(
    context: Context,
) {
    val view = WebView(context)
    private val handler = Handler(Looper.getMainLooper())
    private val loadTimeout = Runnable { reportStatus(false, "舌体动画加载超时") }
    private val viewerUrl = BuildConfig.API_BASE_URL + "bundled-tongue-viewer/index.html"
    private var loaded = false
    private var released = false
    private var payload = "{\"vowel\":\"a\"}"
    private var positionMillis = 0L
    var onViewerStatus: (Boolean, String?) -> Unit = { _, _ -> }

    init {
        view.tag = this
        view.layoutParams =
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        view.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        view.settings.javaScriptEnabled = true
        view.settings.allowFileAccess = false
        view.settings.allowContentAccess = false
        view.settings.blockNetworkLoads = true
        view.settings.domStorageEnabled = false
        view.settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        view.settings.mediaPlaybackRequiresUserGesture = true
        view.isVerticalScrollBarEnabled = false
        view.isHorizontalScrollBarEnabled = false
        view.setBackgroundColor(android.graphics.Color.WHITE)
        view.webViewClient =
            object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean = request.url.toString() != viewerUrl

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? = responseFor(request.url.toString(), request.isForMainFrame)

                @Suppress("OVERRIDE_DEPRECATION")
                override fun shouldInterceptRequest(
                    view: WebView,
                    url: String,
                ): WebResourceResponse? = responseFor(url, true)

                @Suppress("OVERRIDE_DEPRECATION")
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    url: String,
                ): Boolean = url != viewerUrl

                private fun responseFor(
                    url: String,
                    mainFrame: Boolean,
                ): WebResourceResponse? {
                    if (mainFrame && url == viewerUrl) {
                        return try {
                            WebResourceResponse(
                                "text/html",
                                "UTF-8",
                                200,
                                "OK",
                                mapOf("Cache-Control" to "no-store"),
                                context.applicationContext.assets.open("tongue-motion/index.html"),
                            )
                        } catch (_: java.io.IOException) {
                            handler.post { reportStatus(false, "舌体动画素材读取失败") }
                            blockedResponse()
                        }
                    }
                    return if (url.startsWith("data:", ignoreCase = true)) null else blockedResponse()
                }

                private fun blockedResponse() =
                    WebResourceResponse(
                        "text/plain",
                        "UTF-8",
                        403,
                        "Blocked",
                        emptyMap(),
                        ByteArrayInputStream(byteArrayOf()),
                    )

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (request.isForMainFrame) reportStatus(false, "舌体动画页面加载失败")
                }

                override fun onPageFinished(
                    view: WebView,
                    url: String,
                ) {
                    if (released || url != viewerUrl) return
                    loaded = true
                    applyPayload()
                    pollStatus(0)
                }
            }
        // Stream the bundled page through this exact intercepted URL. It never
        // reaches the network and avoids passing a large HTML string to the host.
        view.loadUrl(viewerUrl)
        handler.postDelayed(loadTimeout, 15_000)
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
        if (loaded) view.evaluateJavascript("window.TongueViewer && window.TongueViewer.seek($positionMillis)", null)
    }

    private fun applyPayload() {
        view.evaluateJavascript("window.TongueViewer && window.TongueViewer.load($payload)", null)
    }

    private fun pollStatus(attempt: Int) {
        if (released) return
        view.evaluateJavascript(
            "window.TongueViewer ? JSON.stringify(window.TongueViewer.status()) : null",
        ) { encoded ->
            if (released) return@evaluateJavascript
            val status =
                runCatching {
                    val decoded = org.json.JSONTokener(encoded).nextValue() as? String
                    decoded?.let(::JSONObject)
                }.getOrNull()
            val ready = status?.optBoolean("ready") == true
            val error = status?.optString("error")?.takeUnless { it.isBlank() || it == "null" }
            if (ready || error != null) {
                reportStatus(ready && error == null, error)
            } else if (attempt < 50) {
                handler.postDelayed({ pollStatus(attempt + 1) }, 200)
            } else {
                reportStatus(false, "舌体动画加载超时")
            }
        }
    }

    private fun reportStatus(
        ready: Boolean,
        error: String?,
    ) {
        if (released) return
        handler.removeCallbacks(loadTimeout)
        if (ready) {
            view.requestLayout()
            view.postInvalidateOnAnimation()
        }
        onViewerStatus(ready, error)
    }

    fun onPause() = view.onPause()

    fun onResume() = view.onResume()

    fun releaseViewer() {
        released = true
        handler.removeCallbacksAndMessages(null)
        view.stopLoading()
        view.removeAllViews()
        view.tag = null
        view.destroy()
    }
}
