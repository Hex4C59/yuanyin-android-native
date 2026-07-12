package com.yuanyin.children.settings.ui

import com.yuanyin.children.settings.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeSettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeSettingsRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun persistsWifiOnlyAndLoadsCacheSize() =
        runTest(dispatcher) {
            repository.cacheSize = 1_024
            val viewModel = SettingsViewModel(repository)

            viewModel.setWifiOnly(true)
            viewModel.loadCacheSize()
            advanceUntilIdle()

            assertEquals(true, viewModel.uiState.value.wifiOnly)
            assertEquals(1_024, viewModel.uiState.value.cacheSizeBytes)
            assertEquals(1, repository.sizeCalls)
        }

    @Test
    fun clearsOnceAndReportsSuccessOrFailure() =
        runTest(dispatcher) {
            repository.cacheSize = 4_096
            val viewModel = SettingsViewModel(repository)

            viewModel.clearCache()
            viewModel.clearCache()
            advanceUntilIdle()
            assertEquals(1, repository.clearCalls)
            assertEquals(0, viewModel.uiState.value.cacheSizeBytes)
            assertEquals(SettingsMessage.CacheCleared, viewModel.uiState.value.message)

            repository.clearResult = false
            repository.cacheSize = 128
            viewModel.clearCache()
            advanceUntilIdle()
            assertEquals(SettingsMessage.CacheClearFailed, viewModel.uiState.value.message)
            assertEquals(128, viewModel.uiState.value.cacheSizeBytes)
        }
}

private class FakeSettingsRepository : SettingsRepository {
    private val mutableWifiOnly = MutableStateFlow(false)
    override val wifiOnly: StateFlow<Boolean> = mutableWifiOnly
    var cacheSize = 0L
    var clearResult = true
    var sizeCalls = 0
    var clearCalls = 0

    override fun isWifiOnlyEnabled(): Boolean = mutableWifiOnly.value

    override fun setWifiOnly(enabled: Boolean) {
        mutableWifiOnly.value = enabled
    }

    override suspend fun getCacheSizeBytes(): Long {
        sizeCalls += 1
        return cacheSize
    }

    override suspend fun clearCache(): Boolean {
        clearCalls += 1
        if (clearResult) cacheSize = 0
        return clearResult
    }
}
