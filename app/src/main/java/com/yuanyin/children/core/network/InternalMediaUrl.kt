package com.yuanyin.children.core.network

import com.yuanyin.children.BuildConfig
import java.net.URI

fun String.approvedInternalMediaUrlOrNull(): String? {
    if (isBlank()) return ""
    if (startsWith(INTERNAL_MEDIA_PATH) && !contains('?') && !contains('#')) {
        return "$approvedServerOrigin$this"
    }
    val uri = runCatching { URI(this) }.getOrNull() ?: return null
    if (uri.userInfo != null || uri.fragment != null || uri.rawPath.isNullOrBlank()) return null
    val isApprovedPublicOrigin =
        uri.scheme == approvedApiUri.scheme &&
            uri.host == approvedApiUri.host &&
            uri.port == approvedApiUri.port
    val isLegacyInternalOrigin =
        uri.scheme == LEGACY_INTERNAL_SCHEME &&
            uri.host == LEGACY_INTERNAL_HOST &&
            uri.port in LEGACY_INTERNAL_PORTS
    if (!isApprovedPublicOrigin && !isLegacyInternalOrigin) return null
    return buildString {
        append(approvedServerOrigin)
        append(uri.rawPath)
        uri.rawQuery?.let {
            append('?')
            append(it)
        }
    }
}

private val approvedApiUri = URI(BuildConfig.API_BASE_URL)
private val approvedServerOrigin =
    buildString {
        append(approvedApiUri.scheme)
        append("://")
        append(approvedApiUri.host)
        if (approvedApiUri.port != -1) {
            append(':')
            append(approvedApiUri.port)
        }
    }

private const val LEGACY_INTERNAL_SCHEME = "http"
private const val LEGACY_INTERNAL_HOST = "10.10.16.135"
private val LEGACY_INTERNAL_PORTS = setOf(-1, 5000)
private const val INTERNAL_MEDIA_PATH = "/lansys/local-media/"
