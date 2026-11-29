// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoDetailCounts
import com.aritxonly.bdfun.core.model.video.VideoDetailInfo
import com.aritxonly.bdfun.core.model.video.VideoDetailOwner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 详情回填队列元信息。
 *
 * 回归背景：从视频页「听视频」进来只带了 bvid/cid，标题是空串，
 * 单集视频又没有合集可还原列表，界面就一直显示「未在播放」。
 */
class MusicQueueEnrichTest {

    private fun detail(title: String, owner: String, cover: String, duration: Int, aid: Long = 42L) = VideoDetail(
        bvid = "BV1xx",
        aid = aid,
        title = title,
        cover = cover,
        desc = "",
        owner = VideoDetailOwner(ownerName = owner, ownerFace = "", ownerMid = 7L, ownerSign = ""),
        counts = VideoDetailCounts(play = 0, danmaku = 0, like = 0, coin = 0, favorite = 0, share = 0, reply = 0),
        info = VideoDetailInfo(pubdate = 0L, duration = duration, cid = 99L, tname = "", pages = emptyList()),
    )

    @Test fun fillsMissingTitleAndAuthor() {
        // 入口只带 bvid/cid：标题、作者、封面、时长全空。
        val anchor = MusicTrack(bvid = "BV1xx", aid = 0L, cid = 0L, title = "", author = "", cover = "", durationSec = 0)
        val queue = MusicQueue(tracks = listOf(anchor), index = 0)

        val enriched = queue.enrich(detail("影流之主", "北极熊剩飯", "http://c/1.jpg", 208), cid = 99L)

        val current = enriched.current!!
        assertEquals("影流之主", current.title)
        assertEquals("北极熊剩飯", current.author)
        assertEquals("http://c/1.jpg", current.cover)
        assertEquals(208, current.durationSec)
        assertEquals(42L, current.aid)
        assertEquals(99L, current.cid)
    }

    @Test fun keepsExistingMetadataFromListEntry() {
        // 从收藏夹进来时列表已带标题/作者/封面：这些来自接口，比详情兜底更可靠，不能覆盖。
        val track = MusicTrack(
            bvid = "BV1xx", aid = 1L, cid = 5L, title = "列表标题",
            author = "列表作者", cover = "http://list.jpg", durationSec = 100,
        )
        val queue = MusicQueue(tracks = listOf(track), index = 0)

        val enriched = queue.enrich(detail("详情标题", "详情作者", "http://detail.jpg", 300), cid = 5L)

        val current = enriched.current!!
        assertEquals("列表标题", current.title)
        assertEquals("列表作者", current.author)
        assertEquals("http://list.jpg", current.cover)
        assertEquals(100, current.durationSec)
        // cid 已有值时不被详情覆盖。
        assertEquals(5L, current.cid)
    }

    @Test fun noChangeReturnsSameInstance() {
        // 元信息齐全时不该无意义地重建队列：否则每首都会触发一次界面重组。
        val track = MusicTrack(
            bvid = "BV1xx", aid = 1L, cid = 5L, title = "T",
            author = "A", cover = "C", durationSec = 100,
        )
        val queue = MusicQueue(tracks = listOf(track), index = 0)

        assertTrue(queue.enrich(detail("T", "A", "C", 100, aid = 1L), cid = 5L) === queue)
    }

    @Test fun emptyQueueIsUntouched() {
        val queue = MusicQueue()
        assertTrue(queue.enrich(detail("T", "A", "C", 100), cid = 1L) === queue)
    }

    @Test fun onlyCurrentTrackIsPatched() {
        val first = MusicTrack(bvid = "BV1", aid = 0L, cid = 0L, title = "", author = "", cover = "", durationSec = 0)
        val second = MusicTrack(
            bvid = "BV2", aid = 2L, cid = 8L, title = "第二首",
            author = "作者", cover = "http://2.jpg", durationSec = 50,
        )
        val queue = MusicQueue(tracks = listOf(first, second), index = 0)

        val enriched = queue.enrich(detail("第一首", "UP", "http://1.jpg", 60), cid = 3L)

        assertEquals("第一首", enriched.tracks[0].title)
        // 其它曲目原样保留。
        assertEquals(second, enriched.tracks[1])
    }
}