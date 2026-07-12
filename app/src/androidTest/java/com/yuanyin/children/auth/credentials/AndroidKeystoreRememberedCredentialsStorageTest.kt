package com.yuanyin.children.auth.credentials

import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystoreRememberedCredentialsStorageTest {
    @Test
    fun encryptsCredentialsAndClearsCorruptedPayload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = AndroidKeystoreRememberedCredentialsStorage(context)
        val expected = RememberedCredentials("13800138000", "abc123")
        val preferences =
            context.getSharedPreferences(
                AndroidKeystoreRememberedCredentialsStorage.PREFERENCES_NAME,
                0,
            )

        storage.clear()
        try {
            assertTrue(storage.write(expected))
            val rawValues = preferences.all.values.joinToString()
            assertFalse(rawValues.contains(expected.phoneNumber))
            assertFalse(rawValues.contains(expected.password))
            assertEquals(expected, AndroidKeystoreRememberedCredentialsStorage(context).read())

            preferences.edit(commit = true) {
                putString(AndroidKeystoreRememberedCredentialsStorage.CREDENTIALS_KEY, "not-ciphertext")
            }
            assertNull(storage.read())
            assertFalse(
                preferences.contains(AndroidKeystoreRememberedCredentialsStorage.CREDENTIALS_KEY),
            )
        } finally {
            storage.clear()
        }
    }
}
