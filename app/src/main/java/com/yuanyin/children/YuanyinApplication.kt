package com.yuanyin.children

import android.app.Application
import com.yuanyin.children.core.AppContainer

class YuanyinApplication : Application() {
    val appContainer: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(this)
    }
}
