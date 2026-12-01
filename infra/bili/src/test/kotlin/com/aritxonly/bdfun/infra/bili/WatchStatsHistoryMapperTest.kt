// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.infra.bili.mapper.mapWatchStatsHistoryPage
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 构造样本测试：以下 JSON 是按 /x/web-interface/history/cursor 的已知字段形状拼出的，
 * 不是真实登录响应（真实响应含账号隐私且体积大）。
 * 覆盖统计专用映射的三个关键差异：保留 blank bvid 的专栏条目、
 * 保留 UP 主 mid/face、covers 数组原样透传。
 */
class WatchStatsHistoryMapperTest {
    private val sample = """
        {"list":[
          {"title":"普通视频","cover":"http://i1.hdslb.com/bfs/archive/a.jpg","author_name":"甲","author_mid":1001,
           "author_face":"http://i2.hdslb.com/bfs/face/f1.jpg","duration":600,"progress":-1,"view_at":1795000000,
           "history":{"bvid":"BV1aaa","oid":11,"cid":22,"epid":0,"business":"archive"}},
          {"title":"专栏文章","cover":"","covers":["//i0.hdslb.com/bfs/article/c1.jpg"],"author_name":"乙","author_mid":1002,
           "author_face":"","duration":0,"progress":0,"view_at":1794999000,
           "history":{"bvid":"","oid":333,"cid":0,"epid":0,"business":"article"}},
          {"title":"图文动态","cover":"","covers":[],"author_name":"乙","author_mid":1002,
           "author_face":"","duration":0,"progress":0,"view_at":1794998000,
           "history":{"bvid":"","oid":444,"cid":0,"epid":0,"business":"opus"}},
          {"title":"番剧剧集","cover":"http://i1.hdslb.com/bfs/bangumi/b.jpg","author_name":"出品方","author_mid":0,
           "author_face":"","duration":1420,"progress":300,"view_at":1794997000,
           "history":{"bvid":"BVpgc","oid":555,"cid":666,"epid":777,"business":"pgc"}}
        ],"cursor":{"max":555,"view_at":1794997000,"business":"pgc","ps":30,"has_more":true}}
    """.trimIndent()

    @Test fun keepsArticleEntriesWithBlankBvid() {
        val page = mapWatchStatsHistoryPage(JSONObject(sample))
        assertEquals(4, page.items.size)
        val article = page.items[1]
        assertEquals("", article.bvid)
        assertEquals("article", article.business)
        assertEquals(333L, article.aid)
        // covers 数组原样透传，给拾遗卡片做封面兜底。
        assertEquals(listOf("//i0.hdslb.com/bfs/article/c1.jpg"), article.covers)
    }

    @Test fun keepsUpMidAndFaceForRanking() {
        val page = mapWatchStatsHistoryPage(JSONObject(sample))
        val first = page.items[0]
        assertEquals(1001L, first.authorMid)
        assertEquals("甲", first.authorName)
        assertTrue(first.authorFace.startsWith("https://i2.hdslb.com/bfs/face/f1.jpg"))
        assertTrue(first.authorFace.contains("@96w_96h"))
    }

    @Test fun mapsVideoFieldsAndCursor() {
        val page = mapWatchStatsHistoryPage(JSONObject(sample))
        val video = page.items[0]
        assertEquals("BV1aaa", video.bvid)
        assertEquals(11L, video.aid)
        assertEquals(22L, video.cid)
        assertEquals(-1, video.progress)
        assertEquals(600, video.duration)
        assertEquals(1795000000L, video.viewAtSec)
        val pgc = page.items[3]
        assertEquals(777L, pgc.epid)
        assertEquals("pgc", pgc.business)
        assertEquals(555L, page.cursorMax)
        assertEquals(1794997000L, page.cursorViewAt)
        assertTrue(page.hasMore)
    }

    @Test fun pageWithoutCursorFallsBackToLastEntry() {
        val bare = """{"list":[{"title":"x","history":{"bvid":"BVx","oid":1,"cid":1,"business":"archive"},"view_at":42}]}"""
        val page = mapWatchStatsHistoryPage(JSONObject(bare))
        assertEquals(0L, page.cursorMax)
        assertEquals(42L, page.cursorViewAt)
    }
}
