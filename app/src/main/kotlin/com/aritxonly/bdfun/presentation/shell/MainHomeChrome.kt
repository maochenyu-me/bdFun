package com.aritxonly.bdfun

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.ui.HomePullIndicator
import com.aritxonly.bdfun.ui.HomeTopBarHeight
import com.aritxonly.bdfun.ui.homeTopBarHeight
import com.aritxonly.bdfun.ui.showToast

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.MainHomeChrome(
    settings: SettingsBindings,
    shell: MainShellState,
    pageFloat: () -> Float,
) {
    val ui = shell.ui
    val homeFeed = shell.feeds.home
    // 推荐 / 直播 / 热门 / 番剧 / 影视 各自一份滚动进度，但顶栏和搜索过渡是同一份实现。
    val activeChrome = when (ui.homeSection) {
        1 -> shell.chrome.live
        2 -> shell.chrome.popular
        3 -> shell.chrome.bangumi
        4 -> shell.chrome.cinema
        else -> shell.chrome.home
    }
    // 下拉刷新指示器：各段各一份状态，都画在 App 层同一个位置。
    val liveState = if (ui.homeSection == 1) AppGraph.livePageState else null
    val popularState = if (ui.homeSection == 2) AppGraph.popularPageState else null
    val bangumiState = if (ui.homeSection == 3) AppGraph.bangumiPageState else null
    val cinemaState = if (ui.homeSection == 4) AppGraph.cinemaPageState else null
    val pullRefreshing = liveState?.refreshing ?: popularState?.refreshing
        ?: bangumiState?.refreshing ?: cinemaState?.refreshing ?: homeFeed.refreshing
    // 下滑位移只在绘制阶段读：拖动期间不再让整块顶栏逐帧重组。
    val pullOffsetDp = remember(liveState, popularState, bangumiState, cinemaState, homeFeed) {
        androidx.compose.runtime.derivedStateOf {
            liveState?.pullOffsetDp ?: popularState?.pullOffsetDp
                ?: bangumiState?.pullOffsetDp ?: cinemaState?.pullOffsetDp ?: homeFeed.pullOffsetDp
        }
    }

    // 哔哩哔哩布局：分段条随手指方向收起/露出；HyperOS 4 的底栏搜索页不适用。
    val tabsAway = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (settings.interfaceStyle == 0 && !ui.showSearch) activeChrome.scrollAway else 0f,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "homeTabsAway",
    )
    // 哔哩哔哩/经典布局把分段条另起一行，顶栏内容比单行高 40dp；渐进模糊仍按单行铺，
    // 否则首页的模糊/染色会比 HyperOS 4（以及其他页面）多往下糊一截。
    if (!(ui.showSearch && ui.searchSubmitted != null && com.aritxonly.bdfun.ui.useSingleRowSearchResults())) MainTopBarChrome(
        shell = shell,
        pageIndex = 0,
        pageFloat = pageFloat,
        surface = activeChrome,
        materialContentHeightLimit = homeBarMaterialHeightLimit(settings),
    ) {
        MainHomeBarContent(
            settings, shell,
            tabsCollapseProgress = { tabsAway.value },
        )
    }

    // 省略号形变菜单：宿主挂在玻璃采样树外，面板从卡片图标处展开且不会 RenderNode 递归。
    val menuContext = androidx.compose.ui.platform.LocalContext.current
    com.aritxonly.bdfun.feature.home.presentation.HomeVideoMorphHost(homeFeed) {
        menuContext.showToast(it)
    }

    val showHomeIndicator by remember(pageFloat) {
        androidx.compose.runtime.derivedStateOf { pageFloat() < 0.99f }
    }
    if (showHomeIndicator) {
        // 下拉刷新指示器：独立覆盖层，挂在 App 层，探出顶栏也不会被裁掉。
        // 透明度直接由下拉位移决定：位移 58dp 开始淡入、84dp 全显；
        // 卡片在位移 <46dp 时才会撞到小电视，因此永远追不上。
        // 显隐只在越过阈值的那一刻重组一次，淡入与位移仍在绘制阶段按帧读取。
        val indicatorVisible by androidx.compose.runtime.remember(pullOffsetDp) {
            androidx.compose.runtime.derivedStateOf {
                ((pullOffsetDp.value - 58f) / 26f) > 0.005f
            }
        }
        if (pullRefreshing || indicatorVisible) {
            HomePullIndicator(
                reveal = {
                    if (pullRefreshing) 1f else ((pullOffsetDp.value - 58f) / 26f).coerceIn(0f, 1f)
                },
                animated = pullRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = homeTopBarHeight(settings.interfaceStyle) + 4.dp),
            )
        }
    }
}

/**
 * 分段条另起一行的布局（哔哩哔哩/经典竖屏）只按单行顶栏给渐进模糊定高：
 * 否则 104dp 的顶栏会把模糊和染色一起拉长，比 HyperOS 4 和其他页面多糊一截。
 */
@Composable
private fun homeBarMaterialHeightLimit(settings: SettingsBindings): androidx.compose.ui.unit.Dp? {
    if (homeTopBarHeight(settings.interfaceStyle) <= HomeTopBarHeight) return null
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return HomeTopBarHeight + statusBarTop
}
