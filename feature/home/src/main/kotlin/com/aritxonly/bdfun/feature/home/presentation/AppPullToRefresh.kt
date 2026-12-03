package com.aritxonly.bdfun.feature.home.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.chrome.TeakTvLoading
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.RefreshState
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import kotlin.math.roundToInt

/** 小电视占据的刷新头高度；同时用作 Miuix 的 circleSize 以撑开 header。 */
private val RefreshIndicatorSize = 48.dp

/**
 * 首页 / 各列表页统一的下拉刷新外壳。
 *
 * 手势、阻尼、阈值和收尾时序都用 Miuix 原生 [PullToRefresh]，只把内置圆形指示器换成
 * B 站小电视：内置指示器用透明色隐藏但保留布局，header 高度仍由它撑开，
 * 小电视叠在同一位置并按下拉进度淡入、松手后播动画。
 */
@Composable
fun AppPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    val topPaddingPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        contentPadding.calculateTopPadding().toPx()
    }
    val indicatorSizePx = with(androidx.compose.ui.platform.LocalDensity.current) {
        RefreshIndicatorSize.toPx()
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            pullToRefreshState = state,
            contentPadding = contentPadding,
            // 透明色只用于隐藏内置圆形与文案，几何尺寸仍按 circleSize 撑开 header。
            color = Color.Transparent,
            circleSize = RefreshIndicatorSize,
            content = content,
        )
        // 小电视：跟随 header 展开高度居中，进度即透明度，松手进入刷新后播动画。
        val reveal = { state.visualProgress.coerceIn(0f, 1f) }
        if (state.refreshState != RefreshState.Idle) {
            TeakTvLoading(
                size = RefreshIndicatorSize,
                animated = state.refreshState == RefreshState.Refreshing ||
                    state.refreshState == RefreshState.RefreshComplete,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        val headerHeight = (RefreshIndicatorSize.toPx() + 36.dp.toPx()) * reveal()
                        IntOffset(0, (topPaddingPx + (headerHeight - indicatorSizePx) / 2f).roundToInt())
                    }
                    .graphicsLayer { alpha = reveal() },
            )
        }
    }
}