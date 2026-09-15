package com.yuanyin.children.core.media

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RehabReferenceRangeInterceptorTest {
    @Test
    fun productionPolicyMatchesOnlyApprovedHttpsReferencePathWithRange() {
        val affected =
            request(
                "https://emotionannotation.siat.ac.cn/lansys/local-media/ai/" +
                    "reference_video_by_vowel/current_reference/a/reference.mp4",
            )
        assertTrue(isBrokenRehabReferenceRangeRequest(affected))

        assertFalse(
            isBrokenRehabReferenceRangeRequest(
                request("https://emotionannotation.siat.ac.cn/lansys/local-media/course/reference.mp4"),
            ),
        )
        assertFalse(
            isBrokenRehabReferenceRangeRequest(
                request(
                    "https://example.com/lansys/local-media/ai/" +
                        "reference_video_by_vowel/current_reference/a/reference.mp4",
                ),
            ),
        )
        assertFalse(
            isBrokenRehabReferenceRangeRequest(
                request(
                    "http://emotionannotation.siat.ac.cn/lansys/local-media/ai/" +
                        "reference_video_by_vowel/current_reference/a/reference.mp4",
                ),
            ),
        )
        assertFalse(
            isBrokenRehabReferenceRangeRequest(
                request(
                    "https://emotionannotation.siat.ac.cn:8443/lansys/local-media/ai/" +
                        "reference_video_by_vowel/current_reference/a/reference.mp4",
                ),
            ),
        )
        assertFalse(
            isBrokenRehabReferenceRangeRequest(affected.newBuilder().removeHeader("Range").build()),
        )
    }

    @Test
    fun stripsRangeBeforeNetworkForAffectedRequest() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("complete response"))
            val client =
                OkHttpClient
                    .Builder()
                    .addNetworkInterceptor(RehabReferenceRangeInterceptor { true })
                    .build()

            client.newCall(request(server.url("reference.mp4").toString())).execute().use {
                assertEquals("complete response", it.body?.string())
            }

            assertNull(server.takeRequest().getHeader("Range"))
        }
    }

    @Test
    fun preservesRangeWhenRequestIsOutsideCompatibilityScope() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(206).setBody("partial"))
            val client =
                OkHttpClient
                    .Builder()
                    .addNetworkInterceptor(RehabReferenceRangeInterceptor { false })
                    .build()

            client.newCall(request(server.url("other.mp4").toString())).execute().close()

            assertEquals("bytes=1000-2023", server.takeRequest().getHeader("Range"))
        }
    }

    private fun request(url: String): Request =
        Request
            .Builder()
            .url(url)
            .header("Range", "bytes=1000-2023")
            .build()
}
