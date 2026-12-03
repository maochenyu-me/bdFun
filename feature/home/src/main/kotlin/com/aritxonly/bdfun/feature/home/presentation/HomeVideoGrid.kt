package com.aritxonly.bdfun.feature.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.domain.homeLargeCardColumns
import com.aritxonly.bdfun.core.domain.resolveHomeHeroItemLimit
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.teak.common.theme.TeakStyle
import com.aritxonly.teak.common.theme.TeakUiStyle

@Composable
internal fun HomeVideoGrid(
    state: HomeFeedState, largeCards: Boolean, autoPlay: HomeLargeCardAutoPlay,
    geometry: HomeGridGeometry,
    ui: HomePresentationStateHolder, refreshConnection: NestedScrollConnection,
    scope: kotlinx.coroutines.CoroutineScope, onOpenVideo: (VideoItem) -> Unit, host: HomePresentationHost,
    heroOptions: HomeHeroOptions,
    refreshOptions: HomeRefreshOptions = HomeRefreshOptions(),
    onDividerClick: () -> Unit = {},
) {
    val width = geometry.width
    val height = geometry.height
    val statusBarTop = geometry.statusBarTop
    // 哔哩哔哩布局的分段 Tab 和首行卡片之间再多留 5dp，和原版间距对齐。
    val sectionGap = if (TeakUiStyle.current == TeakStyle.Official) 5.dp else 0.dp
// 轮播挑走的条目会从网格里排除，刷新后必须给新增内容留够网格位，否则一刷新就只剩两三张新卡。
    val heroLimit = resolveHomeHeroItemLimit(state.oldContentStartIndex, HomeHeroMaxItems)
    val hero = remember(state.videos, heroOptions.enabled, heroLimit) {
        if (heroOptions.enabled && heroLimit > 0) {
            selectHomeHeroVideos(state.videos).take(heroLimit)
        } else {
            emptyList()
        }
    }
    val displayed = remember(state.videos, hero) { excludeHomeHeroVideos(state.videos, hero) }
    val dividerIndex = resolveHomeRefreshDividerIndex(state, displayed, refreshOptions)
    // 定位胶囊要能滚到这里：网格 item 下标 = 前置的轮播项 + 分隔条之前的条目数。
    val dividerItemIndex = if (dividerIndex < 0) -1 else dividerIndex + if (hero.isEmpty()) 0 else 1
    androidx.compose.runtime.SideEffect { ui.refreshDividerIndex = dividerItemIndex }
    val smallestWidthDp = LocalConfiguration.current.smallestScreenWidthDp
    // 列定义与内边距只在宽度/样式变化时重建，避免每次重组都让整张网格重新测量。
    val columns = remember(width, height, largeCards, smallestWidthDp, host) {
        when {
            // 大卡：大型设备横屏 4 列、中型横屏 2 列，竖屏和手机始终 1 列（规则见 core:domain）。
            largeCards -> GridCells.Fixed(
                homeLargeCardColumns(width.value, height.value, smallestWidthDp),
            )
            width >= 600.dp -> host.gridCells(180.dp, 260.dp)
            else -> GridCells.Fixed(2)
        }
    }
    val contentPadding = remember(host, statusBarTop, sectionGap) {
        PaddingValues(
            start = 12.dp,
            top = host.topBarHeight + statusBarTop + 6.dp + sectionGap,
            end = 12.dp,
            // 让最后一排卡片能滚出悬浮底栏
            bottom = 104.dp,
        )
    }
    LazyVerticalGrid(
        columns = columns,
        state = state.gridState,
        modifier = Modifier
            .fillMaxSize()
            // 下拉位移只改绘制层：用 offset{} 会让整张 LazyGrid 每帧重新测量/摆放。
            .graphicsLayer { translationY = ui.pullOffset }
            .nestedScroll(refreshConnection),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        homeGridItems(
            HomeGridItems(
                state = state, hero = hero, displayed = displayed,
                largeCards = largeCards, autoPlay = autoPlay, heroOptions = heroOptions,
                ui = ui, host = host,
                layout = HomeGridLayout(
                    statusBarTop = statusBarTop, sectionGap = sectionGap,
                    dividerIndex = dividerIndex, onDividerClick = onDividerClick,
                    scope = scope, onOpenVideo = onOpenVideo,
                ),
            ),
        )
    }
}

/** [homeGridItems] 的入参分组：条目顺序依赖这些值，但逐个平铺会超过 12 参数门槛。 */
private data class HomeGridItems(
    val state: HomeFeedState,
    val hero: List<VideoItem>,
    val displayed: List<VideoItem>,
    val largeCards: Boolean,
    val autoPlay: HomeLargeCardAutoPlay,
    val heroOptions: HomeHeroOptions,
    val ui: HomePresentationStateHolder,
    val host: HomePresentationHost,
    /** 网格的排布参数：骨架留白、分隔条位置、滚动回调，都是「整张网格」层面的东西。 */
    val layout: HomeGridLayout,
)

/**
 * 网格自身的排布参数。
 *
 * [dividerIndex] 与 [onDividerClick] 永远一起用（有分隔条才有它的点击动作），
 * [sectionGap] 又只喂给骨架与内边距，所以并在一组，不各占一个参数位。
 */
private data class HomeGridLayout(
    val statusBarTop: Dp,
    val sectionGap: Dp,
    val dividerIndex: Int,
    val onDividerClick: () -> Unit,
    val scope: kotlinx.coroutines.CoroutineScope,
    val onOpenVideo: (VideoItem) -> Unit,
)

/**
 * 网格里的条目：骨架 / 轮播 / 视频卡 / 页脚。
 *
 * 从 [HomeVideoGrid] 抽出来的唯一原因是后者合并后超过 80 行门槛；
 * 条目顺序和参数读取时机与原来完全一致。
 */
private fun androidx.compose.foundation.lazy.grid.LazyGridScope.homeGridItems(items: HomeGridItems) {
    val layout = items.layout
    with(items) {
        if (state.loading && state.videos.isEmpty()) {
            // contentPadding.top 会让加载项整体下移，这里把同样的距离补回给高度计算，
            // 让加载图标重新回到屏幕正中。
            item(key = "skeleton", span = { GridItemSpan(maxLineSpan) }) {
                com.aritxonly.teak.common.chrome.TeakLoadingIndicator(
                    label = "正在加载…",
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        translationY = host.topBarHeight.toPx() + layout.statusBarTop.toPx() +
                            12.dp.toPx() + layout.sectionGap.toPx() * 2
                    },
                )
            }
        }
        if (hero.isNotEmpty()) {
            item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
                HomeHeroCarousel(
                    videos = hero,
                    autoplay = heroOptions.autoplay,
                    onOpen = { video ->
                        state.open(video)
                        layout.onOpenVideo(video)
                    },
                    preview = host.heroPreview,
                )
            }
        }
        // 自动播放只作用于筛选后的网格条目：轮播挑走的视频不在网格里，不会参与选中心卡片。
        homeVideoItems(
            state, displayed, largeCards, autoPlay, ui, layout.onOpenVideo, host,
            layout.dividerIndex, layout.onDividerClick,
        )
        if (state.videos.isNotEmpty()) {
            item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
                HomeFeedFooter(state, layout.scope)
            }
        }
    }
}
