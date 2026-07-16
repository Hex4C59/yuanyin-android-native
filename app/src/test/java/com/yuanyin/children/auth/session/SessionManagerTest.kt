package com.yuanyin.children.auth.session

import com.yuanyin.children.auth.model.UserMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {
    private val baseUrl = "https://emotionannotation.siat.ac.cn/lansys/"

    @Test
    fun persistsOnlyCompleteBackendSessionAndRestoresItAfterRecreation() {
        val storage = RecordingSessionStorage()
        val manager = SessionManager(baseUrl, storage)
        val backendUrl = "https://emotionannotation.siat.ac.cn/lansys/user/passSignIn".toHttpUrl()

        manager.saveFromResponse(backendUrl, listOf(sessionCookie("first-session")))
        assertNull(storage.session)
        assertTrue(manager.markAuthenticated("1001", UserMode.Child))

        val restored = SessionManager(baseUrl, storage)
        val cookies = restored.loadForRequest("https://emotionannotation.siat.ac.cn/lansys/user/1001".toHttpUrl())

        assertEquals(PersistedSession("1001", "first-session", "child"), storage.session)
        assertEquals("1001", restored.authenticatedUserId.value)
        assertEquals(UserMode.Child, restored.authenticatedUserMode.value)
        assertEquals(listOf("first-session"), cookies.map { it.value })
        assertTrue(cookies.single().secure)
    }

    @Test
    fun persistsAVerifiedUserModeWithoutChangingTheAuthenticatedIdentity() {
        val storage = RecordingSessionStorage(PersistedSession("1001", "session-value", "child"))
        val manager = SessionManager(baseUrl, storage)

        assertTrue(manager.updateUserMode(UserMode.Elder))

        assertEquals(PersistedSession("1001", "session-value", "elder"), storage.session)
        assertEquals("1001", manager.authenticatedUserId.value)
        assertEquals(UserMode.Elder, manager.authenticatedUserMode.value)
        assertEquals(UserMode.Elder, SessionManager(baseUrl, storage).authenticatedUserMode.value)
    }

    @Test
    fun keepsThePreviousModeWhenEncryptedSessionPersistenceFails() {
        val storage = RecordingSessionStorage(PersistedSession("1001", "session-value", "child"))
        val manager = SessionManager(baseUrl, storage)
        storage.failWrites = true

        assertFalse(manager.updateUserMode(UserMode.Elder))

        assertEquals(PersistedSession("1001", "session-value", "child"), storage.session)
        assertEquals(UserMode.Child, manager.authenticatedUserMode.value)
    }

    @Test
    fun rejectsCookiesAndRequestsOutsideFrozenBackendScope() {
        val storage = RecordingSessionStorage()
        val manager = SessionManager(baseUrl, storage)

        manager.saveFromResponse(
            "https://example.com/lansys/user/passSignIn".toHttpUrl(),
            listOf(sessionCookie("foreign-session", domain = "example.com")),
        )
        assertFalse(manager.markAuthenticated("1001", UserMode.Child))

        manager.saveFromResponse(
            "https://emotionannotation.siat.ac.cn/lansys/user/passSignIn".toHttpUrl(),
            listOf(sessionCookie("backend-session")),
        )
        assertTrue(manager.markAuthenticated("1001", UserMode.Elder))
        assertTrue(manager.loadForRequest("https://emotionannotation.siat.ac.cn/other".toHttpUrl()).isEmpty())
        assertTrue(manager.loadForRequest("http://emotionannotation.siat.ac.cn/lansys/user/1001".toHttpUrl()).isEmpty())
    }

    @Test
    fun expiredCookieAndExplicitClearRemovePersistedIdentity() {
        val storage = RecordingSessionStorage(PersistedSession("1001", "old-session"))
        val manager = SessionManager(baseUrl, storage, nowMillis = { 1_000L })
        val expired =
            Cookie
                .Builder()
                .name("JSESSIONID")
                .value("expired-session")
                .hostOnlyDomain("emotionannotation.siat.ac.cn")
                .path("/lansys")
                .expiresAt(999L)
                .httpOnly()
                .build()

        manager.saveFromResponse(
            "https://emotionannotation.siat.ac.cn/lansys/user/1001".toHttpUrl(),
            listOf(expired),
        )

        assertNull(manager.authenticatedUserId.value)
        assertNull(storage.session)
        assertTrue(
            manager.loadForRequest("https://emotionannotation.siat.ac.cn/lansys/user/1001".toHttpUrl()).isEmpty(),
        )
    }

    @Test
    fun concurrentReadsAndClearLeaveNoAuthenticatedSession() =
        runBlocking {
            val storage = RecordingSessionStorage(PersistedSession("1001", "session-value"))
            val manager = SessionManager(baseUrl, storage)
            val backendUrl = "https://emotionannotation.siat.ac.cn/lansys/user/1001".toHttpUrl()

            coroutineScope {
                repeat(100) {
                    launch(Dispatchers.Default) { manager.loadForRequest(backendUrl) }
                }
                launch(Dispatchers.Default) { manager.clear() }
            }

            assertNull(manager.authenticatedUserId.value)
            assertNull(storage.session)
            assertTrue(manager.loadForRequest(backendUrl).isEmpty())
        }

    private fun sessionCookie(
        value: String,
        domain: String = "emotionannotation.siat.ac.cn",
    ): Cookie =
        Cookie
            .Builder()
            .name("JSESSIONID")
            .value(value)
            .hostOnlyDomain(domain)
            .path("/lansys")
            .httpOnly()
            .build()
}

private class RecordingSessionStorage(
    initial: PersistedSession? = null,
) : SessionStorage {
    @Volatile
    var session: PersistedSession? = initial
    var failWrites: Boolean = false

    override fun read(): PersistedSession? = session

    override fun write(session: PersistedSession) {
        if (failWrites) error("encrypted session write failed")
        this.session = session
    }

    override fun clear() {
        session = null
    }
}
