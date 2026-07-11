package com.yuanyin.children.auth.session

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystoreSessionStorageTest {
    @Test
    fun encryptsSessionAtRestAndRestoresItAcrossStorageInstances() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = AndroidKeystoreSessionStorage(context)
        val expected =
            PersistedSession(
                userId = "keystore-user",
                sessionId = "keystore-session",
                userType = "child",
            )

        storage.clear()
        try {
            storage.write(expected)

            val rawValues =
                context
                    .getSharedPreferences("secure_session_v1", 0)
                    .all.values
                    .joinToString()
            assertFalse(rawValues.contains(expected.userId))
            assertFalse(rawValues.contains(expected.sessionId))
            assertEquals(expected, AndroidKeystoreSessionStorage(context).read())
        } finally {
            storage.clear()
        }

        assertNull(storage.read())
    }
}
