package com.yuanyin.children.auth.session

import com.yuanyin.children.auth.model.UserMode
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
    private val mutableAuthenticatedUserMode = MutableStateFlow<UserMode?>(null)

    val authenticatedUserId: StateFlow<String?> = mutableAuthenticatedUserId.asStateFlow()
    val authenticatedUserMode: StateFlow<UserMode?> = mutableAuthenticatedUserMode.asStateFlow()

    init {
        val persisted = storage.read()
        if (persisted != null && persisted.userId.isNotBlank() && persisted.sessionId.isNotBlank()) {
            sessionId = persisted.sessionId
            mutableAuthenticatedUserId.value = persisted.userId
            mutableAuthenticatedUserMode.value = UserMode.fromApiValue(persisted.userType)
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

    fun markAuthenticated(
        userId: String,
        userMode: UserMode,
    ): Boolean =
        synchronized(lock) {
            val currentSessionId = sessionId
            if (userId.isBlank() || currentSessionId.isNullOrBlank()) {
                clearLocked()
                false
            } else {
                val persisted =
                    PersistedSession(
                        userId = userId,
                        sessionId = currentSessionId,
                        userType = userMode.apiValue,
                    )
                storage.write(persisted)
                mutableAuthenticatedUserId.value = userId
                mutableAuthenticatedUserMode.value = userMode
                true
            }
        }

    fun updateUserMode(userMode: UserMode): Boolean =
        synchronized(lock) {
            val currentSessionId = sessionId
            val currentUserId = mutableAuthenticatedUserId.value
            if (currentSessionId.isNullOrBlank() || currentUserId.isNullOrBlank()) {
                false
            } else {
                val persisted =
                    PersistedSession(
                        userId = currentUserId,
                        sessionId = currentSessionId,
                        userType = userMode.apiValue,
                    )
                runCatching { storage.write(persisted) }
                    .onSuccess { mutableAuthenticatedUserMode.value = userMode }
                    .isSuccess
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
                storage.write(
                    PersistedSession(
                        userId = userId,
                        sessionId = sessionCookie.value,
                        userType = mutableAuthenticatedUserMode.value?.apiValue,
                    ),
                )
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
                        .secure()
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
        mutableAuthenticatedUserMode.value = null
        storage.clear()
    }

    private companion object {
        const val SESSION_COOKIE_NAME = "JSESSIONID"
    }
}
