package com.yuanyin.children.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

fun interface WifiConnectionChecker {
    fun isWifiConnected(): Boolean
}

class AndroidWifiConnectionChecker(
    context: Context,
) : WifiConnectionChecker {
    private val connectivityManager = requireNotNull(context.getSystemService<ConnectivityManager>())

    override fun isWifiConnected(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        return connectivityManager.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ==
            true
    }
}

class WifiOnlyInterceptor(
    private val isWifiOnlyEnabled: () -> Boolean,
    private val connectionChecker: WifiConnectionChecker,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (isWifiOnlyEnabled() && !connectionChecker.isWifiConnected()) {
            throw IOException("Wi-Fi-only policy blocked the request")
        }
        return chain.proceed(chain.request())
    }
}
