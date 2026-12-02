package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.feature.library.application.*
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakLargeTitle
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import com.aritxonly.teak.common.motion.TeakParticleBurstLayer
import com.aritxonly.teak.common.motion.TeakParticleBurstState
import com.aritxonly.teak.common.motion.TeakParticleRemovalSync
import com.aritxonly.teak.common.motion.rememberTeakParticleBurstState
import com.aritxonly.teak.common.navigation.TeakPagerTabs
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LibraryModePage(content: LibraryModeContent, layout: LibraryModeLayout, actions: LibraryModeActions) {
    val gridState = rememberLazyGridState()
    RegisterScrollTop(gridState, "library")
    if (layout.isActive) TrackTeakPageScroll(gridState)
    LibraryModeEffects(gridState, layout, actions)
    // 收藏/历史/稍后再看共用一份删除爆炸：删卡片时在卡片原位置炸一簇粒子，
    // 列表本身仍按原来的顺序瞬间重排（懒网格不重排就没有动画可言）。
    val particle = rememberTeakParticleBurstState()
    Box(modifier = Modifier.fillMaxSize()) {
        LibraryGrid(content, layout, actions, gridState, particle)
        TeakParticleBurstLayer(particle)
    }
}

@Composable
private fun LibraryGrid(content: LibraryModeContent, layout: LibraryModeLayout, actions: LibraryModeActions,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    particle: TeakParticleBurstState,
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // 和热门页/搜索结果完全同一套：一列视频行，宽屏用有界网格；
        // 骨架、分页尾巴也直接复用那两份实现，不再单独维护一套卡片。
        val wide = maxWidth >= 600.dp
        LibraryGridBody(content, layout, actions, gridState, wide, statusBarTop, particle)
    }
}

/** 网格主体：标签状态、内容切换过渡和列表本身，拆出来是为了守住单函数行数门槛。 */
@Composable
private fun LibraryGridBody(
    content: LibraryModeContent, layout: LibraryModeLayout, actions: LibraryModeActions,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState, wide: Boolean,
    statusBarTop: androidx.compose.ui.unit.Dp,
    particle: TeakParticleBurstState,
) {
    var historyCategory by remember { mutableStateOf(HistoryCategory.All) }
    // [本地修改] 历史页是否保留专栏条目；上游合并时保留。
    val articleInHistory = com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings.current.articleInHistory
    // 收藏夹/历史分类切换的滑动方向：按标签索引差给出，内容从切换那一侧滑进来。
    var switchDirection by remember { mutableStateOf(1) }
    val switch = rememberContentSwitch(
        Triple(layout.mode, content.folderIndex, historyCategory), switchDirection,
    )
    // 列表滚动时 LazyGrid 的内容 lambda 会反复执行，过滤/映射放在外面只算一次。
    val rows = remember(
        content.folderVideos, content.historyEntries, content.watchLaterEntries,
        layout.mode, historyCategory, articleInHistory,
    ) {
        when (layout.mode) {
            0 -> content.folderVideos
            1 -> content.historyEntries
                // [本地修改] 专栏开关关闭时，专栏条目不出现在历史里（与未加此功能一致）；上游合并时保留。
                .let { entries ->
                    if (articleInHistory) entries else entries.filter { it.historyCategory() != HistoryCategory.Article }
                }
                .filter { historyCategory == HistoryCategory.All || it.historyCategory() == historyCategory }
                .map { it.toCardItem() }
            else -> content.watchLaterEntries.map { it.toVideoItem() }
        }
    }
    // 稍后再看进视频时用完整列表建队列，历史/收藏仍按当前可见结果。
    val queueRows = if (layout.mode == 2 && content.allWatchLater.isNotEmpty()) content.allWatchLater else rows
    // [本地修改] 把「当前分类 + 第一条 + 收藏夹 id」写进页面级目标槽，供省略号菜单用。
    // 只有活跃页才能写：pager 会同时组合相邻页，非活跃页不能覆盖当前页的值。
    val listenTarget = com.aritxonly.bdfun.ui.LocalLibraryListenTarget.current
    if (listenTarget != null && layout.isActive) {
        val firstBvid = rows.firstOrNull()?.bvid.orEmpty()
        androidx.compose.runtime.SideEffect {
            listenTarget.mode = layout.mode
            listenTarget.firstBvid = firstBvid
            listenTarget.title = layout.title
            listenTarget.folderId = content.folders.getOrNull(content.folderIndex)?.id ?: 0L
        }
    }
    // [本地修改] 观看统计入口的页面级可见性写入；上游合并时保留这一行调用。
    LibraryWatchStatsVisibilityEffect(layout)
    // 只对「用户手动删除」炸：切页签/收藏夹/历史分类是整页换内容，generation 一变只重置基线。
    val rowKeys = remember(rows) { rows.map { it.bvid } }
    // 删除声明在 sync 之前登记：数据真正少掉这一项的那一帧才能找到对应锚点。
    LaunchedEffect(particle, layout.removal?.seq) {
        layout.removal?.takeIf { it.seq > 0 }?.let { particle.expectRemoval(it.keys) }
    }
    TeakParticleRemovalSync(
        state = particle,
        generation = Triple(layout.mode, content.folderIndex, historyCategory),
        keys = rowKeys,
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalContentSwitch provides switch) {
        // 组合期取好：LazyGrid 的 scope 不是 @Composable，不能在里面读 CompositionLocal。
        val switchItem = Modifier.contentSwitchItem()
        LazyVerticalGrid(
            state = gridState,
            columns = if (wide) BoundedVideoGridCells(280.dp, 420.dp) else GridCells.Fixed(1),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp,
                top = statusBarTop + TeakChromeDefaults.ContentTopPadding,
                bottom = if (content.batchMode) 92.dp else TeakChromeDefaults.ContentBottomPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            libraryGridHeader(content, layout, actions, historyCategory,
                onHistoryCategory = { category ->
                    val from = HistoryCategory.entries.indexOf(historyCategory)
                    val to = HistoryCategory.entries.indexOf(category)
                    switchDirection = if (to >= from) 1 else -1
                    historyCategory = category
                },
                onFolderSelect = { index ->
                    switchDirection = if (index >= content.folderIndex) 1 else -1
                    actions.onFolderSelect(index)
                },
            )
            libraryModeGridItems(content, layout, actions, historyCategory, rows, queueRows, switchItem, particle)
        }
    }
}

/**
 * [本地修改] 观看统计入口的页面级可见性：活跃历史页 + 设置开关开启。
 * 顶栏按钮拿不到分类页内部状态，只读这个目标槽；上游合并时保留。
 */
@Composable
private fun LibraryWatchStatsVisibilityEffect(layout: LibraryModeLayout) {
    val watchStatsTarget = com.aritxonly.bdfun.ui.LocalLibraryWatchStats.current
    if (watchStatsTarget != null && layout.isActive) {
        val statsEnabled = com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings.current.watchStatsEnabled
        androidx.compose.runtime.SideEffect {
            watchStatsTarget.visible = layout.mode == 1 && statsEnabled
        }
    }
}

/** 空列表提示：放在内容区中间，而不是缩在左上角。 */
internal fun androidx.compose.foundation.lazy.grid.LazyGridScope.libraryEmptyItem(
    mode: Int, historyCategory: HistoryCategory,
) {
    item(key = "library-empty", span = { GridItemSpan(maxLineSpan) }) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    mode == 0 -> "这个收藏夹还没有视频"
                    mode == 1 && historyCategory != HistoryCategory.All -> "该分类下暂无观看记录"
                    else -> "暂时没有内容"
                },
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
internal fun LibraryModeEffects(
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState, layout: LibraryModeLayout, actions: LibraryModeActions,
) {
    if (layout.isActive) {
        LaunchedEffect(gridState, actions.owner) {
            snapshotFlow { gridState.layoutInfo.totalItemsCount to gridState.canScrollForward }.collect { (total, canScroll) ->
                if (total > 0 && !canScroll) actions.onLoadMore()
            }
        }
    }
    val ui = remember { LibraryGridPresentationStateHolder(layout.scrollTopTick) }
    LaunchedEffect(layout.scrollTopTick, layout.isActive) {
        if (!layout.isActive) { ui.seenScrollTop = layout.scrollTopTick; return@LaunchedEffect }
        if (layout.scrollTopTick == ui.seenScrollTop) return@LaunchedEffect
        ui.seenScrollTop = layout.scrollTopTick
        if (layout.scrollTopTick > 0) gridState.animateScrollToItem(0)
    }
}

internal fun androidx.compose.foundation.lazy.grid.LazyGridScope.libraryGridHeader(
    content: LibraryModeContent, layout: LibraryModeLayout, actions: LibraryModeActions,
    historyCategory: HistoryCategory = HistoryCategory.All,
    onHistoryCategory: (HistoryCategory) -> Unit = {},
    onFolderSelect: ((Int) -> Unit)? = null,
) {
    val title = layout.title; val mode = layout.mode; val showModeTabs = layout.showModeTabs
    val modeProgress = layout.modeProgress; val folders = content.folders; val foldersReady = content.foldersReady
    val folderIndex = content.folderIndex; val onSelectMode = actions.onSelectMode
    val selectFolder = onFolderSelect ?: actions.onFolderSelect
    item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
        TeakLargeTitle(
            title = title,
            modifier = Modifier.padding(bottom = 10.dp),
        )
    }
    if (showModeTabs) {
        item(key = "modes", span = { GridItemSpan(maxLineSpan) }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                TeakPagerTabs(
                    options = MODES,
                    selected = mode,
                    onSelect = onSelectMode,
                    itemWidth = 96.dp,
                    backdrop = null,
                    plain = true,
                    position = modeProgress,
                )
            }
        }
    }

    if (mode == 1) {
        item(key = "history-categories", span = { GridItemSpan(maxLineSpan) }) {
            LibraryHistoryCategoryBar(historyCategory, onHistoryCategory)
        }
        // [本地修改] 观看统计入口横幅：只在「全部」分类且开关开启时出现；
        // 与上游合并冲突时整段删除即恢复原状。
        if (historyCategory == HistoryCategory.All) {
            item(key = "watch-stats-entry", span = { GridItemSpan(maxLineSpan) }) {
                val statsEnabled = com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings.current.watchStatsEnabled
                if (statsEnabled) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    com.aritxonly.bdfun.presentation.watchstats.WatchStatsEntryBanner(
                        onClick = { com.aritxonly.bdfun.navigateToWatchStats(context) },
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }
    }

    if (mode == 0 && folders.isNotEmpty() && foldersReady) {
        item(key = "folders", span = { GridItemSpan(maxLineSpan) }) {
            // 首次加载完成后再出现；之后切换收藏夹、重载列表时保持原位，不重播动画。
            LibraryFolderBar(
                folders = folders,
                selectedIndex = folderIndex,
                onSelect = selectFolder,
            )
        }
    }

    // [本地修改] 收藏页专栏区块：开关打开且登录时显示，关闭时与原来完全一致。上游合并时保留。
    if (mode == 0) {
        libraryArticleFavoritesItem()
    }
}

/** 收藏页的「专栏收藏」区块：开关打开时显示，关闭时不渲染任何内容。 */
private fun androidx.compose.foundation.lazy.grid.LazyGridScope.libraryArticleFavoritesItem() {
    item(key = "article-favorites", span = { GridItemSpan(maxLineSpan) }) {
        val enabled = com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings.current.articleInFavorite
        if (enabled) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val holder = androidx.compose.runtime.remember {
                com.aritxonly.bdfun.presentation.article.ArticleFavoriteStateHolder(
                    com.aritxonly.bdfun.AppGraph.articleRepository(),
                )
            }
            androidx.compose.runtime.DisposableEffect(holder) {
                onDispose { holder.close() }
            }
            com.aritxonly.bdfun.presentation.article.ArticleFavoriteSection(holder) { item ->
                context.startActivity(com.aritxonly.bdfun.navigation.createRouteIntent(
                    context, com.aritxonly.bdfun.core.navigation.Route.Article(item.articleId, title = item.title),
                ))
            }
        }
    }
}

internal fun androidx.compose.foundation.lazy.grid.LazyGridScope.libraryGridFooter(
    content: LibraryModeContent, layout: LibraryModeLayout, actions: LibraryModeActions,
) {
    val mode = layout.mode; val canLoadMore = content.canLoadMore
    val folderVideos = content.folderVideos; val historyEntries = content.historyEntries; val watchLaterEntries = content.watchLaterEntries
    val error = content.error; val onLoadMore = actions.onLoadMore
    if (canLoadMore) {
        item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
            // 滑到底时这个哨兵会被组合，随即请求下一页；用列表长度做 key，
            // 新数据到达后如果还没到底，会再次触发。
            val dataSize = if (mode == 0) folderVideos.size else if (mode == 1) {
                historyEntries.size
            } else {
                watchLaterEntries.size
            }
            LaunchedEffect(actions.owner, dataSize) {
                com.aritxonly.bdfun.data.LogCollector.record(
                    "HISTORY",
                    "bottom sentinel mode=$mode size=$dataSize canLoadMore=$canLoadMore",
                )
                onLoadMore()
            }
            Spacer(Modifier.height(1.dp))
        }
    }

    error?.let { message ->
        item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = message,
                modifier = Modifier.padding(vertical = 20.dp),
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                fontSize = 13.sp,
            )
        }
    }
}
