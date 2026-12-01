// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.watchstats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.domain.WatchUpSortOrder
import com.aritxonly.bdfun.core.domain.formatWatchStatsDuration
import com.aritxonly.bdfun.core.domain.sortWatchStatsUps
import com.aritxonly.bdfun.core.domain.watchUpShare
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsWindow
import com.aritxonly.bdfun.core.model.watchstats.WatchUpStats
import com.aritxonly.bdfun.core.model.watchstats.WatchVideoStats
import com.aritxonly.bdfun.ui.rememberImageRequest
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.navigation.TeakChip
import com.aritxonly.teak.common.navigation.TeakSlidingChipRow
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * 「最近爱看」完整排名页：时间窗切换 + 两种排序口径 + 占比列表。
 * 与主页共用同一窗口的快照，切换窗口时父级负责重新拉取。
 */
@Composable
internal fun WatchStatsUpsPage(
    window: WatchStatsWindow,
    stats: WatchVideoStats?,
    loading: Boolean,
    onWindowChange: (WatchStatsWindow) -> Unit,
    onUpClick: (Long) -> Unit,
) {
    var sortOrder by rememberSaveable { mutableStateOf(WatchUpSortOrder.VIDEO_COUNT.name) }
    val order = WatchUpSortOrder.entries.firstOrNull { it.name == sortOrder } ?: WatchUpSortOrder.VIDEO_COUNT
    val sortedUps = remember(stats, order) { sortWatchStatsUps(stats?.topUps.orEmpty(), order) }
    val listState = rememberLazyListState()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    com.aritxonly.teak.common.chrome.TrackTeakPageScroll(listState)
    val orders = WatchUpSortOrder.entries
    val orderChips = remember { orders.map { TeakChip(it.name, it.label) } }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp, end = 12.dp,
            top = statusBarTop + TeakChromeDefaults.ContentTopPadding,
            bottom = navBottom + TeakChromeDefaults.ContentBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "title") {
            com.aritxonly.teak.common.chrome.TeakLargeTitle(
                title = "最近爱看",
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        item(key = "selectors") {
            WatchStatsUpsSelectors(window, order, orderChips, orders, onWindowChange) { sortOrder = it }
        }
        if (stats == null) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (loading) {
                        com.aritxonly.teak.common.chrome.TeakLoadingIndicator()
                    } else {
                        Text(
                            text = "暂时无法读取观看记录，返回后可重新刷新。",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        } else {
            item(key = "summary") {
                WatchStatsUpsSummary(window, stats, order)
            }
            if (stats.topUps.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (stats.videoCount == 0) "这段时间还没有观看记录。"
                        else "这段时间的观看记录中没有可展示的 UP 主信息。",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            itemsIndexed(sortedUps, key = { _, up -> up.mid }) { index, up ->
                WatchStatsUpRankRow(
                    up = up,
                    rank = index + 1,
                    share = watchUpShare(up, stats, order),
                    sortOrder = order,
                    onClick = { onUpClick(up.mid) },
                )
            }
        }
    }
}

/** 排名页顶部的时间窗与排序两行胶囊，拆出来是为了守住单函数行数门槛。 */
@Composable
private fun WatchStatsUpsSelectors(
    window: WatchStatsWindow,
    order: WatchUpSortOrder,
    orderChips: List<TeakChip>,
    orders: List<WatchUpSortOrder>,
    onWindowChange: (WatchStatsWindow) -> Unit,
    onOrderChange: (String) -> Unit,
) {
    Column {
        WatchStatsWindowSelector(window = window, onWindowChange = onWindowChange)
        TeakSlidingChipRow(
            chips = orderChips,
            selectedKey = order.name,
            onSelect = { chip -> orders.firstOrNull { it.name == chip.key }?.let { onOrderChange(it.name) } },
            bleed = 12.dp,
            verticalPadding = 2.dp,
        )
    }
}

@Composable
private fun WatchStatsUpsSummary(window: WatchStatsWindow, stats: WatchVideoStats, order: WatchUpSortOrder) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(window.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        Text(
            "观看 ${stats.videoCount} 个视频 · ${stats.topUps.size} 位 UP 主",
            fontSize = 13.sp,
            color = colors.onSurface,
        )
        Text(
            when (order) {
                WatchUpSortOrder.VIDEO_COUNT ->
                    "按观看视频数排序，占比以本时段全部已统计视频数为基数。点击 UP 主进入空间。"
                WatchUpSortOrder.ESTIMATED_DURATION ->
                    "按估算观看时长排序，占比以本时段全部已统计视频的估算时长为基数。时长按历史播放进度估算，不代表实际停留时间。"
            },
            fontSize = 12.sp,
            color = colors.onSurfaceVariantSummary,
        )
        if (order == WatchUpSortOrder.ESTIMATED_DURATION && stats.totalDurationSec == 0L) {
            Text(
                "该时段估算总时长为 0，暂不计算时长占比。",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
        if (stats.historyMayBeIncomplete) {
            Text(
                "较早的记录尚未全部载入，以下仅统计已载入记录。",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun WatchStatsUpRankRow(
    up: WatchUpStats,
    rank: Int,
    share: Float?,
    sortOrder: WatchUpSortOrder,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .clickable(role = Role.Button, onClickLabel = "进入${up.name}的空间", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$rank", fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (up.face.isNotBlank()) {
                AsyncImage(
                    model = rememberImageRequest(up.face, size = 160),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(up.name.take(1), fontSize = 15.sp, color = colors.onSurfaceVariantSummary)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(up.name, fontSize = 14.sp, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "${up.watchCount} 个视频" + if (share != null) {
                    " · ${sortOrder.shareLabel} ${(share * 100).roundToInt()}%"
                } else {
                    ""
                },
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
            )
            if (up.totalDurationSec > 0L || sortOrder == WatchUpSortOrder.ESTIMATED_DURATION) {
                val duration = if (up.totalDurationSec == 0L) "0 秒" else formatWatchStatsDuration(up.totalDurationSec)
                Text("估算观看 $duration", fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
            }
        }
        Icon(
            imageVector = MiuixIcons.ChevronForward,
            contentDescription = null,
            tint = colors.onSurfaceVariantSummary,
            modifier = Modifier.size(16.dp),
        )
    }
}
