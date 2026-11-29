// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.music

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.feature.music.application.MusicDependencies
import com.aritxonly.bdfun.feature.music.application.MusicPlayerStateHolder
import com.aritxonly.bdfun.feature.music.application.MusicQueue
import com.aritxonly.bdfun.feature.music.application.MusicTrack
import com.aritxonly.bdfun.presentation.music.MusicActivity.Companion.KIND_FOLDER
import com.aritxonly.bdfun.presentation.music.MusicActivity.Companion.KIND_UGAME
import com.aritxonly.bdfun.presentation.music.MusicActivity.Companion.KIND_WATCH_LATER

/**
 * 首次进入时把队列装给 StateHolder。
 *
 * 三种来源的差异全部收在这里，StateHolder 只认「一条已定位的队列」：
 * - 单曲：先播这一首，详情回来后再试着补上合集；
 * - 合集：详情里的 `episodes` 有内容就整季入队；
 * - 收藏夹 / 稍后再看：列表接口直接给整页（收藏夹放第一页，够整页顺序播放）。
 */
internal object MusicQueueLoader {

    suspend fun load(
        holder: MusicPlayerStateHolder,
        dependencies: MusicDependencies,
        bvid: String,
        cid: Long,
        title: String,
        kind: String,
        folderId: Long = 0L,
    ) {
        // 先让页面立刻有东西可播：详情里补到的长度/合集会在下面覆盖队列。
        val anchor = MusicTrack(bvid = bvid, aid = 0L, cid = cid, title = title, author = "", cover = "", durationSec = 0)
        holder.start(MusicQueue(tracks = listOf(anchor), index = 0, title = title), anchor)

        when (kind) {
            KIND_FOLDER, KIND_WATCH_LATER -> {
                val videos = loadQueueVideos(dependencies, kind, folderId)
                if (videos.isNotEmpty()) holder.start(MusicQueue.of(videos, bvid, title))
            }
            else -> {
                // 单曲与合集共用同一条补全路径：有 episodes 就是整季，没有就维持单曲。
                val detail = when (val result = dependencies.detail(bvid)) {
                    is Outcome.Failure -> return
                    is Outcome.Success -> result.value
                }
                val queue = seasonQueue(detail, bvid, title)
                if (queue != null) holder.start(queue)
            }
        }
    }

    /** 合集队列：把 `episodes` 转成可播放列表。没有合集时返回 null。 */
    private fun seasonQueue(detail: VideoDetail, bvid: String, fallbackTitle: String): MusicQueue? {
        val episodes = detail.episodes
        if (episodes.isEmpty()) return null
        val videos = episodes.map { episode ->
            VideoItem(
                bvid = episode.bvid,
                aid = episode.aid,
                title = episode.title,
                cover = episode.cover,
                ownerName = detail.ownerName,
                ownerFace = detail.ownerFace,
                ownerMid = detail.ownerMid,
                play = episode.play,
                danmaku = episode.danmaku,
                duration = episode.duration,
                pubdate = episode.pubdate,
                extras = com.aritxonly.bdfun.core.model.video.VideoItemExtras(cid = episode.cid),
            )
        }
        return MusicQueue.of(videos, bvid, detail.seasonTitle.ifBlank { fallbackTitle })
    }

    /** 收藏夹/稍后再看：按当前页取一次，够整页播放即可，不做无限翻页。 */
    private suspend fun loadQueueVideos(
        dependencies: MusicDependencies,
        kind: String,
        folderId: Long,
    ): List<VideoItem> = when (kind) {
        KIND_FOLDER -> {
            if (folderId <= 0L) return emptyList()
            when (val result = dependencies.favoriteFolderVideos(folderId, page = 1)) {
                is Outcome.Failure -> emptyList()
                is Outcome.Success -> result.value.first
            }
        }
        KIND_WATCH_LATER -> when (val result = dependencies.watchLater()) {
            is Outcome.Failure -> emptyList()
            is Outcome.Success -> result.value
        }
        else -> emptyList()
    }
}