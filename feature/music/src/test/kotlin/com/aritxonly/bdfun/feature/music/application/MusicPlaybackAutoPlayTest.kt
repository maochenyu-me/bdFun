// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.model.video.PlayInfo
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoDetailCounts
import com.aritxonly.bdfun.core.model.video.VideoDetailInfo
import com.aritxonly.bdfun.core.model.video.VideoDetailOwner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 「听视频打开时自动播放」必须真的落到播放源上。
 *
 * 回归背景：`musicPlaybackSource` 原来把 `autoPlay` 写死成 `true`，而
 * `Media3MusicPlayerController.prepare()` 会把它直接赋给 `player.playWhenReady`，
 * 于是设置项关掉也照样一进页面就出声，只有 `if (readAutoPlay()) controller.play()`
 * 那一行看起来像在遵守设置——实际早就开始播了。
 */
class MusicPlaybackAutoPlayTest {

    private fun detail() = VideoDetail(
        bvid = "BV1xx",
        aid = 42L,
        title = "影流之主",
        cover = "",
        desc = "",
        owner = VideoDetailOwner(ownerName = "", ownerFace = "", ownerMid = 7L, ownerSign = ""),
        counts = VideoDetailCounts(play = 0, danmaku = 0, like = 0, coin = 0, favorite = 0, share = 0, reply = 0),
        info = VideoDetailInfo(pubdate = 0L, duration = 208, cid = 99L, tname = "", pages = emptyList()),
    )

    private fun playInfo(audioUrl: String? = "http://a/1.m4s") = PlayInfo(
        qualities = emptyList(),
        audioUrl = audioUrl,
        fallbackUrl = null,
        durationMs = 0L,
        acceptQuality = emptyList(),
    )

    /** 设置关闭：播放源必须带 autoPlay=false，prepare() 才不会自己开播。 */
    @Test fun autoPlayDisabledReachesPlaybackSource() {
        val source = musicPlaybackSource(detail(), playInfo(), cid = 99L, autoPlay = false)!!
        assertFalse(source.autoPlay)
    }

    /** 设置开启：保持原来的「一进来就播」。 */
    @Test fun autoPlayEnabledReachesPlaybackSource() {
        val source = musicPlaybackSource(detail(), playInfo(), cid = 99L, autoPlay = true)!!
        assertTrue(source.autoPlay)
    }

    /** 不传时维持旧默认值 true，避免其它调用点行为被悄悄改掉。 */
    @Test fun defaultRemainsAutoPlay() {
        val source = musicPlaybackSource(detail(), playInfo(), cid = 99L)!!
        assertTrue(source.autoPlay)
    }

    /** 没有可用音轨时依旧返回 null（音乐页不做「抽音频」）。 */
    @Test fun missingAudioStillReturnsNull() {
        assertNull(musicPlaybackSource(detail(), playInfo(audioUrl = null), cid = 99L, autoPlay = false))
    }
}