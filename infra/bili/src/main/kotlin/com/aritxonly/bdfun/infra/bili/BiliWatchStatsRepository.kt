// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.WatchStatsRepository

/**
 * 观看与阅读统计的只读仓储实现。
 * 只调一次请求转发，聚合与翻页终止判断都在应用层/领域层完成。
 */
class BiliWatchStatsRepository(private val backend: BiliBackend) : WatchStatsRepository {
    override suspend fun historyPage(max: Long, viewAt: Long) =
        biliOutcome { backend.api.watchStatsHistoryPage(max, viewAt) }
}
