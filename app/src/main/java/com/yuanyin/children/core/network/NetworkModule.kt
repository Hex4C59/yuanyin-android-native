package com.yuanyin.children.core.network

import com.yuanyin.children.auth.data.AuthApi
import kotlinx.serialization.json.Json
import okhttp3.JavaNetCookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.net.CookieManager
import java.net.CookiePolicy
import java.util.concurrent.TimeUnit

class NetworkModule(
    baseUrl: String,
    logSink: NetworkLogSink = NoOpNetworkLogSink,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = false
        }

    private val cookieManager =
        CookieManager().apply {
            setCookiePolicy(CookiePolicy.ACCEPT_ALL)
        }

    private val okHttpClient =
        OkHttpClient
            .Builder()
            .cookieJar(JavaNetCookieJar(cookieManager))
            .addInterceptor(SafeNetworkLoggingInterceptor(logSink))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()

    private val retrofit =
        Retrofit
            .Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    val backendHealthApi: BackendHealthApi = retrofit.create(BackendHealthApi::class.java)
    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
}
