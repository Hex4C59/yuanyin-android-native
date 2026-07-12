package com.yuanyin.children.settings.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryInstrumentedTest {
    @Test
    fun cacheClearRunsExternalCleanerBeforeDeletingCacheDirectory() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            var cleanerCalled = false
            val repository =
                DefaultSettingsRepository(
                    context = context,
                    beforeCacheClear = {
                        cleanerCalled = true
                        true
                    },
                )
            File(context.cacheDir, "external-cache-test.bin").writeBytes(byteArrayOf(1))

            assertTrue(repository.clearCache())
            assertTrue(cleanerCalled)
        }

    @Test
    fun persistsWifiPreferenceAndClearsRealCacheDirectory() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            context
                .getSharedPreferences("app_settings", 0)
                .edit()
                .clear()
                .commit()
            val repository = DefaultSettingsRepository(context)

            assertFalse(repository.isWifiOnlyEnabled())
            repository.setWifiOnly(true)
            assertTrue(DefaultSettingsRepository(context).isWifiOnlyEnabled())

            val sample = File(context.cacheDir, "settings-test-cache.bin")
            sample.writeBytes(ByteArray(2_048) { 1 })
            assertTrue(repository.getCacheSizeBytes() >= 2_048)
            assertTrue(repository.clearCache())
            assertFalse(sample.exists())

            repository.setWifiOnly(false)
        }
}
