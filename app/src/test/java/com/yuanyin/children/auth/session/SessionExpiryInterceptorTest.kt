package com.yuanyin.children.auth.session

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SessionExpiryInterceptorTest {
    private lateinit var server: MockWebServer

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
    fun clearsSessionOnUnauthorizedAndForbiddenResponses() {
        listOf(401, 403).forEach { statusCode ->
            val storage = RecordingExpiryStorage(PersistedSession("1001", "session-value"))
            val manager = SessionManager(server.url("/lansys/").toString(), storage)
            val client =
                OkHttpClient
                    .Builder()
                    .cookieJar(manager)
                    .addInterceptor(SessionExpiryInterceptor(manager))
                    .build()
            server.enqueue(MockResponse().setResponseCode(statusCode))

            client.newCall(Request.Builder().url(server.url("/lansys/user/1001")).build()).execute().use {
                assertEquals(statusCode, it.code)
            }

            assertNull(manager.authenticatedUserId.value)
            assertNull(storage.session)
        }
    }
}

private class RecordingExpiryStorage(
    var session: PersistedSession?,
) : SessionStorage {
    override fun read(): PersistedSession? = session

    override fun write(session: PersistedSession) {
        this.session = session
    }

    override fun clear() {
        session = null
    }
}
