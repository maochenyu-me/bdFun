// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.watchstats.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.WatchStatsRepository
import com.aritxonly.bdfun.core.domain.aggregateWatchArticleStats
import com.aritxonly.bdfun.core.domain.aggregateWatchVideoStats
import com.aritxonly.bdfun.core.domain.pickWatchMemory
import com.aritxonly.bdfun.core.domain.resolveWatchStatsWindowStart
import com.aritxonly.bdfun.core.model.watchstats.WatchArticleStats
import com.aritxonly.bdfun.core.model.watchstats.WatchMemoryPick
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsEntry
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsWindow
import com.aritxonly.bdfun.core.model.watchstats.WatchVideoStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 单个时间窗的一份统计快照。 */
data class WatchStatsSnapshot(
    val window: WatchStatsWindow,
    val video: WatchVideoStats,
    val article: WatchArticleStats,
    val memory: WatchMemoryPick?,
)

data class WatchStatsUiState(
    val snapshots: Map<WatchStatsWindow, WatchStatsSnapshot> = emptyMap(),
    /** 正在拉取的窗口集合：不同窗口的加载互不阻塞，切换窗口不会因为别的窗口在拉而空白。 */
    val loadingWindows: Set<WatchStatsWindow> = emptySet(),
    val error: String? = null,
) {
    val loading: Boolean get() = loadingWindows.isNotEmpty()
}

/** 单窗最多翻 [MAX_PAGES] 页（30 条/页，共 300 条），防止重度用户无限翻页。 */
internal const val WATCH_STATS_MAX_PAGES = 10

/**
 * 观看与阅读统计的状态容器：按时间窗拉取云端历史并缓存快照。
 *
 * 数据本身来自登录账号的云端历史，天然按账号隔离；[isCurrentOwner]
 * 只负责账号切换/页面关闭后丢弃迟到的结果，与媒体库等页面同一套写法。
 */
class WatchStatsStateHolder(
    private val repository: WatchStatsRepository,
    private val isCurrentOwner: () -> Boolean = { true },
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private val mutable = MutableStateFlow(WatchStatsUiState())
    val state = mutable.asStateFlow()
    private var closed = false
    private val active get() = !closed && isCurrentOwner()

    fun close() {
        closed = true
        mutable.update { it.copy(loadingWindows = emptySet()) }
    }

    /**
     * 拉取（或复用）某个窗口的快照。
     * [force] 为真时无视缓存重拉；失败时保留旧快照与旧错误展示语义：
     * 有旧数据只更新加载位，首屏失败才给出错误文案。
     */
    suspend fun load(window: WatchStatsWindow, force: Boolean = false) {
        if (!active) return
        if (!force && mutable.value.snapshots.containsKey(window)) return
        if (window in mutable.value.loadingWindows) return
        mutable.update { it.copy(loadingWindows = it.loadingWindows + window, error = null) }
        try {
            val startMs = resolveWatchStatsWindowStart(nowMs(), window)
            when (val entries = fetchEntries(startMs)) {
                is Outcome.Success -> {
                    if (!active) return
                    val snapshot = buildSnapshot(window, entries.value, startMs)
                    mutable.update { it.copy(snapshots = it.snapshots + (window to snapshot)) }
                }
                is Outcome.Failure -> {
                    if (!active) return
                    if (!mutable.value.snapshots.containsKey(window)) {
                        mutable.update { it.copy(error = "观看记录加载失败，请检查网络后点右上角重试") }
                    }
                }
            }
        } finally {
            mutable.update { it.copy(loadingWindows = it.loadingWindows - window) }
        }
    }

    /** 游标分页拉满窗口：view_at 单调递减，页尾已早于窗口起点即可提前终止。 */
    private suspend fun fetchEntries(windowStartMs: Long): Outcome<List<WatchStatsEntry>> {
        val collected = mutableListOf<WatchStatsEntry>()
        var cursorMax = 0L
        var cursorViewAt = 0L
        for (pageIndex in 0 until WATCH_STATS_MAX_PAGES) {
            if (!active) throw CancellationException("统计页面已关闭")
            when (val result = repository.historyPage(cursorMax, cursorViewAt)) {
                is Outcome.Failure -> return if (pageIndex == 0) Outcome.Failure(result.error)
                    else Outcome.Success(collected)
                is Outcome.Success -> {
                    val page = result.value
                    currentCoroutineContext().ensureActive()
                    if (!active) throw CancellationException("统计页面已关闭")
                    if (page.items.isEmpty()) break
                    collected += page.items
                    val last = page.items.last()
                    if (last.viewAtSec * 1000L < windowStartMs) break
                    if (!page.hasMore) break
                    if (page.cursorMax <= 0L || (page.cursorMax == cursorMax && page.cursorViewAt == cursorViewAt)) break
                    cursorMax = page.cursorMax
                    cursorViewAt = page.cursorViewAt
                }
            }
        }
        return Outcome.Success(collected)
    }

    private fun buildSnapshot(
        window: WatchStatsWindow,
        entries: List<WatchStatsEntry>,
        startMs: Long,
    ): WatchStatsSnapshot {
        val incomplete = entries.size >= WATCH_STATS_MAX_PAGES * 30 &&
            (entries.lastOrNull()?.viewAtSec ?: 0L) * 1000L >= startMs
        return WatchStatsSnapshot(
            window = window,
            video = aggregateWatchVideoStats(entries, startMs, incomplete),
            article = aggregateWatchArticleStats(entries, startMs),
            memory = pickWatchMemory(entries, nowMs()),
        )
    }
}
