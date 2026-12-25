package com.yuanyin.children.evaluation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluationArtworkTest {
    @Test
    fun resolvesDistinctVisualsForSpeechEvaluationItemsAndResult() {
        val items =
            listOf(
                "声强评估",
                "持续音长评估",
                "音高控制评估",
                "嗓音质量评估",
                "发音清晰度评估",
                "流利度评估",
                "评估结果",
            )
        val visuals = items.map { resolveEvaluationVisual(it, "发音能力单项评估") }
        assertEquals(items.size, visuals.map { it.badgeTag }.toSet().size)
        assertTrue(visuals.all { it.subtitle.isNotBlank() })
    }
}
