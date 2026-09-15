package com.yuanyin.children.core.media

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

internal class RehabReferenceRangeInterceptor(
    private val requiresCompatibility: (Request) -> Boolean = ::isBrokenRehabReferenceRangeRequest,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        return chain.proceed(
            if (requiresCompatibility(request)) {
                request.newBuilder().removeHeader("Range").build()
            } else {
                request
            },
        )
    }
}

internal fun isBrokenRehabReferenceRangeRequest(request: Request): Boolean =
    request.header("Range") != null &&
        request.url.isHttps &&
        request.url.host == PUBLIC_MEDIA_HOST &&
        request.url.port == HTTPS_DEFAULT_PORT &&
        request.url.encodedPath.startsWith(REHAB_REFERENCE_PATH_PREFIX)

private const val PUBLIC_MEDIA_HOST = "emotionannotation.siat.ac.cn"
private const val HTTPS_DEFAULT_PORT = 443
private const val REHAB_REFERENCE_PATH_PREFIX =
    "/lansys/local-media/ai/reference_video_by_vowel/current_reference/"
