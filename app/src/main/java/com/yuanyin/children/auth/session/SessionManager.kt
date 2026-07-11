package com.yuanyin.children.auth.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

class SessionManager(
    baseUrl: String,
    private val storage: SessionStorage,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : CookieJar {
    private val lock = Any()
    private val backendUrl = baseUrl.toHttpUrl()
    private val cookiePath = backendUrl.encodedPath.trimEnd('/')
    private var sessionId: String? = null
    private val mutableAuthenticatedUserId = MutableStateFlow<String?>(null)

    val authenticatedUserId: StateFlow<String?> = mutableAuthenticatedUserId.asStateFlow()

    init {
        val persisted = storage.read()
        if (persisted != null && persisted.userId.isNotBlank() && persisted.sessionId.isNotBlank()) {
            sessionId = persisted.sessionId
            mutableAuthenticatedUserId.value = persisted.userId
        } else if (persisted != null) {
            storage.clear()
        }
    }

    fun hasCompleteSession(): Boolean =
        synchronized(lock) {
            sessionId != null && mutableAuthenticatedUserId.value != null
        }

    fun beginSignIn() {
        clear()
    }

    fun markAuthenticated(userId: String): Boolean =
        synchronized(lock) {
            val currentSessionId = sessionId
            if (userId.isBlank() || currentSessionId.isNullOrBlank()) {
                clearLocked()
                false
            } else {
                val persisted = PersistedSession(userId = userId, sessionId = currentSessionId)
                storage.write(persisted)
                mutableAuthenticatedUserId.value = userId
                true
            }
        }

    fun clear() {
        synchronized(lock) {
            clearLocked()
        }
    }

    override fun saveFromResponse(
        url: HttpUrl,
        cookies: List<Cookie>,
    ) {
        if (!isBackendRequest(url)) return
        val sessionCookie =
            cookies.lastOrNull {
                it.name == SESSION_COOKIE_NAME && it.matches(url)
            } ?: return

        synchronized(lock) {
            if (sessionCookie.value.isBlank() || sessionCookie.expiresAt <= nowMillis()) {
                clearLocked()
                return
            }
            sessionId = sessionCookie.value
            mutableAuthenticatedUserId.value?.let { userId ->
                storage.write(PersistedSession(userId = userId, sessionId = sessionCookie.value))
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        synchronized(lock) {
            val currentSessionId = sessionId
            if (!isBackendRequest(url) || currentSessionId.isNullOrBlank()) {
                emptyList()
            } else {
                listOf(
                    Cookie
                        .Builder()
                        .name(SESSION_COOKIE_NAME)
                        .value(currentSessionId)
                        .hostOnlyDomain(backendUrl.host)
                        .path(cookiePath)
                        .httpOnly()
                        .build(),
                )
            }
        }

    private fun isBackendRequest(url: HttpUrl): Boolean =
        url.scheme == backendUrl.scheme &&
            url.host == backendUrl.host &&
            url.port == backendUrl.port &&
            (url.encodedPath == cookiePath || url.encodedPath.startsWith("$cookiePath/"))

    private fun clearLocked() {
        sessionId = null
        mutableAuthenticatedUserId.value = null
        storage.clear()
    }

    private companion object {
        const val SESSION_COOKIE_NAME = "JSESSIONID"
    }
}
