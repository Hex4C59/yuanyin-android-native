package com.yuanyin.children.auth.session

import okhttp3.Interceptor
import okhttp3.Response

class SessionExpiryInterceptor(
    private val sessionManager: SessionManager,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request()).also { response ->
            if (response.code == 401 || response.code == 403) {
                sessionManager.clear()
            }
        }
}
