package com.yuanyin.children.rehab.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RehabVowelTest {
    @Test
    fun `keeps the frozen six vowel order and reference paths`() {
        assertEquals(listOf("a", "o", "e", "i", "u", "v"), RehabVowel.entries.map { it.code })
        assertEquals(
            "https://emotionannotation.siat.ac.cn/lansys/local-media/ai/reference_video_by_vowel/" +
                "current_reference/a/speaker00012_M_s1_stn00004_profile_trajectory_with_audio.mp4",
            RehabVowel.A.referenceVideoUrl,
        )
    }
}
