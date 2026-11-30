// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.feed.FeedItem
import com.aritxonly.bdfun.core.model.video.VideoItem

/**
 * 「是否隐藏充电专属内容」的纯判定。
 *
 * 只按接口给出的充电标记过滤，不查询用户与 UP 主的充电关系：项目里没有这样的接口，
 * 也不去猜。开关关闭时一律返回 true，调用点走与原来完全一致的路径。
 *
 * 放在 core:domain 是为了让动态 / 首页 / 搜索三处 application 层共用同一份规则，
 * 且不把设置依赖引进 infra 的 mapper。
 */

/** 视频卡片是否应该出现在列表里。 */
fun VideoItem.isVisibleWhenHidingCharge(hideChargeOnly: Boolean): Boolean = !(hideChargeOnly && isCharge)

/**
 * 动态是否应该出现在信息流里。
 *
 * 转发动态只看转发原动态（[FeedItem.orig]）的充电标记：外层只是转发动作，
 * 内层才是真正的充电专属视频，遇到这种整条隐藏，避免留下一个空壳卡片。
 */
fun FeedItem.isVisibleWhenHidingCharge(hideChargeOnly: Boolean): Boolean {
    if (!hideChargeOnly) return true
    if (isCharge) return false
    return !(orig?.isCharge ?: false)
}

/** 按开关状态过滤视频列表；关闭时原样返回，避免多余分配。 */
fun List<VideoItem>.filterHiddenCharge(hideChargeOnly: Boolean): List<VideoItem> =
    if (hideChargeOnly) filter { it.isVisibleWhenHidingCharge(true) } else this

/** 按开关状态过滤动态列表；关闭时原样返回，避免多余分配。 */
fun List<FeedItem>.filterHiddenChargeFeed(hideChargeOnly: Boolean): List<FeedItem> =
    if (hideChargeOnly) filter { it.isVisibleWhenHidingCharge(true) } else this