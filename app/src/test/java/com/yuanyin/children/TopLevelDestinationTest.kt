package com.yuanyin.children

import com.yuanyin.children.ui.TopLevelDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class TopLevelDestinationTest {
    @Test
    fun bottomBarKeepsFourDestinationsInOrderWhileRehabilitationIsHidden() {
        assertEquals(
            listOf("训练", "课程", "资讯", "我的"),
            TopLevelDestination.visible.map { it.label },
        )
    }
}
