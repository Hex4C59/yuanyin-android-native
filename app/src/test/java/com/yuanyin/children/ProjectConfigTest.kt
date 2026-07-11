package com.yuanyin.children

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectConfigTest {
    @Test
    fun packageNameRemainsCompatibleWithTheLegacyApp() {
        assertEquals("com.yuanyin.children", MainActivity::class.java.packageName)
    }

    @Test
    fun variantUsesAnApprovedApplicationId() {
        assertTrue(
            BuildConfig.APPLICATION_ID in
                setOf(
                    "com.yuanyin.children",
                    "com.yuanyin.children.debug",
                    "com.yuanyin.children.test",
                ),
        )
    }

    @Test
    fun apiBaseUrlIsRestrictedToTheApprovedIntranetService() {
        assertEquals("http://10.10.16.135:5000/lansys/", BuildConfig.API_BASE_URL)
    }
}
