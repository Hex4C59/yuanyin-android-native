package com.yuanyin.children.auth.session

import kotlinx.serialization.Serializable

@Serializable
data class PersistedSession(
    val userId: String,
    val sessionId: String,
    val userType: String? = null,
)

interface SessionStorage {
    fun read(): PersistedSession?

    fun write(session: PersistedSession)

    fun clear()
}

class InMemorySessionStorage : SessionStorage {
    private var session: PersistedSession? = null

    @Synchronized
    override fun read(): PersistedSession? = session

    @Synchronized
    override fun write(session: PersistedSession) {
        this.session = session
    }

    @Synchronized
    override fun clear() {
        session = null
    }
}
