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

    // [本地新增] 动态 archive 角标：服务端 badge.text 全量透传（对齐 BiliPai）。
    @Test
    fun archiveBadgePassesThroughAnyServerText() {
        assertEquals("合作视频", archiveCardBadge("合作视频", false, true, true)?.text)
        assertEquals("直播回放", archiveCardBadge("直播回放", false, true, true)?.text)
        assertEquals("付费", archiveCardBadge("付费", false, true, true)?.text)
    }

    @Test
    fun archiveBadgeSkipsBlankAndDefaultText() {
        assertEquals(null, archiveCardBadge("", false, true, true))
        assertEquals(null, archiveCardBadge("投稿视频", false, true, true))
    }

    @Test
    fun archiveBadgeChargeTextGatedByChargeSwitch() {
        // 充电类文案由充电开关控制，关闭时不出。
        assertEquals(null, archiveCardBadge("充电专属", true, showServerBadge = true, showCharge = false))
        assertEquals("充电专属", archiveCardBadge("充电专属", true, true, true)?.text)
    }

    @Test
    fun archiveBadgeFallsBackToChargeWhenNoServerText() {
        assertEquals(ArchiveBadge("充电专属", true), archiveCardBadge("", isCharge = true, true, true))
        assertEquals(null, archiveCardBadge("", isCharge = false, true, true))
    }

    @Test
    fun archiveBadgeServerTextHiddenWhenServerSwitchOff() {
        assertEquals(null, archiveCardBadge("合作视频", false, showServerBadge = false, showCharge = true))
    }

    // [本地新增] 付费/互动/竖屏（对齐 BiliPai VideoStatusBadges）。
    @Test
    fun chargeTakesPriorityOverPaid() {
        val kinds = videoCardLabels(
            isCharge = true, isCooperation = false, showCharge = true, showCooperation = true,
            isPaid = true, showExtraStatus = true,
        ).map { it.kind }
        assertEquals(listOf(VideoCardLabel.Charge), kinds)
    }

    @Test
    fun paidShownWhenNotCharge() {
        val kinds = videoCardLabels(
            isCharge = false, isCooperation = false, showCharge = true, showCooperation = true,
            isPaid = true, showExtraStatus = true,
        ).map { it.kind }
        assertEquals(listOf(VideoCardLabel.Paid), kinds)
    }

    @Test
    fun interactiveAndVerticalGatedByExtraSwitch() {
        val on = videoCardLabels(
            isCharge = false, isCooperation = false, showCharge = true, showCooperation = true,
            isInteractive = true, isVertical = true, showExtraStatus = true,
        ).map { it.kind }
        assertEquals(listOf(VideoCardLabel.Interactive, VideoCardLabel.Vertical), on)
        val off = videoCardLabels(
            isCharge = false, isCooperation = false, showCharge = true, showCooperation = true,
            isInteractive = true, isVertical = true, showExtraStatus = false,
        )
        assertEquals(emptyList<VideoCardBadge>(), off)
    }
}
