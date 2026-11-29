// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsMatchingTest {

    private val query = LyricQuery(title = "你知道这三种巨鬼的区别吗", artist = "陈皮", durationSec = 182)

    private fun candidate(
        title: String,
        artist: String = "陈皮",
        durationMs: Long = 182_000L,
        id: String = "1",
    ) = LyricCandidate(
        source = "netease", sourceLabel = "网易云", remoteId = id,
        title = title, artist = artist, durationMs = durationMs,
    )

    @Test fun exactTitleOutranksFuzzyAndWrongDuration() {
        val exact = candidate("你知道这三种巨鬼的区别吗")
        val other = candidate("完全不同的歌", durationMs = 300_000L, id = "2")
        val best = bestLyricCandidate(listOf(other, exact), query)
        assertEquals(exact, best)
    }

    @Test fun durationPenaltyBreaksTie() {
        val close = candidate("你知道这三种巨鬼的区别吗", durationMs = 183_000L, id = "close")
        val far = candidate("你知道这三种巨鬼的区别吗", durationMs = 300_000L, id = "far")
        assertEquals(close, bestLyricCandidate(listOf(far, close), query))
    }

    @Test fun tiesKeepFirstCandidate() {
        val first = candidate("同名歌", id = "first")
        val second = candidate("同名歌", id = "second")
        assertEquals(first, bestLyricCandidate(listOf(first, second), query))
    }

    @Test fun emptyListGivesNull() {
        assertNull(bestLyricCandidate(emptyList(), query))
    }

    @Test fun titleNoiseIsStripped() {
        // 「【】」「()」「MV」这类噪声不该影响匹配。
        assertEquals(normalizeTitle("普通标题"), normalizeTitle("【MV】普通标题（官方）"))
    }

    @Test fun wrongArtistLosesPoints() {
        val right = candidate("你知道这三种巨鬼的区别吗", artist = "陈皮", id = "right")
        val wrong = candidate("你知道这三种巨鬼的区别吗", artist = "别人", id = "wrong")
        assertTrue(scoreCandidate(right, query) > scoreCandidate(wrong, query))
    }
}