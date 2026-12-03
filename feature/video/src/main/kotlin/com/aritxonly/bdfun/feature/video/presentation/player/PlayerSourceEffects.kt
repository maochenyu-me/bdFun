package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import com.aritxonly.bdfun.core.application.PlaybackController
import com.aritxonly.bdfun.core.application.PlaybackSource
import com.aritxonly.bdfun.core.application.PlaybackVideoOutputMode
import com.aritxonly.bdfun.core.application.PlaybackVideoTarget
import com.aritxonly.bdfun.core.application.buildPlaybackDashSource
import com.aritxonly.bdfun.core.domain.isDolbyVisionQuality
import com.aritxonly.bdfun.core.domain.resolvePlaybackSourceUrls
import com.aritxonly.bdfun.core.model.video.Quality
import com.aritxonly.bdfun.feature.video.presentation.VideoPlaybackPlatform
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first

@Composable
fun BindPlayerSource(
    playback: VideoPlaybackPlatform,
    media: VideoMediaInput,
    presentation: VideoPlayerPresentation,
    ui: VideoPlayerUiStateHolder, diagnostics: PlayerDiagnostics, autoPlay: () -> Boolean,
    progress: com.aritxonly.bdfun.core.domain.PlaybackProgressRepository, resumePlayback: () -> Boolean,
) {
    val log = diagnostics.log
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val bvid = media.bvid
    val info = media.info
    val quality = media.quality
    val autoQuality = media.autoQuality
    val resumePositionMs = presentation.resumePositionMs
    val usingFallback by ui.usingFallback
    val usingOriginal by ui.usingOriginal
    val speed by ui.speed
    val mediaKey = "$bvid:${presentation.fullscreenInfo.currentCid}"
    // 听视频不参与起播判定：它由 playback.setVideoEnabled(false) 关视频轨，播放源不动，
    // 这样进出听视频不会重建 MediaSource，也就没有黑帧与重新缓冲。
    LaunchedEffect(mediaKey, info, quality, usingFallback, usingOriginal) {
        val source = resolvePlaybackSourceUrls(quality, info, usingOriginal, usingFallback) ?: run {
            log(
                "PLAYER",
                "no-source bvid=$bvid q=${quality?.id} hasInfo=${info != null} " +
                    "qualities=${info?.qualities?.size ?: 0} " +
                    "usingOriginal=$usingOriginal usingFallback=$usingFallback",
            )
            if (info != null && info.qualities.isEmpty() && info.fallbackUrl.isNullOrBlank()) {
                diagnostics.toast("播放地址为空，已记录日志")
            }
            return@LaunchedEffect
        }
        val url = source.videoUrl
        val audioUrl = source.audioUrl
        log(
            "PLAYER",
            "source bvid=$bvid q=${quality?.id} auto=$autoQuality " +
                "usingOriginal=$usingOriginal usingFallback=$usingFallback " +
                "video=${describeMediaUrl(url)} audio=${describeMediaUrl(audioUrl)}",
        )
        val previousKey = ui.preparedMediaKey.value
        // 同一稿件同一档位不重复起播，否则每切一次横竖屏都要黑一下、缓冲一下。
        val unchanged = previousKey == mediaKey &&
            ui.preparedVideoUrl.value == url && ui.preparedAudioUrl.value == audioUrl
        if (unchanged) {
            log("PLAYER", "source-keep bvid=$bvid q=${quality?.id}")
            return@LaunchedEffect
        }
        // 具备完整 segment_base 时拼本地 MPD：之后同一视频换档只改轨道选择，
        // 不重建 MediaSource，音频解码器不会被释放（全屏升画质不断音）。
        val dash = if (usingOriginal || usingFallback) null else {
            info?.let { buildPlaybackDashSource(it, quality?.id ?: 0) }
        }
        if (resumePlayback() && previousKey != null && previousKey != mediaKey) {
            val previous = previousKey.split(":")
            val tick = playback.refresh()
            progress.save(previous[0], previous.getOrNull(1)?.toLongOrNull() ?: 0L, tick.positionMs, tick.durationMs)
        }
        val localResume = if (resumePlayback() && previousKey != mediaKey && resumePositionMs <= 0L) {
            progress.resumeFor(bvid, presentation.fullscreenInfo.currentCid)
        } else 0L
        // 进度读写也可能挂起，准备播放前再确认旧详情页是否已回到前台。
        if (!playback.refresh().playWhenReady && !lifecycle.awaitPlaybackWindow()) return@LaunchedEffect
        val target = quality?.videoTarget()
        ui.preparedMediaKey.value = mediaKey
        ui.preparedVideoUrl.value = url
        ui.preparedAudioUrl.value = audioUrl
        playback.prepare(PlaybackSource(
            videoUrl = url, audioUrl = audioUrl, mediaKey = mediaKey,
            headers = mapOf("Referer" to "https://www.bilibili.com/video/$bvid/"), userAgent = playback.userAgent,
            resumePositionMs = if (resumePositionMs > 0L) resumePositionMs else localResume, autoPlay = autoPlay(), speed = speed,
            // DASH 的音视频是分开的；投屏给电视一个文件地址，优先用能带声音的 durl。
            castUrl = info?.fallbackUrl?.takeIf { it.isNotBlank() },
            dash = dash,
            videoTarget = target,
        ))
    }

}

private suspend fun Lifecycle.awaitPlaybackWindow(): Boolean =
    currentStateFlow.first { it == Lifecycle.State.RESUMED || it == Lifecycle.State.DESTROYED } ==
        Lifecycle.State.RESUMED

internal fun Quality.videoTarget() = PlaybackVideoTarget(
    qualityId = id,
    mode = when {
        isDolbyVisionQuality(this) -> PlaybackVideoOutputMode.DolbyVision
        id == 125 || codec.contains("hdr", ignoreCase = true) ||
            codec.contains("dovi", ignoreCase = true) -> PlaybackVideoOutputMode.Hdr
        else -> PlaybackVideoOutputMode.Standard
    },
)
