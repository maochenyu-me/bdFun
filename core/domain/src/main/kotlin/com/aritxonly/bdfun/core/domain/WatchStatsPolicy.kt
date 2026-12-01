// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.watchstats.WatchArticleStats
import com.aritxonly.bdfun.core.model.watchstats.WatchMemoryKind
import com.aritxonly.bdfun.core.model.watchstats.WatchMemoryPick
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsEntry
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsWindow
import com.aritxonly.bdfun.core.model.watchstats.WatchUpStats
import com.aritxonly.bdfun.core.model.watchstats.WatchVideoStats
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 观看与阅读统计的纯业务策略：聚合口径移植自 BiliPai PersonalRecapPolicy，
 * 阅读侧从 RSS 换成本项目云端历史里的 article（专栏）条目。
 * 全部为纯函数，方便 JVM 单测固定边界。
 */

/** 计入「观看」的 business 集合：直播、文章都不算观看时长。 */
private val VIDEO_BUSINESSES = setOf("archive", "pgc", "cheese", "pugv")

/** 窗口起点：今日取当天零点（本地时区），其余按滚动 24h×N 窗口。 */
fun resolveWatchStatsWindowStart(nowMs: Long, window: WatchStatsWindow, zone: ZoneId = ZoneId.systemDefault()): Long =
    when (window) {
        WatchStatsWindow.TODAY -> Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            .atStartOfDay(zone).toInstant().toEpochMilli()
        WatchStatsWindow.LAST_SEVEN_DAYS -> nowMs - 7L * 24 * 60 * 60 * 1000
        WatchStatsWindow.LAST_MONTH -> nowMs - 30L * 24 * 60 * 60 * 1000
    }

internal fun WatchStatsEntry.isVideoBusiness(): Boolean = business.trim().lowercase() in VIDEO_BUSINESSES

/** 专栏业务值有 article / article-list 与图文动态的 opus，都算「阅读」。 */
internal fun WatchStatsEntry.isArticleBusiness(): Boolean {
    val value = business.trim().lowercase()
    return value.contains("article") || value == "opus"
}

/** progress == -1 表示看完，用完整时长；否则按已看进度计（估算，非真实停留）。 */
internal fun watchStatsDurationOf(item: WatchStatsEntry): Long {
    val duration = item.duration.coerceAtLeast(0).toLong()
    return if (item.progress == -1) duration
    else item.progress.toLong().coerceIn(0L, duration)
}

/** 视频侧聚合：观看数、估算总时长、完播数与常看 UP 主（次数降序，其次时长降序）。 */
fun aggregateWatchVideoStats(
    items: List<WatchStatsEntry>,
    windowStartMs: Long,
    historyMayBeIncomplete: Boolean = false,
): WatchVideoStats {
    val windowStartSec = windowStartMs / 1000L
    val inWindow = items.filter { it.viewAtSec >= windowStartSec && it.isVideoBusiness() }
    if (inWindow.isEmpty()) {
        return WatchVideoStats(historyMayBeIncomplete = historyMayBeIncomplete)
    }
    val totalDurationSec = inWindow.sumOf(::watchStatsDurationOf)
    val topUps = inWindow
        .filter { it.authorMid > 0L }
        .groupBy { it.authorMid }
        .map { (mid, entries) ->
            WatchUpStats(
                mid = mid,
                name = entries.firstOrNull()?.authorName.orEmpty().ifBlank { "UP主" },
                face = entries.firstOrNull()?.authorFace.orEmpty(),
                watchCount = entries.size,
                totalDurationSec = entries.sumOf(::watchStatsDurationOf),
            )
        }
        .sortedWith(compareByDescending<WatchUpStats> { it.watchCount }.thenByDescending { it.totalDurationSec })
    return WatchVideoStats(
        videoCount = inWindow.size,
        totalDurationSec = totalDurationSec,
        finishedCount = inWindow.count { it.progress == -1 },
        topUps = topUps,
        watchTimestampsMs = inWindow.map { it.viewAtSec * 1000L },
        historyMayBeIncomplete = historyMayBeIncomplete,
    )
}

/** 专栏阅读侧聚合：窗口内 article 条目的数量与时间戳。 */
fun aggregateWatchArticleStats(items: List<WatchStatsEntry>, windowStartMs: Long): WatchArticleStats {
    val windowStartSec = windowStartMs / 1000L
    val inWindow = items.filter { it.viewAtSec >= windowStartSec && it.isArticleBusiness() }
    return WatchArticleStats(
        readCount = inWindow.size,
        readTimestampsMs = inWindow.map { it.viewAtSec * 1000L },
    )
}

/**
 * 活动趋势分桶：今日 24 桶按小时，其余按天。
 * 早于起点的数据不计；返回长度恒为 bucketCount。
 */
fun watchStatsActivityBuckets(timestampsMs: List<Long>, startMs: Long, bucketCount: Int): List<Int> {
    val buckets = MutableList(bucketCount) { 0 }
    val hourMs = 3_600_000L
    val bucketMs = if (bucketCount == 24) hourMs else hourMs * 24
    timestampsMs.forEach { timestamp ->
        if (timestamp >= startMs) {
            val index = ((timestamp - startMs) / bucketMs).toInt()
            if (index in buckets.indices) buckets[index]++
        }
    }
    return buckets
}

fun watchStatsBucketCount(window: WatchStatsWindow): Int = when (window) {
    WatchStatsWindow.TODAY -> 24
    WatchStatsWindow.LAST_SEVEN_DAYS -> 7
    WatchStatsWindow.LAST_MONTH -> 30
}

/** 时长简述：约 X 小时 / 约 X 分钟 / 不足 1 分钟。 */
fun formatWatchStatsDuration(totalSec: Long): String {
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    return when {
        hours > 0 -> "约 $hours 小时"
        minutes > 0 -> "约 $minutes 分钟"
        totalSec > 0 -> "不足 1 分钟"
        else -> ""
    }
}

/** 「常看 UP 主」完整列表的两种排序口径。 */
enum class WatchUpSortOrder(val label: String, val shareLabel: String) {
    VIDEO_COUNT("按视频数", "视频数占比"),
    ESTIMATED_DURATION("按估算观看时长", "估算时长占比"),
}

fun sortWatchStatsUps(ups: List<WatchUpStats>, order: WatchUpSortOrder): List<WatchUpStats> = ups.sortedWith(
    when (order) {
        WatchUpSortOrder.VIDEO_COUNT ->
            compareByDescending<WatchUpStats> { it.watchCount }.thenByDescending { it.totalDurationSec }
        WatchUpSortOrder.ESTIMATED_DURATION ->
            compareByDescending<WatchUpStats> { it.totalDurationSec }.thenByDescending { it.watchCount }
    }.thenBy { it.mid },
)

/** 分母包含当前时段全部已统计视频；没有对应总量时不生成占比。 */
fun watchUpShare(up: WatchUpStats, stats: WatchVideoStats, order: WatchUpSortOrder): Float? = when (order) {
    WatchUpSortOrder.VIDEO_COUNT ->
        if (stats.videoCount > 0) up.watchCount.toFloat() / stats.videoCount else null
    WatchUpSortOrder.ESTIMATED_DURATION ->
        if (stats.totalDurationSec > 0L) up.totalDurationSec.toFloat() / stats.totalDurationSec else null
}

/**
 * 「往日拾遗」挑选：优先同月同日且至少 1 年前的记录；
 * 否则从 14 天前看完（或观看超 60%）的条目中按当日日期稳定挑 1 条，避免每次刷新乱跳。
 */
fun pickWatchMemory(
    items: List<WatchStatsEntry>,
    nowMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): WatchMemoryPick? {
    if (items.isEmpty()) return null
    val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    val playable = items.filter { it.bvid.isNotBlank() && it.viewAtSec > 0L && it.isVideoBusiness() }
    if (playable.isEmpty()) return null

    val onThisDay = playable
        .mapNotNull { item ->
            val date = Instant.ofEpochSecond(item.viewAtSec).atZone(zone).toLocalDate()
            val yearsAgo = today.year - date.year
            if (yearsAgo >= 1 && date.month == today.month && date.dayOfMonth == today.dayOfMonth) {
                yearsAgo to item
            } else null
        }
        .sortedWith(compareByDescending<Pair<Int, WatchStatsEntry>> { it.second.progress == -1 }.thenBy { it.first })
        .firstOrNull()
    if (onThisDay != null) {
        val (yearsAgo, item) = onThisDay
        return item.toWatchMemoryPick(
            kind = WatchMemoryKind.ON_THIS_DAY,
            badgeText = "${yearsAgo} 年前的今天",
            subtitle = if (item.progress == -1) "那年今天完整看完了这部视频" else "那年今天曾点开过这部视频",
        )
    }

    val rewatchPool = playable.mapNotNull { item ->
        val date = Instant.ofEpochSecond(item.viewAtSec).atZone(zone).toLocalDate()
        val daysAgo = ChronoUnit.DAYS.between(date, today)
        val completedOrDeep = item.progress == -1 ||
            (item.duration > 0 && item.progress.toFloat() / item.duration.toFloat() >= 0.6f)
        if (daysAgo >= 14L && completedOrDeep) daysAgo to item else null
    }
    if (rewatchPool.isEmpty()) return null
    val stableIndex = ((today.toEpochDay() % rewatchPool.size) + rewatchPool.size).toInt() % rewatchPool.size
    val (daysAgo, picked) = rewatchPool[stableIndex]
    val timeHint = if (daysAgo >= 365L) {
        "${daysAgo / 365L} 年多前完整看过"
    } else if (daysAgo >= 30L) {
        "${daysAgo / 30L} 个月前完整看过"
    } else {
        "$daysAgo 天前完整看过"
    }
    return picked.toWatchMemoryPick(
        kind = WatchMemoryKind.REWATCH_GEM,
        badgeText = "往日重温",
        subtitle = timeHint,
    )
}

private fun WatchStatsEntry.toWatchMemoryPick(
    kind: WatchMemoryKind,
    badgeText: String,
    subtitle: String,
): WatchMemoryPick {
    val rawCover = cover.ifBlank { covers.firstOrNull().orEmpty() }
    val normalizedCover = when {
        rawCover.startsWith("//") -> "https:$rawCover"
        rawCover.startsWith("http://") -> rawCover.replaceFirst("http://", "https://")
        else -> rawCover
    }
    return WatchMemoryPick(
        kind = kind,
        badgeText = badgeText,
        subtitle = subtitle,
        bvid = bvid,
        cid = cid,
        title = title.ifBlank { "未命名视频" },
        coverUrl = normalizedCover,
        upName = authorName,
        durationSec = duration.coerceAtLeast(0),
        viewAtSec = viewAtSec,
    )
}
