package com.yuanyin.children.core.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class SafeNetworkLoggingInterceptor(
    private val sink: NetworkLogSink,
    private val nanoTime: () -> Long = System::nanoTime,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val startedAt = nanoTime()

        return try {
            chain.proceed(request).also { response ->
                sink.log(
                    "${request.method} -> ${response.code} (${elapsedMilliseconds(startedAt)}ms)",
                )
            }
        } catch (error: IOException) {
            sink.log(
                "${request.method} -> network_error (${elapsedMilliseconds(startedAt)}ms)",
            )
            throw error
        }
    }

    private fun elapsedMilliseconds(startedAt: Long): Long =
        (nanoTime() - startedAt).coerceAtLeast(0L) / NANOS_PER_MILLISECOND

    private companion object {
        const val NANOS_PER_MILLISECOND = 1_000_000L
    }
}
