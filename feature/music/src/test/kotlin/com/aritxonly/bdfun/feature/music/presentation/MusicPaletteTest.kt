// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicPaletteTest {

    @Test fun nullSeedFallsBackToDefault() {
        assertEquals(MusicPalette.Default, musicPaletteFromSeed(null))
    }

    @Test fun nearBlackFallsBackToDefault() {
        assertEquals(MusicPalette.Default, musicPaletteFromSeed(0xFF010203.toInt()))
    }

    @Test fun nearWhiteFallsBackToDefault() {
        assertEquals(MusicPalette.Default, musicPaletteFromSeed(0xFFFFFFFE.toInt()))
    }

    @Test fun coloredSeedProducesDarkerStops() {
        val palette = musicPaletteFromSeed(0xFF3F7BD8.toInt())
        val top = palette.top.luminance()
        val middle = palette.middle.luminance()
        val bottom = palette.bottom.luminance()
        assertTrue("顶部应比中间亮", top > middle)
        assertTrue("中间应比底部亮", middle > bottom)
        // 顶部亮度受上限保护，保证白字可读。
        assertTrue("顶部过亮会糊白字", top <= 0.43f)
    }

    @Test fun grayscalePixelsDoNotWin() {
        // 一半纯白、一半饱和蓝：主色必须是蓝，而不是被白色盖过。
        val pixels = IntArray(200) { index ->
            if (index % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF1E6FFF.toInt()
        }
        val dominant = dominantMusicColor(pixels)
        assertTrue(dominant != null)
        val blue = (dominant!! shr 0) and 0xFF
        val red = (dominant shr 16) and 0xFF
        assertTrue("应取到蓝色而不是白色", blue > red)
    }

    @Test fun emptyPixelsReturnNull() {
        assertNull(dominantMusicColor(IntArray(0)))
    }

    @Test fun paletteDiffersUsesBlueChannelThreshold() {
        val a = musicPaletteFromSeed(0xFF102030.toInt())
        val b = musicPaletteFromSeed(0xFF102035.toInt())
        // 蓝色只差 5，不该判为不同（避免切歌时背景抖动）。
        assertFalse(musicPaletteDiffers(a, b))
    }
}