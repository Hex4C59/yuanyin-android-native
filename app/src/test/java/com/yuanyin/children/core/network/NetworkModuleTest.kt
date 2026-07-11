package com.yuanyin.children.core.network

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NetworkModuleTest {
    private lateinit var server: MockWebServer
    private val logs = mutableListOf<String>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun parsesHealthAndReturnsSessionCookieWithoutLoggingIt() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Set-Cookie", "JSESSIONID=session-value; Path=/")
                    .setBody("""{"status":"UP","unknown":"ignored"}"""),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"status":"UP"}"""),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).backendHealthApi

            assertEquals("UP", api.health().status)
            assertEquals("UP", api.health().status)

            val firstRequest = server.takeRequest()
            val secondRequest = server.takeRequest()
            assertEquals("/lansys/actuator/health", firstRequest.path)
            assertTrue(secondRequest.getHeader("Cookie").orEmpty().contains("JSESSIONID=session-value"))
            assertFalse(logs.joinToString().contains("session-value"))
        }

    @Test
    fun logsNeverContainUrlHeadersOrBody() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"status":"UP"}"""),
            )
            val client =
                okhttp3.OkHttpClient
                    .Builder()
                    .addInterceptor(SafeNetworkLoggingInterceptor(logs::add) { 1_000_000L })
                    .build()
            val request =
                okhttp3.Request
                    .Builder()
                    .url(server.url("/health?phone=private-value&token=query-secret"))
                    .header("Authorization", "Bearer secret-token")
                    .header("Cookie", "JSESSIONID=session-value")
                    .post("body-secret".toRequestBody("text/plain".toMediaType()))
                    .build()

            client.newCall(request).execute().use { response ->
                assertEquals(200, response.code)
            }

            val combinedLogs = logs.joinToString()
            assertFalse(combinedLogs.contains("private-value"))
            assertFalse(combinedLogs.contains("query-secret"))
            assertFalse(combinedLogs.contains("secret-token"))
            assertFalse(combinedLogs.contains("session-value"))
            assertFalse(combinedLogs.contains("body-secret"))
            assertFalse(combinedLogs.contains("health"))
            assertTrue(combinedLogs.contains("POST -> 200"))
        }

    @Test
    fun passwordSignInUsesTheFrozenWidgetFormContract() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Set-Cookie", "JSESSIONID=auth-session; Path=/")
                    .setBody("""{"msg":"ok","userID":1001,"nickname":"ignored"}"""),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).authApi

            val response = api.signIn("13800138000", "abc123")
            val request = server.takeRequest()

            assertEquals("ok", response.msg)
            assertEquals("1001", response.userId?.toString())
            assertEquals("/lansys/user/passSignIn", request.path)
            assertEquals("uid=13800138000&password=abc123", request.body.readUtf8())
            assertFalse(logs.joinToString().contains("abc123"))
            assertFalse(logs.joinToString().contains("13800138000"))
        }
}
