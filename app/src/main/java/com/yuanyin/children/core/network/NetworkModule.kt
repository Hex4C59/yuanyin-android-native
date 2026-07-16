package com.yuanyin.children.core.network

import com.yuanyin.children.auth.data.AuthApi
import com.yuanyin.children.auth.session.InMemorySessionStorage
import com.yuanyin.children.auth.session.SessionExpiryInterceptor
import com.yuanyin.children.auth.session.SessionManager
import com.yuanyin.children.course.data.CourseApi
import com.yuanyin.children.evaluation.data.EvaluationApi
import com.yuanyin.children.history.data.HistoryApi
import com.yuanyin.children.news.data.NewsApi
import com.yuanyin.children.profile.data.ProfileApi
import com.yuanyin.children.rehab.data.RehabApi
import com.yuanyin.children.training.data.TrainingApi
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class NetworkModule(
    baseUrl: String,
    logSink: NetworkLogSink = NoOpNetworkLogSink,
    val sessionManager: SessionManager = SessionManager(baseUrl, InMemorySessionStorage()),
    networkPolicyInterceptor: Interceptor? = null,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = false
        }

    val okHttpClient: OkHttpClient =
        OkHttpClient
            .Builder()
            .apply { networkPolicyInterceptor?.let(::addInterceptor) }
            .cookieJar(sessionManager)
            .addInterceptor(SessionExpiryInterceptor(sessionManager))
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

    val backendHealthApi: BackendHealthApi = retrofit.create(BackendHealthApi::class.java)
    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val courseApi: CourseApi = retrofit.create(CourseApi::class.java)
    val evaluationApi: EvaluationApi = retrofit.create(EvaluationApi::class.java)
    val newsApi: NewsApi = retrofit.create(NewsApi::class.java)
    val profileApi: ProfileApi = retrofit.create(ProfileApi::class.java)
    val historyApi: HistoryApi = retrofit.create(HistoryApi::class.java)
    val trainingApi: TrainingApi = retrofit.create(TrainingApi::class.java)
    val rehabApi: RehabApi = rehabRetrofit.create(RehabApi::class.java)

    private companion object {
        const val REHAB_TIMEOUT_SECONDS = 180L
    }
}
