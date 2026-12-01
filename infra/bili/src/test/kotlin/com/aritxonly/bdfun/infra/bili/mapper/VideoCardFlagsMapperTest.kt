// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.model.video.VideoCardFlags
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoCardFlagsMapperTest {
    @Test
    fun paidFromRightsPayOrArcPay() {
        assertTrue(JSONObject("""{"rights":{"pay":1}}""").videoCardFlags().isPaid)
        assertTrue(JSONObject("""{"rights":{"arc_pay":1}}""").videoCardFlags().isPaid)
        assertFalse(JSONObject("""{"rights":{"pay":0,"arc_pay":0}}""").videoCardFlags().isPaid)
    }

    @Test
    fun interactiveFromSteinGate() {
        assertTrue(JSONObject("""{"rights":{"is_stein_gate":1}}""").videoCardFlags().isInteractive)
        assertFalse(JSONObject("""{"rights":{"is_stein_gate":0}}""").videoCardFlags().isInteractive)
    }

    @Test
    fun verticalFromDimension() {
        // related.json 真实样本里 1440×1956 这类竖屏。
        assertTrue(JSONObject("""{"dimension":{"width":1440,"height":1956}}""").videoCardFlags().isVertical)
        assertFalse(JSONObject("""{"dimension":{"width":1956,"height":1440}}""").videoCardFlags().isVertical)
    }

    @Test
    fun missingFieldsAllFalse() {
        assertEquals(VideoCardFlags(), JSONObject("""{}""").videoCardFlags())
    }
}
