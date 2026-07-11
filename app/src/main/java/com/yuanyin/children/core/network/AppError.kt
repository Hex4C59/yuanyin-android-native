package com.yuanyin.children.core.network

sealed interface AppError {
    data object Offline : AppError

    data object Timeout : AppError

    data class Http(
        val statusCode: Int,
    ) : AppError

    data object InvalidResponse : AppError

    data object Unexpected : AppError
}
