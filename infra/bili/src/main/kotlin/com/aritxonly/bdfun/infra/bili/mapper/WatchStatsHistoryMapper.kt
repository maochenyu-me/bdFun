// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.model.watchstats.WatchStatsAuthor
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsEntry
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsHistoryPage
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsIdentity
import com.aritxonly.bdfun.infra.bili.biliAvatar as avatar
import com.aritxonly.bdfun.infra.bili.biliImage as image
import org.json.JSONObject

/**
 * 统计专用历史条目映射：与 [mapHistoryPage] 字段规则一致，但
 * ① 额外保留 UP 主 mid/face 与 covers 兜底（「常看 UP 主」需要）；
 * ② 不丢 bvid 为空的条目——专栏（article）的 bvid 为空、只有 oid，
 *    它们不参与播放但正是「阅读」统计的数据源；
 * ③ 直播条目保留（聚合层负责排除），避免在传输层裁数据。
 */
internal fun mapWatchStatsHistoryPage(data: JSONObject): WatchStatsHistoryPage {
    val items = data.optJSONArray("list").objects().mapNotNull { item ->
        val history = item.optJSONObject("history") ?: return@mapNotNull null
        WatchStatsEntry(
            identity = WatchStatsIdentity(
                bvid = history.s("bvid"),
                aid = history.l("oid"),
                cid = history.l("cid").coerceAtLeast(0L),
                epid = history.l("epid").coerceAtLeast(0L),
                business = history.s("business"),
            ),
            author = WatchStatsAuthor(
                mid = item.l("author_mid"),
                name = item.s("author_name"),
                face = avatar(item.s("author_face"), 96),
            ),
            title = item.s("title"),
            cover = image(item.s("cover"), 420),
            // covers 是字符串数组而不是对象数组，不能用 objects()（它只收 JSONObject）。
            covers = item.optJSONArray("covers")?.let { array ->
                (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
            } ?: emptyList(),
            viewAtSec = item.l("view_at"),
            progress = item.optInt("progress", 0),
            duration = item.optInt("duration", 0),
        )
    }
    val cursor = data.optJSONObject("cursor")
    val cursorHasMore = cursor?.optBoolean("has_more", false) == true ||
        cursor?.optInt("has_more", 0) == 1 ||
        data.optBoolean("has_more", false)
    return WatchStatsHistoryPage(
        items = items,
        cursorMax = cursor?.l("max") ?: 0L,
        cursorViewAt = cursor?.l("view_at") ?: items.lastOrNull()?.viewAtSec ?: 0L,
        hasMore = cursorHasMore || items.size >= 30,
    )
}
