package com.yuanyin.children.core.network

import kotlinx.serialization.Serializable
import retrofit2.http.GET

interface BackendHealthApi {
    @GET("actuator/health")
    suspend fun health(): HealthResponse
}

@Serializable
data class HealthResponse(
    val status: String,
)
