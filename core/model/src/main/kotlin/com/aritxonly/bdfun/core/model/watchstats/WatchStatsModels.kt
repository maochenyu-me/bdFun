// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.model.watchstats

/** 统计条目的内容身份：专栏（article/opus）的 bvid 为空串，只有 oid 指向文章。 */
data class WatchStatsIdentity(
    val bvid: String,
    val aid: Long,
    val cid: Long,
    val epid: Long,
    val business: String,
)

/** 条目作者：「常看 UP 主」排名需要 mid 与头像。 */
data class WatchStatsAuthor(
    val mid: Long,
    val name: String,
    val face: String,
)

/**
 * 统计用历史条目：比 [com.aritxonly.bdfun.core.model.library.HistoryItem] 多了
 * UP 主 mid/face 与 covers 兜底，因为「常看 UP 主」排名需要它们，而列表用条目没有。
 */
data class WatchStatsEntry(
    val identity: WatchStatsIdentity,
    val author: WatchStatsAuthor,
    val title: String,
    val cover: String,
    val covers: List<String>,
    /** 观看时间（秒）。 */
    val viewAtSec: Long,
    /** 播放进度（秒），-1 表示已看完。 */
    val progress: Int,
    /** 稿件总时长（秒）。 */
    val duration: Int,
) {
    val bvid: String get() = identity.bvid
    val aid: Long get() = identity.aid
    val cid: Long get() = identity.cid
    val epid: Long get() = identity.epid
    val business: String get() = identity.business
    val authorMid: Long get() = author.mid
    val authorName: String get() = author.name
    val authorFace: String get() = author.face
}

/** 游标分页的一页；统计拉取只关心条目与下一页游标。 */
data class WatchStatsHistoryPage(
    val items: List<WatchStatsEntry>,
    val cursorMax: Long,
    val cursorViewAt: Long,
    val hasMore: Boolean,
)

/** 回顾时间窗：今日 / 近七天 / 近一个月。 */
enum class WatchStatsWindow(val label: String) {
    TODAY("今日"),
    LAST_SEVEN_DAYS("近七天"),
    LAST_MONTH("近一个月"),
}

/** 窗口内视频侧聚合结果。 */
data class WatchVideoStats(
    val videoCount: Int = 0,
    val totalDurationSec: Long = 0L,
    val finishedCount: Int = 0,
    val topUps: List<WatchUpStats> = emptyList(),
    val watchTimestampsMs: List<Long> = emptyList(),
    /** 拉满分页上限仍未覆盖窗口起点时为真：统计可能不全，界面要如实标注。 */
    val historyMayBeIncomplete: Boolean = false,
)

/** 窗口内专栏阅读侧聚合结果。 */
data class WatchArticleStats(
    val readCount: Int = 0,
    val readTimestampsMs: List<Long> = emptyList(),
)

/** 单个 UP 主在窗口内的观看量。 */
data class WatchUpStats(
    val mid: Long,
    val name: String,
    val face: String,
    val watchCount: Int,
    val totalDurationSec: Long,
)

/** 「往日拾遗」：那年今日或往日重温。 */
enum class WatchMemoryKind {
    ON_THIS_DAY,
    REWATCH_GEM,
}

data class WatchMemoryPick(
    val kind: WatchMemoryKind,
    val badgeText: String,
    val subtitle: String,
    val bvid: String,
    val cid: Long,
    val title: String,
    val coverUrl: String,
    val upName: String,
    val durationSec: Int,
    val viewAtSec: Long,
)
