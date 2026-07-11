package com.yuanyin.children.core.network

import android.util.Log

fun interface NetworkLogSink {
    fun log(message: String)
}

data object AndroidNetworkLogSink : NetworkLogSink {
    override fun log(message: String) {
        Log.d("YuanyinNetwork", message)
    }
}

data object NoOpNetworkLogSink : NetworkLogSink {
    override fun log(message: String) = Unit
}
