package com.yuanyin.children.auth.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UserModeTest {
    @Test
    fun mapsOnlyTheTwoCurrentWidgetBackendValues() {
        assertEquals(UserMode.Child, UserMode.fromApiValue("child"))
        assertEquals(UserMode.Elder, UserMode.fromApiValue("elder"))
        assertNull(UserMode.fromApiValue("adult"))
        assertNull(UserMode.fromApiValue("old"))
        assertNull(UserMode.fromApiValue(null))
    }
}
