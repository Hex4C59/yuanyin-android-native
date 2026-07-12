package com.yuanyin.children.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListDetailTargetTest {
    @Test
    fun leavesNewExpandedPaneUnselected() {
        assertNull(resolveListDetailTarget(listOf(7, 8), selectedId = null, loadedDetailId = null))
    }

    @Test
    fun reloadsSavedSelectionAfterProcessRecreation() {
        assertEquals(8, resolveListDetailTarget(listOf(7, 8), selectedId = 8, loadedDetailId = null))
    }

    @Test
    fun closesSelectionThatNoLongerExists() {
        assertNull(resolveListDetailTarget(listOf(7, 9), selectedId = 8, loadedDetailId = 8))
    }

    @Test
    fun doesNotReloadMatchingDetailOrEmptyList() {
        assertNull(resolveListDetailTarget(listOf(7, 8), selectedId = 8, loadedDetailId = 8))
        assertNull(resolveListDetailTarget(emptyList(), selectedId = null, loadedDetailId = null))
    }

    @Test
    fun preservesSavedSelectionUntilTheListHasLoaded() {
        assertEquals(false, shouldCloseListDetailSelection(false, emptyList(), selectedId = 8))
        assertEquals(false, shouldCloseListDetailSelection(true, listOf(7, 8), selectedId = 8))
        assertEquals(true, shouldCloseListDetailSelection(true, listOf(7, 9), selectedId = 8))
        assertEquals(false, shouldCloseListDetailSelection(true, emptyList(), selectedId = null))
    }
}
