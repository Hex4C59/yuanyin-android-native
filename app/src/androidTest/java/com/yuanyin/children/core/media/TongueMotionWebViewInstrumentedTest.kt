package com.yuanyin.children.core.media

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.viewinterop.AndroidView
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yuanyin.children.MainActivity
import com.yuanyin.children.rehab.ui.RehabScreen
import com.yuanyin.children.rehab.ui.RehabUiState
import org.json.JSONObject
import org.json.JSONTokener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class TongueMotionWebViewInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun rehabilitationLayoutKeepsTheEmbeddedDocumentVisible() {
        val status = AtomicReference<Pair<Boolean, String?>?>(null)
        val webView = AtomicReference<TongueMotionWebView?>(null)
        composeRule.activity.setContent {
            RehabScreen(
                uiState = RehabUiState(),
                onDemoCompleted = {},
                onVowelSelected = {},
                onNextVowel = {},
                onRecord = {},
                onStopRecording = {},
                onPermissionDenied = {},
                onRetryUpload = {},
            )
        }
        composeRule.waitUntil(5_000) {
            composeRule.runOnUiThread { webView.set(findViewer(composeRule.activity.window.decorView)) }
            webView.get() != null
        }
        composeRule.runOnUiThread {
            val viewer = webView.get()!!
            val original = viewer.onViewerStatus
            viewer.onViewerStatus = { ready, error ->
                original(ready, error)
                status.set(ready to error)
            }
            viewer.showMotion("{\"vowel\":\"o\"}", 0)
        }
        composeRule.waitUntil(30_000) { status.get() != null }
        assertNull(status.get()?.second)
        assertEquals(true, status.get()?.first)
        composeRule.onNodeWithText("左侧为正常参考，录音生成后可在右侧对比舌运动").assertIsDisplayed()
        composeRule.runOnUiThread {
            assertTrue(webView.get()!!.view.isShown)
            assertTrue(webView.get()!!.view.width > 0 && webView.get()!!.view.height > 0)
            assertTrue(
                webView
                    .get()!!
                    .view.settings.blockNetworkLoads,
            )
        }
    }

    @Test
    fun bundledReferenceRendersTwoCanvasesAndRespondsToNativeSeek() {
        val status = AtomicReference<Pair<Boolean, String?>?>(null)
        val webView = AtomicReference<TongueMotionWebView?>(null)
        composeRule.activity.setContent {
            AndroidView(
                factory = { context ->
                    TongueMotionWebView(context)
                        .also { viewer ->
                            viewer.onViewerStatus = { ready, error -> status.set(ready to error) }
                            webView.set(viewer)
                        }.view
                },
                onRelease = { (it.tag as? TongueMotionWebView)?.releaseViewer() },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composeRule.waitUntil(timeoutMillis = 30_000) { status.get() != null }
        assertNull("Viewer error: ${status.get()?.second}", status.get()?.second)
        assertEquals(true, status.get()?.first)

        val document = AtomicReference<JSONObject?>(null)
        composeRule.runOnUiThread {
            webView.get()!!.view.evaluateJavascript(
                "JSON.stringify({canvases:document.querySelectorAll('canvas').length," +
                    "labels:document.body.innerText,frames:window.TongueViewer.status().frames," +
                    "width:document.documentElement.clientWidth,height:document.documentElement.clientHeight})",
            ) { encoded -> document.set(JSONObject(JSONTokener(encoded).nextValue() as String)) }
        }
        composeRule.waitUntil(5_000) { document.get() != null }
        val initial = document.get()!!
        assertEquals(2, initial.getInt("canvases"))
        assertTrue(initial.getString("labels").contains("正常参考舌运动"))
        assertTrue(initial.getString("labels").contains("本次录音舌运动"))
        assertTrue(initial.getInt("frames") > 0)
        assertTrue(initial.getInt("width") > 0 && initial.getInt("height") > 0)

        val seek = AtomicReference<JSONObject?>(null)
        composeRule.runOnUiThread {
            webView.get()!!.showMotion("{\"vowel\":\"a\"}", 600)
            webView.get()!!.view.evaluateJavascript("JSON.stringify(window.TongueViewer.status())") { encoded ->
                seek.set(JSONObject(JSONTokener(encoded).nextValue() as String))
            }
        }
        composeRule.waitUntil(5_000) { seek.get() != null }
        assertTrue(seek.get()!!.isNull("error"))
        assertTrue(seek.get()!!.getInt("frames") > initial.getInt("frames"))
    }

    private fun findViewer(view: View): TongueMotionWebView? {
        if (view is WebView && view.tag is TongueMotionWebView) return view.tag as TongueMotionWebView
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findViewer(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }
}
