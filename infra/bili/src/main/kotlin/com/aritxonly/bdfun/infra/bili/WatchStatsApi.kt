// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.model.watchstats.WatchStatsHistoryPage
import com.aritxonly.bdfun.infra.bili.mapper.mapWatchStatsHistoryPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 统计专用的历史分页读取：与 [historyPage] 同一个云端接口，
 * 单独成函数是为了不改动既有分片的返回类型（统计需要更多字段且不能丢专栏条目）。
 * 分页大小对齐 BiliPai 回顾功能的 30 条/页。
 */
internal suspend fun BiliApiContext.watchStatsHistoryPage(
    maxCursor: Long,
    viewAtCursor: Long,
): WatchStatsHistoryPage = withContext(Dispatchers.IO) {
    val data = dataRequest(
        "/x/web-interface/history/cursor",
        mapOf(
            "max" to maxCursor.toString(),
            "view_at" to viewAtCursor.toString(),
            "business" to "",
            "ps" to "30",
        ),
    )
    val mapped = mapWatchStatsHistoryPage(data)
    log("WATCHSTATS", "page max=$maxCursor viewAt=$viewAtCursor items=${mapped.items.size}")
    mapped
}
