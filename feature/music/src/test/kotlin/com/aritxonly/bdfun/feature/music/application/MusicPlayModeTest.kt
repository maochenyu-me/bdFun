// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicPlayModeTest {

    @Test fun sequentialStopsAtEnd() {
        assertNull(nextMusicIndex(currentIndex = 2, size = 3, mode = MusicPlayMode.Sequential))
        assertEquals(1, nextMusicIndex(currentIndex = 0, size = 3, mode = MusicPlayMode.Sequential))
    }

    @Test fun listLoopWrapsAround() {
        assertEquals(0, nextMusicIndex(currentIndex = 2, size = 3, mode = MusicPlayMode.ListLoop))
        assertEquals(2, previousMusicIndex(currentIndex = 0, size = 3, mode = MusicPlayMode.ListLoop))
    }

    @Test fun singleLoopStaysOnSameTrack() {
        assertEquals(1, nextMusicIndex(currentIndex = 1, size = 3, mode = MusicPlayMode.SingleLoop))
        assertEquals(1, previousMusicIndex(currentIndex = 1, size = 3, mode = MusicPlayMode.SingleLoop))
    }

    @Test fun shuffleNeverPicksCurrentTrack() {
        val size = 5
        // 遍历随机值，确认映射永远跳过当前项。
        (0..20).forEach { step ->
            val random = step / 21f
            val next = nextMusicIndex(currentIndex = 2, size = size, mode = MusicPlayMode.Shuffle, randomValue = random)
            assertEquals(true, next != null && next != 2)
        }
    }

    @Test fun shuffleCoversEveryOtherSlot() {
        val picked = mutableSetOf<Int>()
        (0 until 100).forEach { step ->
            nextMusicIndex(currentIndex = 1, size = 4, mode = MusicPlayMode.Shuffle, randomValue = step / 100f)
                ?.let(picked::add)
        }
        // 除当前项外，三首都会被抽到。
        assertEquals(setOf(0, 2, 3), picked)
    }

    @Test fun emptyQueueHasNoNext() {
        assertNull(nextMusicIndex(currentIndex = -1, size = 0, mode = MusicPlayMode.ListLoop))
        assertNull(previousMusicIndex(currentIndex = 0, size = 0, mode = MusicPlayMode.ListLoop))
    }

    @Test fun singleTrackDoesNotStopInLoopModes() {
        assertEquals(0, nextMusicIndex(currentIndex = 0, size = 1, mode = MusicPlayMode.ListLoop))
        assertNull(nextMusicIndex(currentIndex = 0, size = 1, mode = MusicPlayMode.Sequential))
        assertNull(nextMusicIndex(currentIndex = 0, size = 1, mode = MusicPlayMode.Shuffle))
    }

    @Test fun unknownModeIdFallsBackToListLoop() {
        assertEquals(MusicPlayMode.ListLoop, MusicPlayMode.fromId(99))
        assertEquals(MusicPlayMode.Shuffle, MusicPlayMode.fromId(3))
    }

    @Test fun modeCycleGoesRound() {
        assertEquals(MusicPlayMode.ListLoop, MusicPlayMode.Sequential.next())
        assertEquals(MusicPlayMode.SingleLoop, MusicPlayMode.ListLoop.next())
        assertEquals(MusicPlayMode.Shuffle, MusicPlayMode.SingleLoop.next())
        assertEquals(MusicPlayMode.Sequential, MusicPlayMode.Shuffle.next())
    }

    /**
     * 回归：单曲循环时手按「下一首」必须真的换歌。
     *
     * 之前手动切歌与自动续播共用 [nextMusicIndex]，单曲循环下两者都返回当前项，
     * 表现就是「按下一首没反应」。单曲循环只该约束自动续播。
     */
    @Test fun manualNextWorksEvenInSingleLoop() {
        assertEquals(2, nextManualIndex(currentIndex = 1, size = 3, mode = MusicPlayMode.SingleLoop))
        assertEquals(0, nextManualIndex(currentIndex = 2, size = 3, mode = MusicPlayMode.SingleLoop))
    }

    @Test fun manualPreviousWorksEvenInSingleLoop() {
        assertEquals(0, previousManualIndex(currentIndex = 1, size = 3, mode = MusicPlayMode.SingleLoop))
        assertEquals(2, previousManualIndex(currentIndex = 0, size = 3, mode = MusicPlayMode.SingleLoop))
    }

    @Test fun autoAdvanceStillHonoursSingleLoop() {
        // 自动续播保持原语义：单曲循环不换歌。
        assertEquals(1, nextMusicIndex(currentIndex = 1, size = 3, mode = MusicPlayMode.SingleLoop))
    }

    @Test fun manualNavigationKeepsOtherModesUnchanged() {
        assertEquals(1, nextManualIndex(currentIndex = 0, size = 3, mode = MusicPlayMode.Sequential))
        assertNull(nextManualIndex(currentIndex = 2, size = 3, mode = MusicPlayMode.Sequential))
        assertEquals(0, nextManualIndex(currentIndex = 2, size = 3, mode = MusicPlayMode.ListLoop))
        assertNull(nextManualIndex(currentIndex = 0, size = 0, mode = MusicPlayMode.ListLoop))
    }

    @Test fun manualNavigationOnSingleTrackQueueDoesNothing() {
        // 只有一首时按下一首没有可切项，返回当前项（重播）而不是 null 崩溃。
        assertEquals(0, nextManualIndex(currentIndex = 0, size = 1, mode = MusicPlayMode.SingleLoop))
    }
}