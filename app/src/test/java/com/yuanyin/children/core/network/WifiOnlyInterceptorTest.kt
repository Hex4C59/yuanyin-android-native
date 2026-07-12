package com.yuanyin.children.core.network

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class WifiOnlyInterceptorTest {
    @Test
    fun blocksBeforeNetworkWhenWifiOnlyIsEnabledWithoutWifi() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("ok"))
            val client =
                OkHttpClient
                    .Builder()
                    .addInterceptor(WifiOnlyInterceptor({ true }, WifiConnectionChecker { false }))
                    .build()

            assertThrows(IOException::class.java) {
                client.newCall(Request.Builder().url(server.url("test")).build()).execute()
            }
            assertEquals(0, server.requestCount)
        }
    }

    @Test
    fun allowsRequestsWhenPolicyIsOffOrWifiIsConnected() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("off"))
            server.enqueue(MockResponse().setBody("wifi"))
            val request = Request.Builder().url(server.url("test")).build()

            val policyOff =
                OkHttpClient
                    .Builder()
                    .addInterceptor(WifiOnlyInterceptor({ false }, WifiConnectionChecker { false }))
                    .build()
            policyOff.newCall(request).execute().use { assertEquals("off", it.body?.string()) }

            val onWifi =
                OkHttpClient
                    .Builder()
                    .addInterceptor(WifiOnlyInterceptor({ true }, WifiConnectionChecker { true }))
                    .build()
            onWifi.newCall(request).execute().use { assertEquals("wifi", it.body?.string()) }
            assertEquals(2, server.requestCount)
        }
    }
}
