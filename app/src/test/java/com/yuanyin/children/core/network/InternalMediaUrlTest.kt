package com.yuanyin.children.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InternalMediaUrlTest {
    @Test
    fun acceptsOnlyBlankPlaceholdersOrExactInternalHttpHost() {
        assertEquals("", "".approvedInternalMediaUrlOrNull())
        assertEquals(
            "http://10.10.16.135/images/a.png?size=large",
            "http://10.10.16.135/images/a.png?size=large".approvedInternalMediaUrlOrNull(),
        )
        assertNull("https://10.10.16.135/a.png".approvedInternalMediaUrlOrNull())
        assertNull("http://public.example/a.png".approvedInternalMediaUrlOrNull())
        assertNull("http://user@10.10.16.135/a.png".approvedInternalMediaUrlOrNull())
        assertNull("not-a-url".approvedInternalMediaUrlOrNull())
    }
}
