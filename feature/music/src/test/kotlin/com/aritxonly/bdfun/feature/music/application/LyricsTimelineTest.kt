// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTimelineTest {

    private val sample = """
        [ti:标题]
        [ar:歌手]
        [00:01.00]第一行
        [00:03.50]第二行
        [00:06.20]第三行
    """.trimIndent()

    @Test fun parsesLrcTimestampsAndSkipsMetadata() {
        val lyrics = parseLrc(sample)
        assertEquals(3, lyrics.lines.size)
        assertEquals("第一行", lyrics.lines[0].text)
        assertEquals(1_000L, lyrics.lines[0].fromMs)
        assertEquals(3_500L, lyrics.lines[1].fromMs)
    }

    @Test fun lineEndIsNextLineStart() {
        val lyrics = parseLrc(sample)
        assertEquals(3_500L, lyrics.lines[0].toMs)
    }

    @Test fun multipleTimestampLineExpands() {
        val lyrics = parseLrc("[00:01.00][00:30.00]副歌")
        assertEquals(2, lyrics.lines.size)
        assertTrue(lyrics.lines.all { it.text == "副歌" })
    }

    @Test fun indexAtHandlesBeforeFirstLine() {
        val lyrics = parseLrc(sample)
        assertEquals(-1, lyrics.indexAt(0L))
    }

    @Test fun indexAtFindsCorrectLine() {
        val lyrics = parseLrc(sample)
        assertEquals(0, lyrics.indexAt(1_500L))
        assertEquals(1, lyrics.indexAt(4_000L))
        assertEquals(2, lyrics.indexAt(999_999L))
    }

    @Test fun offsetShiftsEverythingAndStaysSorted() {
        val lyrics = parseLrc(sample).withOffset(1_000L)
        assertEquals(2_000L, lyrics.lines[0].fromMs)
        assertEquals(4_500L, lyrics.lines[1].fromMs)
        assertEquals(7_200L, lyrics.lines[2].fromMs)
    }

    @Test fun negativeOffsetClampsToZero() {
        val lyrics = parseLrc(sample).withOffset(-5_000L)
        assertEquals(0L, lyrics.lines[0].fromMs)
        // 夹到 0 之后仍要保持升序。
        assertTrue(lyrics.lines.zipWithNext().all { (a, b) -> a.fromMs <= b.fromMs })
    }

    @Test fun offsetRoundTripRestoresOriginal() {
        val original = parseLrc(sample)
        val restored = original.withOffset(1_500L).withOffset(-1_500L)
        assertEquals(original.lines.map { it.fromMs }, restored.lines.map { it.fromMs })
    }

    @Test fun emptyAndBlankReturnEmpty() {
        assertTrue(parseLrc("").isEmpty)
        assertTrue(parseLrc("   \n\n  ").isEmpty)
        assertTrue(parseLrc("[ti:only metadata]").isEmpty)
    }

    @Test fun subtitleCuesTrimEndToNextStart() {
        val lyrics = lyricsFromSubtitleCues(
            listOf(
                LyricLine(0L, 10_000L, "A"),
                LyricLine(2_000L, 4_000L, "B"),
            ),
        )
        assertEquals(2_000L, lyrics.lines[0].toMs)
    }

    @Test fun subtitleBlankCuesDropped() {
        val lyrics = lyricsFromSubtitleCues(listOf(LyricLine(0L, 1_000L, "  "), LyricLine(1_000L, 2_000L, "有字")))
        assertEquals(1, lyrics.lines.size)
        assertEquals("有字", lyrics.lines[0].text)
    }

    @Test fun translationAttachesByOverlap() {
        // 翻译行按「时间重叠取第一条」贴在主行上；主行只有文本、
        // 结束时间由下一行开始或兜底 6 秒决定，所以要给足行间间隔。
        val main = parseLrc("[00:01.00]Hello\n[00:20.00]World")
        val translation = parseLrc("[00:01.20]你好\n[00:20.10]世界")
        val merged = main.withTranslation(translation)
        assertEquals("你好", merged.lines[0].translation)
        assertEquals("世界", merged.lines[1].translation)
    }

    @Test fun translationLeavesUnmatchedLineEmpty() {
        val main = parseLrc("[00:01.00]Hello")
        val translation = parseLrc("[00:30.00]Far away")
        assertEquals("", main.withTranslation(translation).lines[0].translation)
    }
}