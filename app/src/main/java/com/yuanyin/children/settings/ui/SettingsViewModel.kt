package com.yuanyin.children.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.settings.data.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val wifiOnly: Boolean = false,
    val cacheSizeBytes: Long = 0,
    val isLoadingCache: Boolean = false,
    val isClearingCache: Boolean = false,
    val message: SettingsMessage? = null,
)

enum class SettingsMessage {
    CacheCleared,
    CacheClearFailed,
}

class SettingsViewModel(
    private val repository: SettingsRepository,
) : SessionScopedViewModel() {
    private val mutableUiState = MutableStateFlow(SettingsUiState(wifiOnly = repository.isWifiOnlyEnabled()))
    private var cacheJob: Job? = null
    val uiState: StateFlow<SettingsUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.wifiOnly.collect { enabled ->
                mutableUiState.update { it.copy(wifiOnly = enabled) }
            }
        }
    }

    fun setWifiOnly(enabled: Boolean) {
        repository.setWifiOnly(enabled)
    }

    fun loadCacheSize() {
        if (cacheJob?.isActive == true) return
        cacheJob =
            viewModelScope.launch {
                mutableUiState.update { it.copy(isLoadingCache = true, message = null) }
                val size = repository.getCacheSizeBytes()
                mutableUiState.update { it.copy(cacheSizeBytes = size, isLoadingCache = false) }
            }
    }

    fun clearCache() {
        if (mutableUiState.value.isClearingCache) return
        cacheJob?.cancel()
        cacheJob =
            viewModelScope.launch {
                mutableUiState.update { it.copy(isClearingCache = true, message = null) }
                val cleared = repository.clearCache()
                val remaining = repository.getCacheSizeBytes()
                mutableUiState.update {
                    it.copy(
                        cacheSizeBytes = remaining,
                        isLoadingCache = false,
                        isClearingCache = false,
                        message = if (cleared) SettingsMessage.CacheCleared else SettingsMessage.CacheClearFailed,
                    )
                }
            }
    }

    fun consumeMessage() {
        mutableUiState.update { it.copy(message = null) }
    }

    companion object {
        fun factory(repository: SettingsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
            }
    }
}
