// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.video.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay

/**
 * 列表「恰饭」角标所需的进程级查询入口。
 *
 * 只有首页推荐 / 搜索 / 动态页会在页面根部把它设为可用（[LocalSponsorFeedBadgeStore] 与 [LocalSponsorFeedEnabled]）；
 * 收藏/历史/稍后再看/空间不设置，卡片因此不会发起查询，符合「恰饭只在这三处查」的约定。
 */
internal val LocalSponsorFeedBadgeStore = staticCompositionLocalOf<SponsorFeedBadgeStore?> { null }

/** 页面级白名单：只有首页/搜索/动态页把它设为 true，其余页面沿用默认 false，不触发 SponsorBlock 查询。 */
internal val LocalSponsorFeedEnabled = staticCompositionLocalOf { false }

/**
 * 卡片进入组合后延迟 180ms 再查 SponsorBlock（对齐 BiliPai 的阈值，避免列表滚动时逐卡打请求）。
 * 返回 true 表示该视频含 sponsor 片段，null 表示尚未返回或不该显示。
 */
@Composable
internal fun rememberSponsorFeedBadge(bvid: String, enabled: Boolean): Boolean? {
    if (!enabled || !bvid.startsWith("BV")) return null
    val store = LocalSponsorFeedBadgeStore.current ?: return null
    if (!LocalSponsorFeedEnabled.current) return null
    val result = produceState<Boolean?>(initialValue = null, bvid, store) {
        delay(SPONSOR_QUERY_DELAY_MS)
        value = if (store.badge(bvid)) true else null
    }
    return result.value
}

private const val SPONSOR_QUERY_DELAY_MS = 180L