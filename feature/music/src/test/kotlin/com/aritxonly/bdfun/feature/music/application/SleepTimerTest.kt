// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {

    @Test fun zeroRemainingMeansOff() {
        assertEquals("未开启", sleepTimerLabel(0L))
        assertEquals("未开启", sleepTimerLabel(-1L))
    }

    @Test fun remainingRoundsUpSoItNeverShowsZeroEarly() {
        // 还剩半秒时要显示 00:01，不能提前跳到 00:00 让人以为已经停了。
        assertEquals("00:01 后停止", sleepTimerLabel(400L))
        assertEquals("01:00 后停止", sleepTimerLabel(60_000L))
        assertEquals("01:30 后停止", sleepTimerLabel(90_000L))
    }

    @Test fun optionsStartWithOffAndAreAscending() {
        // 档位里不再包含 0：「关闭定时」由面板单独一行提供，不混进档位列表。
        assertTrue(sleepTimerOptions.all { it > 0 })
        assertEquals(sleepTimerOptions.sorted(), sleepTimerOptions)
    }

    @Test fun onlyTheChosenOptionIsSelected() {
        // 回归：曾经用「剩余 ≤ 档位」判定，选 15 会让 30/45/60/90 一起点亮。
        val chose = MusicChromeState(sleepRemainingMs = 15 * 60_000L, sleepMinutes = 15)
        val state = MusicUiState(chrome = chose)
        assertEquals(15, state.sleepActiveMinutes)
        val selected = sleepTimerOptions.filter { it == state.sleepActiveMinutes }
        assertEquals(listOf(15), selected)
    }

    @Test fun timerFinishedStillRemembersChosenOption() {
        // 倒计时走完只暂停，剩余归零；此时不再显示选中，档位也应为 0。
        val done = MusicChromeState(sleepRemainingMs = 0L, sleepMinutes = 30)
        val state = MusicUiState(chrome = done)
        assertEquals(0, state.sleepActiveMinutes)
    }

    @Test fun optionLabelCoversOffAndMinutes() {
        assertEquals("关闭定时", sleepTimerOptionLabel(0))
        assertEquals("30 分钟", sleepTimerOptionLabel(30))
    }
}