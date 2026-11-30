// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.application.PlaybackSource
import com.aritxonly.bdfun.core.model.video.PlayInfo
import com.aritxonly.bdfun.core.model.video.VideoDetail

/**
 * 组装音乐页的播放源。
 *
 * 与视频页的关键差异：**只给 `audioUrl`**，`videoUrl` 传音频地址占位——
 * `PlaybackSource` 的 `videoUrl` 是必填的，但音乐播放器（`Media3MusicPlayerController`）
 * 只认 `audioUrl`，不会去读 `videoUrl`，所以不会拉视频流。
 *
 * 没有 DASH 音轨时（少数老视频只有渐进流）返回 null：音乐页不做「抽音频」，
 * 那需要额外解封装，收益不值这个复杂度。
 */
fun musicPlaybackSource(
    detail: VideoDetail,
    playInfo: PlayInfo,
    cid: Long,
    userAgent: String = "",
    headers: Map<String, String> = emptyMap(),
    /**
     * 交给 `PlaybackController.prepare()` 的 `playWhenReady`。
     *
     * 必须是设置项「听视频打开时自动播放」的值：`prepare()` 读完这个字段就会
     * 直接开始拉流出声，写死 `true` 会让关闭开关完全失效（症状就是关掉了照样自动播）。
     */
    autoPlay: Boolean = true,
): PlaybackSource? {
    val audio = playInfo.audioUrl?.takeIf { it.isNotBlank() } ?: return null
    return PlaybackSource(
        videoUrl = audio,
        audioUrl = audio,
        headers = headers,
        userAgent = userAgent,
        resumePositionMs = 0L,
        autoPlay = autoPlay,
        speed = 1f,
        // 音乐页的进度与视频页分开记：同一个 cid 用不同前缀，互不覆盖。
        mediaKey = "music:${detail.bvid}:$cid",
    )
}