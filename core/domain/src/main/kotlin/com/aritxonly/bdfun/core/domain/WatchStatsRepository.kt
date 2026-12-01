// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsHistoryPage

/**
 * 观看与阅读统计的云端历史读取端口。
 *
 * 单独成端口而不是复用 [LibraryRepository]：统计需要 UP 主 mid/face 与 covers 兜底，
 * 列表用的 [com.aritxonly.bdfun.core.model.library.HistoryItem] 没有这些字段，
 * 给它加字段会改动上游共享模型；另开一条只读链路对合并最安全。
 */
interface WatchStatsRepository {
    /**
     * 拉取一页观看历史。`max/viewAt` 传 0/0 表示首页，
     * 否则传上一页返回的游标；实现方负责分页大小。
     */
    suspend fun historyPage(max: Long, viewAt: Long): Outcome<WatchStatsHistoryPage>
}
