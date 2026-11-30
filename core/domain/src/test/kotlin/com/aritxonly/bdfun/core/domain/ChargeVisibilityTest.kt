// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.feed.FeedItem
import com.aritxonly.bdfun.core.model.feed.FeedAttachments
import com.aritxonly.bdfun.core.model.feed.FeedCounts
import com.aritxonly.bdfun.core.model.feed.FeedItemAuthor
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.video.VideoItemExtras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargeVisibilityTest {
    private fun video(charge: Boolean) = VideoItem(
        bvid = "BV1",
        aid = 1L,
        title = "t",
        cover = "",
        ownerName = "o",
        ownerFace = "",
        ownerMid = 1L,
        play = 0L,
        danmaku = 0L,
        duration = 0,
        pubdate = 0L,
        extras = VideoItemExtras(isCharge = charge),
    )

    private fun feed(charge: Boolean, origCharge: Boolean? = null): FeedItem = FeedItem(
        id = "1",
        author = FeedItemAuthor("a", "", 1L),
        time = "",
        text = "",
        images = emptyList(),
        video = null,
        counts = FeedCounts(0, 0, 0),
        attachments = FeedAttachments(
            isCharge = charge,
            orig = origCharge?.let { feed(it) },
        ),
    )

    @Test fun switchOffKeepsEverything() {
        assertTrue(video(true).isVisibleWhenHidingCharge(false))
        assertTrue(feed(true).isVisibleWhenHidingCharge(false))
        assertTrue(feed(false, origCharge = true).isVisibleWhenHidingCharge(false))
    }

    @Test fun switchOnHidesChargeVideo() {
        assertFalse(video(true).isVisibleWhenHidingCharge(true))
        assertTrue(video(false).isVisibleWhenHidingCharge(true))
    }

    @Test fun switchOnHidesRepostedChargeFeed() {
        assertFalse(feed(true).isVisibleWhenHidingCharge(true))
        assertFalse(feed(false, origCharge = true).isVisibleWhenHidingCharge(true))
        assertTrue(feed(false).isVisibleWhenHidingCharge(true))
    }

    @Test fun listFilterReturnsSameInstanceWhenOff() {
        val items = listOf(video(true), video(false))
        assertSame(items, items.filterHiddenCharge(false))
        assertEquals(listOf(items[1]), items.filterHiddenCharge(true))
    }
}