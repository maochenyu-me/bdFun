// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CooperationBadgeTest {
    @Test
    fun isCooperationBooleanTrue() {
        assertTrue(JSONObject("""{"is_cooperation":true}""").hasCooperationBadge())
    }

    @Test
    fun isCooperationIntOne() {
        assertTrue(JSONObject("""{"is_cooperation":1}""").hasCooperationBadge())
    }

    @Test
    fun unionVideoAndRightsVariants() {
        assertTrue(JSONObject("""{"is_union_video":1}""").hasCooperationBadge())
        assertTrue(JSONObject("""{"rights":{"is_cooperation":1}}""").hasCooperationBadge())
    }

    @Test
    fun missingOrZeroIsNotCooperation() {
        assertFalse(JSONObject("""{}""").hasCooperationBadge())
        assertFalse(JSONObject("""{"is_cooperation":0,"is_union_video":0,"rights":{"is_cooperation":0}}""").hasCooperationBadge())
    }

    @Test
    fun dynamicArchiveBadgeTextIsCooperation() {
        // 动态 archive 没有布尔字段，合作信息只在 badge.text（如「合作视频」）里。
        assertTrue(JSONObject("""{"badge":{"text":"合作视频"}}""").hasCooperationBadge())
        assertTrue(JSONObject("""{"badge":{"text":"联合投稿"}}""").hasCooperationBadge())
        // 默认文案「投稿视频」不算合作。
        assertFalse(JSONObject("""{"badge":{"text":"投稿视频"}}""").hasCooperationBadge())
    }
}
