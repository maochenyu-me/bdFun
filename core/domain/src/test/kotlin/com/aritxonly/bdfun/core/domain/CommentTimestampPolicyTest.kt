package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentTimestampPolicyTest {
    @Test fun collectsEveryTimestampWithUtf16Offsets() {
        val text = "前奏 0:10，正片 1:00"
        val hits = commentTimestamps(text)
        assertEquals(listOf(10_000L, 60_000L), hits.map { it.positionMs })
        assertEquals("0:10", text.substring(hits[0].start, hits[0].end))
        assertEquals("1:00", text.substring(hits[1].start, hits[1].end))
    }

    @Test fun supportsHoursAndKeepsTheWholeTokenAsOneSpan() {
        val text = "结尾 1:00:00"
        val hit = commentTimestamps(text).single()
        assertEquals(3_600_000L, hit.positionMs)
        assertEquals("1:00:00", text.substring(hit.start, hit.end))
    }

    @Test fun rejectsMinuteOverflowThatOnlyLooksLikeATime() {
        assertTrue(commentTimestamps("1:67:03").isEmpty())
        assertTrue(commentTimestamps("00:99").isEmpty())
    }

    @Test fun allowsMinutesPastFiftyNineWhenThereIsNoHourSegment() {
        assertEquals(listOf(3_720_000L), commentTimestamps("62:00").map { it.positionMs })
    }

    @Test fun durationFiltersOutTargetsPastTheEndAndUnknownDurationKeepsThem() {
        assertTrue(commentTimestamps("2:15", durationMs = 120_000L).isEmpty())
        assertEquals(listOf(135_000L), commentTimestamps("2:15", durationMs = 0L).map { it.positionMs })
    }

    @Test fun zeroStaysClickableSoItCanJumpBackToTheStart() {
        val hit = commentTimestamps("从 0:00 开始").single()
        assertEquals(0L, hit.positionMs)
        assertEquals(CommentSeekResult.Seek(0L), commentSeekTarget(0L, 120_000L))
    }

    @Test fun doesNotMatchInsideLongerNumbersOrClockStrings() {
        assertTrue(commentTimestamps("20261127 1234:56").isEmpty())
        assertTrue(commentTimestamps("1:00:00:00").isEmpty())
    }

    @Test fun seekTargetsRejectOnlyTargetsPastAKnownDuration() {
        assertEquals(CommentSeekResult.Seek(60_000L), commentSeekTarget(60_000L, 120_000L))
        assertEquals(CommentSeekResult.OutOfRange, commentSeekTarget(135_000L, 120_000L))
        assertEquals(CommentSeekResult.Seek(60_000L), commentSeekTarget(60_000L, 0L))
    }

    /** 中英文冒号都认：B 站评论里两种写法都很常见。 */
    @Test fun acceptsFullWidthColon() {
        val text = "正片 1：00"
        val hit = commentTimestamps(text).single()
        assertEquals(60_000L, hit.positionMs)
        assertEquals("1：00", text.substring(hit.start, hit.end))
    }

    /** 冒号两侧允许有空格，跳转位置仍按解析出的时间算。 */
    @Test fun acceptsSpacesAroundColon() {
        assertEquals(listOf(60_000L), commentTimestamps("1 : 00").map { it.positionMs })
        assertEquals(listOf(60_000L), commentTimestamps("1： 00").map { it.positionMs })
        assertEquals(listOf(60_000L), commentTimestamps("1 ：00").map { it.positionMs })
        val text = "从 0 : 10 开始"
        val hit = commentTimestamps(text).single()
        assertEquals("0 : 10", text.substring(hit.start, hit.end))
    }

    /** 秒可以是 1 位（`1:5` = 1 分 5 秒），也能和 2 位混在一句话里。 */
    @Test fun acceptsSingleDigitSeconds() {
        assertEquals(listOf(65_000L), commentTimestamps("1:5").map { it.positionMs })
        assertEquals(listOf(65_000L), commentTimestamps("1:05").map { it.positionMs })
        assertEquals(
            listOf(5_000L, 65_000L),
            commentTimestamps("0:5 然后 1:05").map { it.positionMs },
        )
    }

    /** 放宽写法后仍要守住上限：秒不能到 60，带小时段时分钟不能到 60。 */
    @Test fun relaxedPatternStillRejectsOverflow() {
        assertTrue(commentTimestamps("1:67").isEmpty())
        assertTrue(commentTimestamps("1:60").isEmpty())
        assertTrue(commentTimestamps("1:67:03").isEmpty())
        assertTrue(commentTimestamps("00：99").isEmpty())
    }

    /** 带小时段 + 中文冒号 + 单位数秒组合。 */
    @Test fun hoursWithFullWidthColonAndSingleDigitSecond() {
        val text = "结尾 1：00：5"
        val hit = commentTimestamps(text).single()
        assertEquals(3_605_000L, hit.positionMs)
        assertEquals("1：00：5", text.substring(hit.start, hit.end))
    }

    /** 放宽后仍不能从长数字/时间串里切出片段。 */
    @Test fun relaxedPatternStillRejectsLongerStrings() {
        assertTrue(commentTimestamps("20261127 1234:56").isEmpty())
        assertTrue(commentTimestamps("1:00:00:00").isEmpty())
        assertTrue(commentTimestamps("1234：56").isEmpty())
    }
}