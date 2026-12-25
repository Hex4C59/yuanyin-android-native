package com.yuanyin.children.core.network

import kotlinx.serialization.json.Json
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class NetworkModule(
    baseUrl: String,
    logSink: NetworkLogSink = NoOpNetworkLogSink,
    cookieJar: CookieJar = CookieJar.NO_COOKIES,
    interceptors: List<Interceptor> = emptyList(),
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = false
        }

    val okHttpClient: OkHttpClient =
        OkHttpClient
            .Builder()
            .apply { interceptors.forEach(::addInterceptor) }
            .cookieJar(cookieJar)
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

    val rehabOkHttpClient: OkHttpClient =
        okHttpClient
            .newBuilder()
            .readTimeout(REHAB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(REHAB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(REHAB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()

    private val rehabRetrofit =
        retrofit
            .newBuilder()
            .client(rehabOkHttpClient)
            .build()

    val backendHealthApi: BackendHealthApi = createApi(BackendHealthApi::class.java)

    fun <T> createApi(service: Class<T>): T = retrofit.create(service)

    fun <T> createRehabApi(service: Class<T>): T = rehabRetrofit.create(service)

    private companion object {
        const val REHAB_TIMEOUT_SECONDS = 180L
    }
}
