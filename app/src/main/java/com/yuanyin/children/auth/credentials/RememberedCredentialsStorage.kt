package com.yuanyin.children.auth.credentials

import kotlinx.serialization.Serializable

@Serializable
data class RememberedCredentials(
    val phoneNumber: String,
    val password: String,
)

interface RememberedCredentialsStorage {
    fun read(): RememberedCredentials?

    fun write(credentials: RememberedCredentials): Boolean

    fun clear()
}

class InMemoryRememberedCredentialsStorage : RememberedCredentialsStorage {
    private var credentials: RememberedCredentials? = null

    @Synchronized
    override fun read(): RememberedCredentials? = credentials

    @Synchronized
    override fun write(credentials: RememberedCredentials): Boolean {
        this.credentials = credentials
        return true
    }

    @Synchronized
    override fun clear() {
        credentials = null
    }
}
