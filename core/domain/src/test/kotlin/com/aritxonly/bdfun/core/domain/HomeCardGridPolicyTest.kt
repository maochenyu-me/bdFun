package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeCardGridPolicyTest {
    @Test fun phonesAlwaysUseOneColumnEvenInLandscape() {
        // 直板机竖屏（1220x2656 @420dpi 约 465x1011dp）。
        assertEquals(1, homeLargeCardColumns(465f, 1011f, 465))
        // 直板机被系统强制横屏时仍是一列，不能因为窗口变宽铺多列。
        assertEquals(1, homeLargeCardColumns(1011f, 465f, 465))
    }

    @Test fun portraitTabletsStaySingleColumn() {
        // 中型平板竖屏 / 大型平板竖屏都是竖屏，用户要求都是一行。
        assertEquals(1, homeLargeCardColumns(800f, 1280f, 800))
        assertEquals(1, homeLargeCardColumns(1024f, 1366f, 1024))
    }

    @Test fun mediumTabletsUseTwoColumnsInLandscape() {
        assertEquals(2, homeLargeCardColumns(1280f, 800f, 800))
        // sw600 是中型设备的下边界。
        assertEquals(2, homeLargeCardColumns(1024f, 600f, 600))
        assertEquals(2, homeLargeCardColumns(1600f, 900f, 839))
    }

    @Test fun largeTabletsUseFourColumnsInLandscape() {
        assertEquals(4, homeLargeCardColumns(1366f, 1024f, 1024))
        // sw840 是大型设备的下边界。
        assertEquals(4, homeLargeCardColumns(1280f, 800f, 840))
        assertEquals(4, homeLargeCardColumns(2560f, 1600f, 1280))
    }
}
