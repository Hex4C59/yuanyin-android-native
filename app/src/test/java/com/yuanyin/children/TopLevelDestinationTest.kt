package com.yuanyin.children

import com.yuanyin.children.ui.TopLevelDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class TopLevelDestinationTest {
    @Test
    fun shellContainsTheFiveLegacyTopLevelDestinationsInOrder() {
        assertEquals(
            listOf("训练", "康复", "课程", "资讯", "我的"),
            TopLevelDestination.entries.map { it.label },
        )
    }
}
