package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 状态栏高度（dp）。
 *
 * 优先用 `statusBarsIgnoringVisibility`：全屏进出、状态栏隐藏时数值不会瞬间变 0。
 * 刚进 Activity 的头一帧 window insets 可能还没下发（读到 0），这时用系统资源
 * `android:dimen/status_bar_height` 兜底——它是每台设备自己的真实高度，不是写死的 24dp。
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun rememberStatusBarTop(): Dp {
    val fromInsets = WindowInsets.statusBarsIgnoringVisibility
        .asPaddingValues()
        .calculateTopPadding()
    if (fromInsets > 0.dp) return fromInsets
    val context = LocalContext.current
    val density = LocalDensity.current
    return remember(context, density) {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) {
            with(density) { context.resources.getDimensionPixelSize(id).toDp() }
        } else {
            0.dp
        }
    }
}

/**
 * 视频页底部 sheet 的最大高度：让浮层从播放器下边界开始，不把半屏视频盖住。
 *
 * 全屏、分栏或读不到播放器底边时返回 [fallback]（保持原 MEDIUM 高度）；
 * 正常的半屏竖屏播放器会得到「窗口高度 - 播放器底边 - 8dp」。
 */
@Composable
fun rememberVideoSheetMaxHeight(
    playerBottomPx: Float,
    fullscreen: Boolean,
    fallback: Dp = 600.dp,
): Dp {
    if (fullscreen || playerBottomPx <= 0f) return fallback
    val density = LocalDensity.current
    val windowHeight = androidx.compose.ui.platform.LocalWindowInfo.current.containerDpSize.height
    val bottom = with(density) { playerBottomPx.toDp() }
    // 24dp 拖拽条 + 8dp 间隙都算进预算：body 顶边才会落在播放器下沿之内。
    val available = windowHeight - bottom - 32.dp
    // 短窗/分栏也压住，不再退回 600dp 去盖住画面。
    return available.coerceIn(200.dp, fallback)
}

/** 导航栏高度（dp）：Dialog 里 `navigationBarsPadding()` 偶尔读不到 insets，用系统资源兜底。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun rememberNavigationBarBottom(): Dp {
    val fromInsets = WindowInsets.navigationBarsIgnoringVisibility
        .asPaddingValues()
        .calculateBottomPadding()
    if (fromInsets > 0.dp) return fromInsets
    val context = LocalContext.current
    val density = LocalDensity.current
    return remember(context, density) {
        val id = context.resources.getIdentifier("navigation_bar_height", "dimen", "android")
        if (id > 0) {
            with(density) { context.resources.getDimensionPixelSize(id).toDp() }
        } else {
            0.dp
        }
    }
}
