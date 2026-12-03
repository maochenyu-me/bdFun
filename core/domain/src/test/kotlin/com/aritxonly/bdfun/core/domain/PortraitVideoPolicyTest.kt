package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortraitVideoPolicyTest {

    @Test fun verticalRatesArePortrait() {
        assertTrue(isPortraitVideo(1080, 1920))
        assertTrue(isPortraitVideo(720, 1280))
        assertTrue(isPortraitVideo(1080, 1440))
        assertTrue(isPortraitVideo(1440, 1080 + 1080))
    }

    @Test fun horizontalAndSquareVideosAreNotPortrait() {
        assertFalse(isPortraitVideo(1920, 1080))
        assertFalse(isPortraitVideo(1080, 1080))
        // 4:5 只比方形窄一点，仍按横屏骨架播放
        assertFalse(isPortraitVideo(1000, 1200))
    }

    @Test fun unknownSizeFallsBackToLandscape() {
        assertFalse(isPortraitVideo(0, 0))
        assertFalse(isPortraitVideo(0, 1920))
        assertFalse(isPortraitVideo(1080, 0))
    }

    /**
     * 播放信息未就绪时不能判成横屏：竖屏视频会先渲染一帧横屏 chrome（系统栏 / 推荐缩略卡），
     * 等清晰度尺寸到达再切回竖屏，看起来就是「UI 闪一下又消失」。
     */
    @Test fun unknownSizeUsesKnownVerticalFlag() {
        // 尺寸未知 → 回退到列表维度标志
        assertTrue(resolvePortraitVideo(0, 0, knownVertical = true))
        assertFalse(resolvePortraitVideo(0, 0, knownVertical = false))
        assertTrue(resolvePortraitVideo(0, 1920, knownVertical = true))
        assertTrue(resolvePortraitVideo(1080, 0, knownVertical = true))
    }

    @Test fun knownSizeOverridesStaleVerticalFlag() {
        // 尺寸已知就尊重实际轨道比例，列表标志不准时也不会误判
        assertTrue(resolvePortraitVideo(1080, 1920, knownVertical = false))
        assertFalse(resolvePortraitVideo(1920, 1080, knownVertical = true))
        // 与 isPortraitVideo 判定一致：接近方形仍按横屏
        assertFalse(resolvePortraitVideo(1000, 1200, knownVertical = true))
    }

    @Test fun orientationKeepsPortraitVideoUpright() {
        assertEquals(FullscreenOrientation.SensorPortrait, fullscreenOrientation(portraitVideo = true, orientationLocked = false))
        assertEquals(FullscreenOrientation.SensorLandscape, fullscreenOrientation(portraitVideo = false, orientationLocked = false))
        assertEquals(FullscreenOrientation.Locked, fullscreenOrientation(portraitVideo = true, orientationLocked = true))
    }

    @Test fun portraitChromeNeedsPortraitWindow() {
        assertTrue(usesPortraitChrome(portraitVideo = true, windowPortrait = true))
        assertFalse(usesPortraitChrome(portraitVideo = true, windowPortrait = false))
        assertFalse(usesPortraitChrome(portraitVideo = false, windowPortrait = true))
    }

    @Test fun fullscreenRecommendationPeekAvoidsPortraitInteractionRail() {
        assertFalse(showFullscreenRecommendationPeek(portraitVideo = true, windowPortrait = true))
        assertTrue(showFullscreenRecommendationPeek(portraitVideo = true, windowPortrait = false))
        assertTrue(showFullscreenRecommendationPeek(portraitVideo = false, windowPortrait = true))
    }

    @Test fun pictureInPictureRatioFollowsVideoShape() {
        assertEquals(PlayerAspectRatio(9, 16), pictureInPictureAspectRatio(portraitVideo = true))
        assertEquals(PlayerAspectRatio(16, 9), pictureInPictureAspectRatio(portraitVideo = false))
    }
}
