// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicLayoutTest {

    @Test fun tallWindowUsesStacked() {
        val spec = resolveMusicLayout(widthDp = 400f, heightDp = 800f)
        assertEquals(MusicLayout.Stacked, spec.mode)
    }

    @Test fun wideWindowUsesSideBySide() {
        val spec = resolveMusicLayout(widthDp = 900f, heightDp = 420f)
        assertEquals(MusicLayout.SideBySide, spec.mode)
    }

    @Test fun nearSquareFoldableStaysStacked() {
        // 展开折叠屏接近方形：1.15 门槛避免它被判成左右分栏。
        val spec = resolveMusicLayout(widthDp = 700f, heightDp = 660f)
        assertEquals(MusicLayout.Stacked, spec.mode)
    }

    @Test fun coverNeverExceedsHalfWidthInSideBySide() {
        val spec = resolveMusicLayout(widthDp = 1000f, heightDp = 400f)
        assertEquals(true, spec.coverSizeDp <= 1000f * 0.42f + 0.01f)
    }

    @Test fun coverHasMinimumSize() {
        val tiny = resolveMusicLayout(widthDp = 200f, heightDp = 200f)
        assertEquals(true, tiny.coverSizeDp >= 96f)
    }

    @Test fun degenerateSizesDoNotCrash() {
        val spec = resolveMusicLayout(widthDp = 0f, heightDp = 0f)
        assertEquals(MusicLayout.Stacked, spec.mode)
    }

    @Test fun pageClampStaysInRange() {
        assertEquals(0, clampMusicPage(-5))
        assertEquals(1, clampMusicPage(99))
        assertEquals(2, musicPages.size)
    }

    @Test fun timeFormatHandlesMinutesAndHours() {
        assertEquals("00:05", formatMusicTime(5_000L))
        assertEquals("02:52", formatMusicTime(172_000L))
        assertEquals("1:00:00", formatMusicTime(3_600_000L))
        assertEquals("00:00", formatMusicTime(-100L))
    }
}