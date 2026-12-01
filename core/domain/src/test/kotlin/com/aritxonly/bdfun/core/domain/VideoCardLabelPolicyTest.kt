// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoCardLabelPolicyTest {
    private fun kinds(badges: List<VideoCardBadge>) = badges.map { it.kind }

    @Test
    fun noFlagsNoLabels() {
        assertEquals(emptyList<VideoCardBadge>(), videoCardLabels(false, false, true, true, false, true))
    }

    @Test
    fun switchesOffProduceNoLabels() {
        // 关闭开关等价于「没有这个功能」的旧路径：即使视频有对应状态也不显示。
        assertEquals(emptyList<VideoCardBadge>(), videoCardLabels(true, true, false, false, true, false))
    }

    @Test
    fun chargeOnByDefaultAndOrderIsChargeThenCooperationThenSponsor() {
        assertEquals(
            listOf(VideoCardLabel.Charge, VideoCardLabel.Cooperation, VideoCardLabel.Sponsor),
            kinds(videoCardLabels(true, true, true, true, true, true)),
        )
    }

    @Test
    fun sponsorOnlyWhenFlagAndSwitchOn() {
        assertEquals(listOf(VideoCardLabel.Sponsor), kinds(videoCardLabels(false, false, true, true, true, true)))
        assertEquals(emptyList<VideoCardBadge>(), videoCardLabels(false, false, true, true, true, false))
    }

    @Test
    fun cooperationUsesServerBadgeTextWhenPresent() {
        // 动态 archive 服务端给「合作视频」时原样显示，而不是固定文案「合作」。
        val badges = videoCardLabels(
            isCharge = false, isCooperation = true, showCharge = true, showCooperation = true,
            cooperationText = "合作视频",
        )
        assertEquals(listOf(VideoCardBadge(VideoCardLabel.Cooperation, "合作视频")), badges)
    }

    @Test
    fun cooperationFallsBackToDefaultTextWhenNoServerText() {
        val badges = videoCardLabels(
            isCharge = false, isCooperation = true, showCharge = true, showCooperation = true,
        )
        assertEquals(listOf(VideoCardBadge(VideoCardLabel.Cooperation, "合作")), badges)
    }
}
