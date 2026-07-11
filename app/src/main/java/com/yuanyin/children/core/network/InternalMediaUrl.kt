package com.yuanyin.children.core.network

import java.net.URI

fun String.approvedInternalMediaUrlOrNull(): String? {
    if (isBlank()) return ""
    val uri = runCatching { URI(this) }.getOrNull() ?: return null
    return takeIf {
        uri.scheme == "http" &&
            uri.host == "10.10.16.135" &&
            uri.userInfo == null
    }
}
