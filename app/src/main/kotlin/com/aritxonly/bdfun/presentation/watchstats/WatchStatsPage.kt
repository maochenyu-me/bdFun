// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.watchstats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.domain.formatWatchStatsDuration
import com.aritxonly.bdfun.core.model.watchstats.WatchMemoryPick
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsWindow
import com.aritxonly.bdfun.feature.watchstats.application.WatchStatsUiState
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.navigation.TeakChip
import com.aritxonly.teak.common.navigation.TeakSlidingChipRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「观看与阅读统计」主页：窗口切换 + 概览 + 趋势图 + 完播率 + 常看 UP 主 + 往日拾遗。
 * 结构对齐 BiliPai PersonalRecapScreen，视觉换成本项目 Miuix 卡片体系。
 */
@Composable
internal fun WatchStatsPage(
    window: WatchStatsWindow,
    state: WatchStatsUiState,
    onWindowChange: (WatchStatsWindow) -> Unit,
    onUpClick: (Long) -> Unit,
    onShowAllUps: () -> Unit,
    onMemoryPlay: (WatchMemoryPick) -> Unit,
) {
    val listState = rememberLazyListState()
    val snapshot = state.snapshots[window]
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    com.aritxonly.teak.common.chrome.TrackTeakPageScroll(listState)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp, end = 12.dp,
            top = statusBarTop + TeakChromeDefaults.ContentTopPadding,
            bottom = navBottom + TeakChromeDefaults.ContentBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 页面骨架的约定：大标题占位必须在列表首项，内容才不会顶进顶栏区域。
        item(key = "title") {
            com.aritxonly.teak.common.chrome.TeakLargeTitle(
                title = "观看与阅读统计",
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        item(key = "window_selector") {
            WatchStatsWindowSelector(window = window, onWindowChange = onWindowChange)
        }
        if (snapshot == null && state.loading) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    com.aritxonly.teak.common.chrome.TeakLoadingIndicator()
                }
            }
        } else if (snapshot == null) {
            item(key = "error") {
                Text(
                    text = state.error ?: "暂时无法读取观看记录，点击右上角可重新刷新。",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        } else {
            item(key = "overview") {
                WatchStatsOverviewCard(snapshot, window)
            }
            if (snapshot.video.topUps.isNotEmpty()) {
                item(key = "top_ups") {
                    WatchStatsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "最近爱看的 UP 主",
                                fontSize = 14.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (snapshot.video.topUps.size > 5) {
                                TextButton(text = "查看全部", onClick = onShowAllUps)
                            }
                        }
                        WatchStatsUpRow(ups = snapshot.video.topUps, onUpClick = onUpClick)
                    }
                }
            }
            snapshot.memory?.let { pick ->
                item(key = "memory") {
                    WatchStatsMemoryCard(pick = pick, onPlay = onMemoryPlay)
                }
            }
        }
    }
}

/** 时间窗三选一：与收藏夹/历史分类同一套滑动胶囊控件。 */
@Composable
internal fun WatchStatsWindowSelector(window: WatchStatsWindow, onWindowChange: (WatchStatsWindow) -> Unit) {
    val windows = WatchStatsWindow.entries
    val chips = remember { windows.map { TeakChip(it.name, it.label) } }
    TeakSlidingChipRow(
        chips = chips,
        selectedKey = window.name,
        onSelect = { chip -> windows.firstOrNull { it.name == chip.key }?.let(onWindowChange) },
        bleed = 12.dp,
        verticalPadding = 2.dp,
    )
}

/** 概览卡：双列计数 + 趋势图 + 完播率 + 统计不全提示。 */
@Composable
private fun WatchStatsOverviewCard(
    snapshot: com.aritxonly.bdfun.feature.watchstats.application.WatchStatsSnapshot,
    window: WatchStatsWindow,
) {
    val colors = MiuixTheme.colorScheme
    val video = snapshot.video
    val article = snapshot.article
    WatchStatsCard {
        if (video.videoCount <= 0 && article.readCount <= 0) {
            Text(
                text = "这段时间还没有阅读或观看记录。",
                fontSize = 13.sp,
                color = colors.onSurfaceVariantSummary,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WatchStatsCountCell(
                    icon = com.aritxonly.teak.common.icons.LucideIcons.BookOpen,
                    title = "读了 ${article.readCount} 篇专栏",
                    detail = "",
                )
                if (video.videoCount > 0) {
                    WatchStatsCountCell(
                        icon = com.aritxonly.teak.common.icons.LucideIcons.MonitorPlay,
                        title = "看了 ${video.videoCount} 个视频",
                        detail = formatWatchStatsDuration(video.totalDurationSec),
                    )
                }
            }
            WatchStatsActivityChart(window = window, article = article, video = video)
            if (video.videoCount > 0) {
                WatchStatsProgress(
                    label = "视频看完比例",
                    detail = "${video.finishedCount} / ${video.videoCount}",
                    fraction = video.finishedCount.toFloat() / video.videoCount,
                )
            }
            if (video.historyMayBeIncomplete) {
                Text(
                    text = "较早的记录尚未全部载入，统计仅包含已载入的记录。",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            Text(
                text = "观看时长按历史播放进度估算，不代表实际停留时间。",
                fontSize = 11.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}
