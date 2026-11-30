// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoCardLabelPolicyTest {
    @Test
    fun noFlagsNoLabels() {
        assertEquals(emptyList<VideoCardLabel>(), videoCardLabels(false, false, true, true, false, true))
    }

    @Test
    fun switchesOffProduceNoLabels() {
        // 关闭开关等价于「没有这个功能」的旧路径：即使视频有对应状态也不显示。
        assertEquals(emptyList<VideoCardLabel>(), videoCardLabels(true, true, false, false, true, false))
    }

    @Test
    fun chargeOnByDefaultAndOrderIsChargeThenCooperationThenSponsor() {
        assertEquals(
            listOf(VideoCardLabel.Charge, VideoCardLabel.Cooperation, VideoCardLabel.Sponsor),
            videoCardLabels(true, true, true, true, true, true),
        )
    }

    @Test
    fun sponsorOnlyWhenFlagAndSwitchOn() {
        assertEquals(listOf(VideoCardLabel.Sponsor), videoCardLabels(false, false, true, true, true, true))
        assertEquals(emptyList<VideoCardLabel>(), videoCardLabels(false, false, true, true, true, false))
    }
}
