package com.yuanyin.children.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import kotlin.math.roundToInt

/**
 * 缘音统一克制过场动效体系：
 * - 顶层 Tab 与分段切换：轻柔淡入淡出，无横向晃动。
 * - 页面层级前进/返回：轻微共享轴水平位移（±6%）配合淡入淡出，无夸张弹跳。
 * - 题目翻页与状态切换：平滑方向过渡，减轻生硬硬切感。
 */
object YuanyinMotion {
    private const val TAB_ENTER_MS = 200
    private const val TAB_EXIT_MS = 160
    private const val PAGE_ENTER_MS = 240
    private const val PAGE_EXIT_MS = 180
    private const val PAGING_ENTER_MS = 220
    private const val PAGING_EXIT_MS = 160
    private const val STATUS_ENTER_MS = 180
    private const val STATUS_EXIT_MS = 140
    private const val PAGE_SLIDE_FRACTION = 0.06f
    private const val QUESTION_SLIDE_FRACTION = 0.08f

    fun tabTransition(): ContentTransform =
        fadeIn(animationSpec = tween(TAB_ENTER_MS, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(animationSpec = tween(TAB_EXIT_MS, easing = FastOutSlowInEasing))

    fun hierarchyTransition(forward: Boolean): ContentTransform {
        val enterOffset: (Int) -> Int = { width ->
            val delta = (width * PAGE_SLIDE_FRACTION).roundToInt()
            if (forward) delta else -delta
        }
        val exitOffset: (Int) -> Int = { width ->
            val delta = (width * PAGE_SLIDE_FRACTION).roundToInt()
            if (forward) -delta else delta
        }
        return (
            slideInHorizontally(
                animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing),
                initialOffsetX = enterOffset,
            ) + fadeIn(animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing))
        ) togetherWith (
            slideOutHorizontally(
                animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing),
                targetOffsetX = exitOffset,
            ) + fadeOut(animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing))
        )
    }

    fun questionPageTransition(forward: Boolean): ContentTransform {
        val enterOffset: (Int) -> Int = { width ->
            val delta = (width * QUESTION_SLIDE_FRACTION).roundToInt()
            if (forward) delta else -delta
        }
        val exitOffset: (Int) -> Int = { width ->
            val delta = (width * QUESTION_SLIDE_FRACTION).roundToInt()
            if (forward) -delta else delta
        }
        return (
            slideInHorizontally(
                animationSpec = tween(PAGING_ENTER_MS, easing = FastOutSlowInEasing),
                initialOffsetX = enterOffset,
            ) + fadeIn(animationSpec = tween(PAGING_ENTER_MS, easing = FastOutSlowInEasing))
        ) togetherWith (
            slideOutHorizontally(
                animationSpec = tween(PAGING_EXIT_MS, easing = FastOutSlowInEasing),
                targetOffsetX = exitOffset,
            ) + fadeOut(animationSpec = tween(PAGING_EXIT_MS, easing = FastOutSlowInEasing))
        )
    }

    fun statusTransition(): ContentTransform =
        fadeIn(animationSpec = tween(STATUS_ENTER_MS, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(animationSpec = tween(STATUS_EXIT_MS, easing = FastOutSlowInEasing))

    fun navEnterTransition(): EnterTransition =
        slideInHorizontally(
            animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing),
            initialOffsetX = { width -> (width * PAGE_SLIDE_FRACTION).roundToInt() },
        ) + fadeIn(animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing))

    fun navExitTransition(): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing),
            targetOffsetX = { width -> -(width * PAGE_SLIDE_FRACTION).roundToInt() },
        ) + fadeOut(animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing))

    fun navPopEnterTransition(): EnterTransition =
        slideInHorizontally(
            animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing),
            initialOffsetX = { width -> -(width * PAGE_SLIDE_FRACTION).roundToInt() },
        ) + fadeIn(animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing))

    fun navPopExitTransition(): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing),
            targetOffsetX = { width -> (width * PAGE_SLIDE_FRACTION).roundToInt() },
        ) + fadeOut(animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing))
}
