// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 用真实样本 related.json（2026-11 匿名抓取）验证状态角标端到端接线。
 * 不造假数据：只断言样本里确实存在的 is_cooperation=1 与竖屏 dimension。
 */
class VideoCardFlagsSampleTest {
    private fun sample(name: String): JSONObject = javaClass.classLoader!!
        .getResourceAsStream("json/$name")!!.bufferedReader().use { JSONObject(it.readText()) }

    private fun relatedVideos() = sample("related.json")
        .getJSONArray("data")
        .let { arr -> (0 until arr.length()).map { arr.getJSONObject(it) } }

    @Test
    fun realSampleHasCooperationVideo() {
        // related.json 里确有 rights.is_cooperation == 1 的条目。
        val hasCoop = relatedVideos().any { it.hasCooperationBadge() }
        assertTrue("related.json 应含合作视频", hasCoop)
    }

    @Test
    fun realSampleHasVerticalVideo() {
        // related.json 里存在竖屏 dimension（如 1440×1956）。
        val hasVertical = relatedVideos().any { it.videoCardFlags().isVertical }
        assertTrue("related.json 应含竖屏视频", hasVertical)
    }

    @Test
    fun realSampleHasNoPaidOrInteractive() {
        // 样本里 pay/arc_pay/is_stein_gate 全为 0，所以列表流不应误报付费/互动。
        val videos = relatedVideos()
        assertFalse(videos.any { it.videoCardFlags().isPaid })
        assertFalse(videos.any { it.videoCardFlags().isInteractive })
    }
}
