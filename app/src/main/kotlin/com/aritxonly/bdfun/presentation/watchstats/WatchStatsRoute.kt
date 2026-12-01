// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.watchstats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsWindow
import com.aritxonly.bdfun.feature.watchstats.application.WatchStatsStateHolder

/**
 * 统计页的装配入口：持有状态容器、编排时间窗加载与页内导航。
 *
 * 「查看全部」是页内切换而不是另开 Activity——排名页与主页共用同一份窗口快照，
 * 独立 Activity 反而要把整个统计对象跨进程传来传去。
 */
@Composable
fun WatchStatsRoute(
    stateHolder: WatchStatsStateHolder,
    refreshTick: Int,
    onUpClick: (Long) -> Unit,
    onMemoryPlay: (String) -> Unit,
    onUpsOpenChange: (Boolean) -> Unit = {},
) {
    val uiState by stateHolder.state.collectAsState()
    var window by rememberSaveable { mutableStateOf(WatchStatsWindow.LAST_SEVEN_DAYS.name) }
    val currentWindow = WatchStatsWindow.entries.firstOrNull { it.name == window } ?: WatchStatsWindow.LAST_SEVEN_DAYS
    var showUps by remember { mutableStateOf(false) }
    // 顶栏刷新按钮只发 tick，这里消费：同一窗口强制重拉，其它窗口照常命中缓存。
    var consumedTick by remember { mutableStateOf(refreshTick) }

    androidx.compose.runtime.SideEffect { onUpsOpenChange(showUps) }
    LaunchedEffect(currentWindow, refreshTick) {
        val force = refreshTick != consumedTick
        consumedTick = refreshTick
        stateHolder.load(currentWindow, force = force)
    }
    DisposableEffect(stateHolder) {
        onDispose { stateHolder.close() }
    }
    // 页内「查看全部」展开时，返回键先收回排名页而不是直接退出统计页。
    androidx.activity.compose.BackHandler(enabled = showUps) {
        showUps = false
    }

    if (showUps) {
        WatchStatsUpsPage(
            window = currentWindow,
            stats = uiState.snapshots[currentWindow]?.video,
            loading = uiState.loading,
            onWindowChange = { window = it.name },
            onUpClick = onUpClick,
        )
    } else {
        WatchStatsPage(
            window = currentWindow,
            state = uiState,
            onWindowChange = { window = it.name },
            onUpClick = onUpClick,
            onShowAllUps = { showUps = true },
            onMemoryPlay = { pick -> onMemoryPlay(pick.bvid) },
        )
    }
}
