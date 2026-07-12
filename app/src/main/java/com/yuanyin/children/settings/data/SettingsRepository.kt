package com.yuanyin.children.settings.data

import android.content.Context
import androidx.core.content.edit
import coil3.SingletonImageLoader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

interface SettingsRepository {
    val wifiOnly: StateFlow<Boolean>

    fun isWifiOnlyEnabled(): Boolean

    fun setWifiOnly(enabled: Boolean)

    suspend fun getCacheSizeBytes(): Long

    suspend fun clearCache(): Boolean
}

class DefaultSettingsRepository(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val beforeCacheClear: suspend () -> Boolean = { true },
) : SettingsRepository {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val mutableWifiOnly = MutableStateFlow(preferences.getBoolean(KEY_WIFI_ONLY, false))

    override val wifiOnly: StateFlow<Boolean> = mutableWifiOnly.asStateFlow()

    override fun isWifiOnlyEnabled(): Boolean = preferences.getBoolean(KEY_WIFI_ONLY, false)

    override fun setWifiOnly(enabled: Boolean) {
        preferences.edit(commit = true) { putBoolean(KEY_WIFI_ONLY, enabled) }
        mutableWifiOnly.value = enabled
    }

    override suspend fun getCacheSizeBytes(): Long =
        withContext(dispatcher) {
            appContext.cacheDir.totalSizeBytes()
        }

    override suspend fun clearCache(): Boolean =
        withContext(dispatcher) {
            runCatching {
                val externalCachesCleared = beforeCacheClear()
                SingletonImageLoader.get(appContext).apply {
                    memoryCache?.clear()
                    diskCache?.clear()
                }
                appContext.cacheDir
                    .listFiles()
                    .orEmpty()
                    .forEach(File::deleteRecursively)
                externalCachesCleared && appContext.cacheDir.totalSizeBytes() == 0L
            }.getOrDefault(false)
        }

    private companion object {
        const val PREFERENCES_NAME = "app_settings"
        const val KEY_WIFI_ONLY = "wifi_only"
    }
}

private fun File.totalSizeBytes(): Long =
    walkTopDown()
        .filter(File::isFile)
        .sumOf(File::length)
