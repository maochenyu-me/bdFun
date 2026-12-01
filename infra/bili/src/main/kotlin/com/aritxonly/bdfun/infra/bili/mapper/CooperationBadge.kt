// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import org.json.JSONObject

/**
 * 判断接口返回的稿件是否为合作/联合投稿。
 *
 * 对齐 BiliPai `VideoItem.isCooperation`：以下任一字段命中即视为合作，
 * - `is_cooperation`（布尔 true 或整数 1）
 * - `is_union_video == 1`
 * - `rights.is_cooperation == 1`
 * - `badge.text` 含「合作」/「联合」（动态 archive 没有布尔字段，只给 badge 原文）
 *
 * B 站不同列表接口给的字段不一致，字段缺失时一律返回 false，不猜。
 * 之所以单独放在新文件而不是塞进上游的 ChargeBadge.kt，是为了上游合并时不产生冲突。
 */
internal fun JSONObject.hasCooperationBadge(): Boolean {
    if (optBoolean("is_cooperation", false)) return true
    if (optInt("is_cooperation", 0) == 1) return true
    if (optInt("is_union_video", 0) == 1) return true
    val rights = optJSONObject("rights")
    if (rights != null && rights.optInt("is_cooperation", 0) == 1) return true
    val badgeText = optJSONObject("badge")?.optString("text").orEmpty()
    if (badgeText.contains("合作") || badgeText.contains("联合")) return true
    return false
}
