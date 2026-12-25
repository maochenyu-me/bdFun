package com.aritxonly.bdfun.core.domain

import org.junit.Assert.*
import org.junit.Test

class BackgroundPlaybackPolicyTest {
    @Test fun invisiblePageDoesNotTriggerExitPreference() {
        // Home、锁屏、画中画被遮住均只改变可见性，页面没有 finish。
        assertFalse(shouldPauseForVideoPageExit(true, false, false))
        assertTrue(shouldPauseForVideoPageExit(true, true, false))
        assertFalse(shouldPauseForVideoPageExit(false, true, false))
        assertFalse(shouldPauseForVideoPageExit(true, true, true))
    }

    @Test fun playingOrBufferingWithPlaybackIntentNeedsService() {
        assertTrue(shouldKeepPlaybackAlive(true, true, true))
    }

    @Test fun userPauseDisabledBackgroundAndMissingSessionDoNotStartService() {
        assertFalse(shouldKeepPlaybackAlive(true, true, false))
        assertFalse(shouldKeepPlaybackAlive(false, true, true))
        assertFalse(shouldKeepPlaybackAlive(true, false, true))
    }

    @Test fun sameVideoStillPlayingInBackgroundResumesWhenReturning() {
        // 二改新增：点唱片回到后台正在播的同一视频，应延续播放（即使「进入视频自动播放」关着）。
        assertTrue(shouldResumeFromBackgroundPlayback(true, "BV1", 1L, "BV1", 0L))
        assertTrue(shouldResumeFromBackgroundPlayback(true, "BV1", 1L, "BV2", 1L))
        assertTrue(shouldResumeFromBackgroundPlayback(true, "", 1L, null, 1L))
        // 后台已暂停/播完、或点开的是另一个视频时不强制续播。
        assertFalse(shouldResumeFromBackgroundPlayback(false, "BV1", 1L, "BV1", 0L))
        assertFalse(shouldResumeFromBackgroundPlayback(true, "BV1", 1L, "BV2", 0L))
        // aid=0 不能互相匹配。
        assertFalse(shouldResumeFromBackgroundPlayback(true, null, 0L, null, 0L))
    }
}
