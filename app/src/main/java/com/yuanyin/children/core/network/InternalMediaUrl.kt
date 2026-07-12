package com.yuanyin.children.core.network

import java.net.URI

fun String.approvedInternalMediaUrlOrNull(): String? {
    if (isBlank()) return ""
    if (startsWith(INTERNAL_MEDIA_PATH) && !contains('?') && !contains('#')) {
        return "$INTERNAL_ORIGIN$this"
    }
    val uri = runCatching { URI(this) }.getOrNull() ?: return null
    return takeIf {
        uri.scheme == "http" &&
            uri.host == "10.10.16.135" &&
            uri.userInfo == null
    }
}

private const val INTERNAL_ORIGIN = "http://10.10.16.135:5000"
private const val INTERNAL_MEDIA_PATH = "/lansys/local-media/"
