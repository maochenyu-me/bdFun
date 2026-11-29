// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.application.PlaybackController
import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.PlayInfo
import com.aritxonly.bdfun.core.model.video.SubtitleCue
import com.aritxonly.bdfun.core.model.video.SubtitleTrack
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem

/**
 * Music 页面需要的全部外部能力。
 *
 * 全部由 `:app` 在启动时装配：模块自己不查网络、不建 Android 对象。
 * 每个方法只暴露音乐页真正用到的那一点，避免把整个 VideoRepository 拖进来。
 */
interface MusicDependencies {
    /** 取详情：标题、封面、UP、cid、分 P、合集。 */
    suspend fun detail(bvid: String): Outcome<VideoDetail>
    /** 取播放地址：只用到 `audioUrl` / 音频档位。 */
    suspend fun playInfo(detail: VideoDetail, cid: Long): Outcome<PlayInfo>
    /** 官方字幕轨列表。 */
    suspend fun subtitleTracks(detail: VideoDetail, cid: Long): Outcome<List<SubtitleTrack>>
    /** 下载某条字幕轨的句子。 */
    suspend fun subtitleCues(url: String): Outcome<List<SubtitleCue>>

    /** 收藏夹列表（用于整夹播放）。 */
    suspend fun favoriteFolderVideos(folderId: Long, page: Int): Outcome<Pair<List<VideoItem>, Boolean>>
    /** 稍后再看。 */
    suspend fun watchLater(): Outcome<List<VideoItem>>

    /** 本地 LRC 读写（按 cid 落盘）。 */
    fun readLocalLyrics(cid: Long): String?
    fun writeLocalLyrics(cid: Long, raw: String)
    /** 歌词偏移持久化。 */
    fun readLyricsOffset(cid: Long): Long
    fun writeLyricsOffset(cid: Long, offsetMs: Long)

    /** 播放模式持久化：退出页面再进来还是上次那一档。存 [MusicPlayMode] 序号。 */
    fun readPlayMode(): Int
    fun writePlayMode(id: Int)

    /** 进入页面后是否自动开始播放（设置项，见「更多 → 打开时自动播放」）。 */
    fun readAutoPlay(): Boolean
    fun writeAutoPlay(enabled: Boolean)

    /** 在线歌词：搜索候选 + 取某个候选的 LRC 原文。 */
    suspend fun searchOnlineLyrics(query: LyricQuery): Outcome<List<LyricCandidate>>
    suspend fun fetchOnlineLyrics(candidate: LyricCandidate): Outcome<String>

    /** 建一个只吃音轨的播放器。调用方负责 release 或交给后台。 */
    fun createPlayer(): PlaybackController

    /** 播放请求要用的 UA 与请求头（B 站 CDN 校验 Referer/Cookie）。 */
    val playbackUserAgent: String
    val playbackHeaders: Map<String, String>

    /** 当前是否登录：游客不允许打开收藏夹/稍后再看队列。 */
    fun isLoggedIn(): Boolean
}

/** 把 [Outcome] 的失败转成一句能显示给人看的中文。 */
fun AppError.musicMessage(): String = when (this) {
    is AppError.Network -> message.ifBlank { "网络异常" }
    AppError.LoginExpired -> "登录已失效，请重新登录"
    is AppError.RiskControl -> message.ifBlank { "请求被风控拦截" }
    is AppError.Parsing -> "数据解析失败"
    is AppError.Unknown -> message.ifBlank { "操作失败" }
}