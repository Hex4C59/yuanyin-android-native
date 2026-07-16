package com.yuanyin.children.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InternalMediaUrlTest {
    @Test
    fun normalizesApprovedMediaToThePublicHttpsOrigin() {
        assertEquals("", "".approvedInternalMediaUrlOrNull())
        assertEquals(
            "https://emotionannotation.siat.ac.cn/lansys/local-media/avatar/a.jpg",
            "/lansys/local-media/avatar/a.jpg".approvedInternalMediaUrlOrNull(),
        )
        assertEquals(
            "https://emotionannotation.siat.ac.cn/images/a.png?size=large",
            "http://10.10.16.135/images/a.png?size=large".approvedInternalMediaUrlOrNull(),
        )
        assertEquals(
            "https://emotionannotation.siat.ac.cn/lansys/local-media/a.png?size=large",
            "https://emotionannotation.siat.ac.cn/lansys/local-media/a.png?size=large"
                .approvedInternalMediaUrlOrNull(),
        )
        assertNull("http://emotionannotation.siat.ac.cn/lansys/local-media/a.png".approvedInternalMediaUrlOrNull())
        assertNull("https://emotionannotation.siat.ac.cn:444/lansys/local-media/a.png".approvedInternalMediaUrlOrNull())
        assertNull("https://10.10.16.135/a.png".approvedInternalMediaUrlOrNull())
        assertNull("http://public.example/a.png".approvedInternalMediaUrlOrNull())
        assertNull("http://user@10.10.16.135/a.png".approvedInternalMediaUrlOrNull())
        assertNull("https://user@emotionannotation.siat.ac.cn/a.png".approvedInternalMediaUrlOrNull())
        assertNull("not-a-url".approvedInternalMediaUrlOrNull())
        assertNull("/lansys/local-media/avatar/a.jpg?unsafe".approvedInternalMediaUrlOrNull())
    }
}
