package com.yuanyin.children.core

import com.yuanyin.children.BuildConfig
import com.yuanyin.children.auth.data.AuthRepository
import com.yuanyin.children.auth.data.DefaultAuthRepository
import com.yuanyin.children.core.network.AndroidNetworkLogSink
import com.yuanyin.children.core.network.BackendHealthApi
import com.yuanyin.children.core.network.NetworkLogSink
import com.yuanyin.children.core.network.NetworkModule
import com.yuanyin.children.core.network.NoOpNetworkLogSink

class AppContainer {
    private val logSink: NetworkLogSink =
        if (BuildConfig.DEBUG) {
            AndroidNetworkLogSink
        } else {
            NoOpNetworkLogSink
        }

    private val networkModule =
        NetworkModule(
            baseUrl = BuildConfig.API_BASE_URL,
            logSink = logSink,
        )

    val backendHealthApi: BackendHealthApi = networkModule.backendHealthApi
    val authRepository: AuthRepository = DefaultAuthRepository(networkModule.authApi)
}
