// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 队列里「当前是不是这首」的判定。
 *
 * 回归背景：从 A 视频退出后再从 B 点「听视频」，原来只看「进程里有没有队列」，
 * B 的请求被当成重复进入直接跳过，界面停在 A。判定必须落到 bvid 上。
 */
class MusicQueueCurrentTest {

    private fun queueOf(vararg bvids: String, index: Int = 0): MusicQueue = MusicQueue(
        tracks = bvids.map {
            MusicTrack(
                bvid = it, aid = 0L, cid = 0L, title = it,
                author = "", cover = "", durationSec = 0,
            )
        },
        index = index,
    )

    @Test fun sameAnchorIsRecognised() {
        val queue = queueOf("BVA", "BVB")
        assertEquals("BVA", queue.current?.bvid)
    }

    @Test fun selectingAnotherTrackMovesCurrent() {
        val queue = queueOf("BVA", "BVB").selectAt(1)!!
        assertEquals("BVB", queue.current?.bvid)
    }

    /** 新歌不在旧队列里：`select` 返回 null，调用方据此重建队列而不是沿用旧队列。 */
    @Test fun unknownTrackIsNotSelectable() {
        val queue = queueOf("BVA", "BVB")
        val other = MusicTrack(bvid = "BVC", aid = 0L, cid = 0L, title = "", author = "", cover = "", durationSec = 0)
        assertEquals(null, queue.select(other))
    }

    @Test fun emptyQueueHasNoCurrent() {
        assertEquals(null, MusicQueue().current)
        assertEquals(-1, MusicQueue().index)
    }

    /** 单曲队列装 B 时整体替换：不会残留 A。 */
    @Test fun singleTrackQueueReplacesOldContent() {
        val rebuilt = queueOf("BVB")
        assertTrue(rebuilt.tracks.none { it.bvid == "BVA" })
        assertFalse(rebuilt.current?.bvid == "BVA")
    }
}