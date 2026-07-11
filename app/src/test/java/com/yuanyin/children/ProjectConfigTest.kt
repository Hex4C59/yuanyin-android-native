package com.yuanyin.children

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectConfigTest {
    @Test
    fun packageNameRemainsCompatibleWithTheLegacyApp() {
        assertEquals("com.yuanyin.children", MainActivity::class.java.packageName)
    }
}
