// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.watchstats.WatchMemoryKind
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsEntry
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class WatchStatsPolicyTest {
    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun entry(
        business: String = "archive",
        viewAtSec: Long = 0L,
        progress: Int = 0,
        duration: Int = 0,
        authorMid: Long = 0L,
        authorName: String = "",
        bvid: String = "BV1",
        cover: String = "",
        covers: List<String> = emptyList(),
        title: String = "标题",
        cid: Long = 1L,
    ) = WatchStatsEntry(
        identity = com.aritxonly.bdfun.core.model.watchstats.WatchStatsIdentity(
            bvid = bvid, aid = 1L, cid = cid, epid = 0L, business = business,
        ),
        author = com.aritxonly.bdfun.core.model.watchstats.WatchStatsAuthor(
            mid = authorMid, name = authorName, face = "",
        ),
        title = title, cover = cover, covers = covers,
        viewAtSec = viewAtSec, progress = progress, duration = duration,
    )

    private fun msOf(dateTime: LocalDateTime): Long = dateTime.atZone(zone).toInstant().toEpochMilli()

    // ---------- 窗口起点 ----------

    @Test fun todayWindowStartsAtLocalMidnight() {
        val now = msOf(LocalDateTime.of(2026, 12, 1, 15, 30))
        val start = resolveWatchStatsWindowStart(now, WatchStatsWindow.TODAY, zone)
        assertEquals(msOf(LocalDateTime.of(2026, 12, 1, 0, 0)), start)
    }

    @Test fun sevenDayWindowIsRolling() {
        val now = msOf(LocalDateTime.of(2026, 12, 1, 15, 30))
        val start = resolveWatchStatsWindowStart(now, WatchStatsWindow.LAST_SEVEN_DAYS, zone)
        assertEquals(now - 7L * 24 * 3600 * 1000, start)
    }

    // ---------- 视频聚合 ----------

    @Test fun videoAggregationCountsOnlyVideoBusinessesInsideWindow() {
        val startMs = msOf(LocalDateTime.of(2026, 11, 24, 0, 0))
        val inSec = startMs / 1000 + 3600
        val items = listOf(
            entry(business = "archive", viewAtSec = inSec, progress = -1, duration = 600),
            entry(business = "pgc", viewAtSec = inSec, progress = 300, duration = 1400),
            entry(business = "live", viewAtSec = inSec, progress = -1, duration = 9999),
            entry(business = "article", viewAtSec = inSec),
            entry(business = "archive", viewAtSec = inSec - 90000, progress = -1, duration = 600),
        )
        val stats = aggregateWatchVideoStats(items, startMs)
        assertEquals(2, stats.videoCount)
        // -1 用完整时长，部分进度按已看计。
        assertEquals(600L + 300L, stats.totalDurationSec)
        assertEquals(1, stats.finishedCount)
        assertEquals(2, stats.watchTimestampsMs.size)
    }

    @Test fun videoAggregationClampsProgressIntoDuration() {
        val startMs = 0L
        val items = listOf(entry(viewAtSec = 100, progress = 5000, duration = 600))
        val stats = aggregateWatchVideoStats(items, startMs)
        assertEquals(600L, stats.totalDurationSec)
    }

    @Test fun topUpsGroupByMidAndSortByCountThenDuration() {
        val startMs = 0L
        val items = listOf(
            entry(viewAtSec = 100, progress = -1, duration = 600, authorMid = 1L, authorName = "甲", bvid = "BV1"),
            entry(viewAtSec = 200, progress = -1, duration = 600, authorMid = 1L, authorName = "甲", bvid = "BV2"),
            entry(viewAtSec = 300, progress = 100, duration = 3600, authorMid = 2L, authorName = "乙", bvid = "BV3"),
            entry(viewAtSec = 400, progress = -1, duration = 60, authorMid = 0L, bvid = "BV4"),
        )
        val stats = aggregateWatchVideoStats(items, startMs)
        assertEquals(2, stats.topUps.size)
        // 甲 2 次排第一；mid 为 0 的条目不参与 UP 排名。
        assertEquals(1L, stats.topUps[0].mid)
        assertEquals(2, stats.topUps[0].watchCount)
        assertEquals(1200L, stats.topUps[0].totalDurationSec)
        assertEquals(2L, stats.topUps[1].mid)
    }

    @Test fun emptyVideoWindowKeepsIncompleteFlag() {
        val stats = aggregateWatchVideoStats(emptyList(), 1000L, historyMayBeIncomplete = true)
        assertEquals(0, stats.videoCount)
        assertTrue(stats.historyMayBeIncomplete)
    }

    // ---------- 专栏聚合 ----------

    @Test fun articleAggregationIncludesArticleListAndOpus() {
        val startMs = 0L
        val items = listOf(
            entry(business = "article", viewAtSec = 100, bvid = ""),
            entry(business = "article-list", viewAtSec = 200, bvid = ""),
            entry(business = "opus", viewAtSec = 300, bvid = ""),
            entry(business = "archive", viewAtSec = 400),
        )
        val stats = aggregateWatchArticleStats(items, startMs)
        assertEquals(3, stats.readCount)
    }

    // ---------- 分桶 ----------

    @Test fun bucketsPlaceTimestampsAndDropPreStart() {
        val dayMs = 24L * 3600 * 1000
        val startMs = 1_000_000L
        val buckets = watchStatsActivityBuckets(
            listOf(startMs - 1, startMs, startMs + dayMs + 1),
            startMs, 7,
        )
        assertEquals(7, buckets.size)
        assertEquals(1, buckets[0])
        assertEquals(1, buckets[1])
        assertEquals(2, buckets.sum())
    }

    @Test fun bucketCountMatchesWindow() {
        assertEquals(24, watchStatsBucketCount(WatchStatsWindow.TODAY))
        assertEquals(7, watchStatsBucketCount(WatchStatsWindow.LAST_SEVEN_DAYS))
        assertEquals(30, watchStatsBucketCount(WatchStatsWindow.LAST_MONTH))
    }

    // ---------- 时长文案 ----------

    @Test fun durationFormatCoversHoursMinutesAndSeconds() {
        assertEquals("约 2 小时", formatWatchStatsDuration(7200))
        assertEquals("约 5 分钟", formatWatchStatsDuration(330))
        assertEquals("不足 1 分钟", formatWatchStatsDuration(30))
        assertEquals("", formatWatchStatsDuration(0))
    }

    // ---------- UP 排序与占比 ----------

    @Test fun upSortingAndShare() {
        // 甲看得次数多但时间短，乙次数少但时间长：两种排序应得出相反的第一名。
        val ups = listOf(
            com.aritxonly.bdfun.core.model.watchstats.WatchUpStats(1L, "甲", "", 3, 600),
            com.aritxonly.bdfun.core.model.watchstats.WatchUpStats(2L, "乙", "", 1, 1200),
        )
        val stats = com.aritxonly.bdfun.core.model.watchstats.WatchVideoStats(
            videoCount = 4, totalDurationSec = 1800, topUps = ups,
        )
        assertEquals(2L, sortWatchStatsUps(ups, WatchUpSortOrder.ESTIMATED_DURATION)[0].mid)
        assertEquals(1L, sortWatchStatsUps(ups, WatchUpSortOrder.VIDEO_COUNT)[0].mid)
        val share = watchUpShare(ups[1], stats, WatchUpSortOrder.ESTIMATED_DURATION)
        assertEquals(1200f / 1800f, share!!, 0.001f)
        assertEquals(0.75f, watchUpShare(ups[0], stats, WatchUpSortOrder.VIDEO_COUNT)!!, 0.001f)
    }

    // ---------- 往日拾遗 ----------

    @Test fun memoryPickPrefersOnThisDay() {
        val now = msOf(LocalDateTime.of(2026, 12, 1, 12, 0))
        val lastYear = Instant.from(LocalDateTime.of(2025, 12, 1, 10, 0).atZone(zone)).epochSecond
        val items = listOf(
            entry(viewAtSec = lastYear, progress = -1, duration = 600, bvid = "BVold"),
            entry(viewAtSec = lastYear, progress = 10, duration = 600, bvid = "BVold2", cid = 2L),
        )
        val pick = pickWatchMemory(items, now, zone)
        assertEquals(WatchMemoryKind.ON_THIS_DAY, pick?.kind)
        assertEquals("1 年前的今天", pick?.badgeText)
        // 完整看完的优先于只点开过的。
        assertEquals("BVold", pick?.bvid)
    }

    @Test fun memoryPickFallsBackToStableRewatch() {
        val now = msOf(LocalDateTime.of(2026, 12, 1, 12, 0))
        val longAgo = Instant.from(LocalDateTime.of(2026, 1, 1, 10, 0).atZone(zone)).epochSecond
        val items = listOf(
            entry(viewAtSec = longAgo, progress = -1, duration = 600, bvid = "BV1", cid = 1L),
            entry(viewAtSec = longAgo + 100, progress = -1, duration = 600, bvid = "BV2", cid = 2L),
        )
        val first = pickWatchMemory(items, now, zone)
        val second = pickWatchMemory(items, now, zone)
        assertEquals(WatchMemoryKind.REWATCH_GEM, first?.kind)
        // 同一天内选择稳定，不随调用乱跳。
        assertEquals(first?.bvid, second?.bvid)
    }

    @Test fun memoryPickSkipsBlankBvidAndNormalizesCover() {
        val now = msOf(LocalDateTime.of(2026, 12, 1, 12, 0))
        val longAgo = Instant.from(LocalDateTime.of(2026, 1, 1, 10, 0).atZone(zone)).epochSecond
        val items = listOf(
            entry(viewAtSec = longAgo, progress = -1, duration = 600, bvid = ""),
            entry(viewAtSec = longAgo, progress = -1, duration = 600, bvid = "BVok",
                cover = "", covers = listOf("//i0.hdslb.com/x.jpg"), cid = 2L),
        )
        val pick = pickWatchMemory(items, now, zone)
        assertEquals("BVok", pick?.bvid)
        assertEquals("https://i0.hdslb.com/x.jpg", pick?.coverUrl)
    }

    @Test fun memoryPickEmptyWhenNothingQualifies() {
        val now = msOf(LocalDateTime.of(2026, 12, 1, 12, 0))
        val recent = Instant.from(LocalDateTime.of(2026, 11, 30, 10, 0).atZone(zone)).epochSecond
        val items = listOf(entry(viewAtSec = recent, progress = -1, duration = 600))
        assertNull(pickWatchMemory(items, now, zone))
    }
}
