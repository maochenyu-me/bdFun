// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem

/**
 * 一首可播放曲目。
 *
 * 只有音乐页需要的最小字段：列表里的 `VideoItem` 不带封面之外的播放信息，
 * 真正的播放地址要等切到这首时再查。`cid` 为 0 表示还没确定分 P（单 P 视频用它自己的 cid）。
 */
data class MusicTrack(
    val bvid: String,
    val aid: Long,
    val cid: Long,
    val title: String,
    val author: String,
    val cover: String,
    val durationSec: Int,
) {
    /** 同一视频换分 P 时封面和标题不变，用 bvid+cid 判定是不是同一首。 */
    val key: String get() = "$bvid#$cid"

    companion object {
        /** 列表项转换：`cid` 可能为 0（列表接口不总是带），播放前会补齐。 */
        fun from(video: VideoItem): MusicTrack = MusicTrack(
            bvid = video.bvid,
            aid = video.aid,
            cid = video.cid,
            title = video.title,
            author = video.ownerName,
            cover = video.cover,
            durationSec = video.duration,
        )
    }
}

/**
 * 播放队列。只做不可变的纯数据与查找，真正的播放动作在 StateHolder 里。
 *
 * [index] 是当前曲目位置；-1 表示队列还没定位（比如刚 set 完还没开播）。
 */
data class MusicQueue(
    val tracks: List<MusicTrack> = emptyList(),
    val index: Int = -1,
    val title: String = "",
) {
    val current: MusicTrack? get() = tracks.getOrNull(index)
    val isEmpty: Boolean get() = tracks.isEmpty()

    fun indexOf(track: MusicTrack): Int = tracks.indexOfFirst { it.key == track.key }

    /** 定位到某一首；队列里没有时返回 null（调用方据此拒绝切歌）。 */
    fun select(track: MusicTrack): MusicQueue? {
        val hit = indexOf(track)
        if (hit < 0) return null
        return copy(index = hit)
    }

    fun selectAt(target: Int): MusicQueue? {
        if (target !in tracks.indices) return null
        return copy(index = target)
    }

    /**
     * 用详情回填当前曲目的元信息。
     *
     * 为什么会缺：从视频页「听视频」进来时只带了 bvid/cid，标题只能是空串；
     * 单集视频又没有合集可以还原列表，界面就会一直显示「未在播放」。
     * 详情回来后把标题/作者/封面/时长补上，与播放地址同一次请求，不额外加网络。
     */
    fun enrich(detail: VideoDetail, cid: Long): MusicQueue {
        val current = current ?: return this
        val patched = current.copy(
            aid = if (current.aid > 0L) current.aid else detail.aid,
            cid = if (cid > 0L) cid else current.cid,
            title = current.title.ifBlank { detail.title },
            author = current.author.ifBlank { detail.ownerName },
            cover = current.cover.ifBlank { detail.cover },
            durationSec = if (current.durationSec > 0) current.durationSec else detail.duration,
        )
        if (patched == current) return this
        return copy(tracks = tracks.toMutableList().also { it[index] = patched })
    }

    companion object {
        fun of(videos: List<VideoItem>, anchorBvid: String, title: String = ""): MusicQueue {
            val tracks = videos.map(MusicTrack::from)
            val hit = tracks.indexOfFirst { it.bvid == anchorBvid }
            return MusicQueue(tracks = tracks, index = if (hit >= 0) hit else if (tracks.isEmpty()) -1 else 0, title = title)
        }
    }
}