package com.yuanyin.children.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListDetailTargetTest {
    @Test
    fun selectsFirstItemForNewExpandedPane() {
        assertEquals(7, resolveListDetailTarget(listOf(7, 8), selectedId = null, loadedDetailId = null))
    }

    @Test
    fun reloadsSavedSelectionAfterProcessRecreation() {
        assertEquals(8, resolveListDetailTarget(listOf(7, 8), selectedId = 8, loadedDetailId = null))
    }

    @Test
    fun replacesSelectionThatNoLongerExists() {
        assertEquals(7, resolveListDetailTarget(listOf(7, 9), selectedId = 8, loadedDetailId = 8))
    }

    @Test
    fun doesNotReloadMatchingDetailOrEmptyList() {
        assertNull(resolveListDetailTarget(listOf(7, 8), selectedId = 8, loadedDetailId = 8))
        assertNull(resolveListDetailTarget(emptyList(), selectedId = null, loadedDetailId = null))
    }
}
