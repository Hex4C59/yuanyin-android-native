package com.yuanyin.children

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class YuanyinAppTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun switchesAcrossAllFiveTopLevelDestinations() {
        listOf("训练", "康复", "课程", "资讯", "我的").forEach { label ->
            composeRule.onAllNodes(hasText(label) and hasClickAction())[0].performClick()
            composeRule.onAllNodesWithText(label).assertCountEquals(2)
        }
    }
}
