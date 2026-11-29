// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
//
// 内容是从上游 `Media3PlaybackController.kt` 原样搬出的 DASH 自适应部分：
// 只做「搬迁」，不改任何判断顺序与阈值。拆分动机是那个文件已 410 行、超过
// 单文件 400 行的门槛，而 DASH 是其中自成一体的块（状态 + 换档 + 兜底计时器）。
package com.aritxonly.bdfun.infra.playback

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.source.MediaSource
import com.aritxonly.bdfun.core.application.PlaybackDashSource
import com.aritxonly.bdfun.core.application.PlaybackDashTrack
import com.aritxonly.bdfun.core.application.PlaybackSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * 本地 MPD 的装载、换档与回退。
 *
 * 所有跨对象的依赖（播放器、退避协程、当前源、重搭回调）都由 [Media3PlaybackController]
 * 注入，这里不新建任何生命周期，也不直接读设置。
 */
internal class Media3DashPlayback(
    context: Context,
    private val player: ExoPlayer,
    private val recoveryScope: CoroutineScope,
    /** 视频轨当前是否启用（听视频时关闭），用于换档时保持禁用状态。 */
    private val videoEnabled: () -> Boolean,
    /** 当前播放源的版本号：超过这个版本的看门狗任务要放弃。 */
    private val sourceRevision: () -> Long,
    private val currentSource: () -> PlaybackSource?,
    /** 回退到渐进流：由控制器实现（它才知道怎么重建 MediaSource）。 */
    private val fallbackToProgressive: (PlaybackSource) -> Unit,
) {
    private val appContext = context.applicationContext

    var mediaKey: String? = null
        private set
    var quality = 0
        private set

    private var manifestSignature: String? = null
    private var tracks: List<PlaybackDashTrack> = emptyList()
    private var pendingQuality: Int? = null
    /** 首帧前失败只回退一次，避免坏 MPD 把页面卡死。 */
    private var fallbackDone = false
    private var renderedFirstFrame = false
    private var watchdog: Job? = null

    fun hasTrack(qualityId: Int): Boolean = tracks.any { it.id == qualityId }

    /** 同一视频/分 P 只换画质：MPD 身份与档位表都没变时才允许原地换。 */
    fun canSwitchInPlace(source: PlaybackSource): Boolean {
        val dash = source.dash ?: return false
        return mediaKey != null && mediaKey == source.mediaKey &&
            manifestSignature == dash.manifest.playbackSignature()
    }

    /**
     * 把 MPD 写成 cache 文件再交给 DashMediaSource：B 站没有现成 manifest 地址，
     * 只能自己拼。文件按内容 hash 复用，同一视频旋转/切档不会重复写盘。
     */
    fun createMediaSource(dash: PlaybackDashSource, data: androidx.media3.datasource.DataSource.Factory): MediaSource? {
        val file = runCatching {
            val dir = File(appContext.cacheDir, "dash_manifests").apply { mkdirs() }
            val target = File(dir, "dash_${dash.manifest.playbackSignature()}.mpd")
            if (!target.exists() || target.length() == 0L) target.writeText(dash.manifest)
            target
        }.getOrNull() ?: return null
        return DashMediaSource.Factory(data).createMediaSource(
            MediaItem.Builder()
                .setUri(android.net.Uri.fromFile(file))
                .setMimeType(MimeTypes.APPLICATION_MPD)
                .build(),
        )
    }

    /** 新源装载完成后登记身份、约束初始分辨率并启动首帧看门狗。 */
    fun attach(dash: PlaybackDashSource, mediaKey: String?) {
        this.mediaKey = mediaKey
        manifestSignature = dash.manifest.playbackSignature()
        tracks = dash.videoTracks
        quality = dash.videoQualityId
        pendingQuality = dash.videoQualityId
        constrainInitialVideo(dash)
        armWatchdog()
    }

    /** 轨道表刚就绪时补一次挂起的换档；换档本身不会再重建 MediaSource。 */
    fun onTracksChanged() {
        pendingQuality?.let(::applyQuality)
    }

    fun markRenderedFirstFrame() {
        renderedFirstFrame = true
        watchdog?.cancel()
    }

    /** 新源装载前复位首帧标记。 */
    fun resetFrameFlag() {
        renderedFirstFrame = false
    }

    /** 失败时是否该先退回渐进流（首帧前、且这条源是 DASH、且还没回退过）。 */
    fun shouldFallbackOnError(): Boolean =
        !renderedFirstFrame && !fallbackDone && currentSource()?.dash != null

    /** 标记「已回退过」并清空 DASH 状态；调用方随后用渐进流重建源。 */
    fun beginErrorFallback() {
        fallbackDone = true
        clear()
    }

    /**
     * 选择/切换视频档位。
     *
     * 返回 true 表示已经在原位切好；false 表示调用方要按原方式重建播放源。
     */
    fun selectQuality(qualityId: Int, currentMediaKey: String?): Boolean {
        if (mediaKey == null || mediaKey != currentMediaKey) return false
        if (tracks.none { it.id == qualityId }) return false
        if (player.currentTracks.groups.isEmpty()) {
            // 轨道还没就绪：先挂起，onTracksChanged 里补上，不重建播放源。
            pendingQuality = qualityId
            quality = qualityId
            return true
        }
        return applyQuality(qualityId)
    }

    fun clear() {
        watchdog?.cancel()
        watchdog = null
        mediaKey = null
        manifestSignature = null
        tracks = emptyList()
        quality = 0
        pendingQuality = null
    }

    /** 首帧前把可选分辨率压到目标档位：否则 ExoPlayer 可能先按最高码率起播再被 override 切下来。 */
    private fun constrainInitialVideo(dash: PlaybackDashSource) {
        val track = dash.videoTracks.firstOrNull { it.id == dash.videoQualityId } ?: return
        if (track.width <= 0 || track.height <= 0) return
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(track.width, track.height)
            .apply {
                if (track.bandwidth > 0) {
                    setMaxVideoBitrate(track.bandwidth.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                }
            }
            .build()
    }

    /**
     * MPD 能出声但视频轨一直不出帧时 ExoPlayer 不会报错：首帧前超时也退回一次渐进流，
     * 宁可回到旧的换源方式，也不要让用户对着一块黑屏。
     */
    private fun armWatchdog() {
        watchdog?.cancel()
        val revision = sourceRevision()
        watchdog = recoveryScope.launch {
            delay(4_000)
            val source = currentSource() ?: return@launch
            if (renderedFirstFrame || fallbackDone) return@launch
            if (revision != sourceRevision() || source.dash == null) return@launch
            fallbackDone = true
            clear()
            fallbackToProgressive(source.copy(dash = null))
        }
    }

    /** 在当前 TrackGroup 里找到目标档位并锁定；音频组不碰。 */
    private fun applyQuality(qualityId: Int): Boolean {
        val track = tracks.firstOrNull { it.id == qualityId } ?: return false
        val group = player.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO } ?: return false
        val index = (0 until group.length).indexOfFirst { i ->
            val format = group.getTrackFormat(i)
            format.id == qualityId.toString() ||
                (format.width == track.width && format.height == track.height &&
                    (track.bandwidth <= 0 || format.bitrate.toLong() == track.bandwidth))
        }
        if (index < 0) return false
        pendingQuality = null
        quality = qualityId
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoEnabled())
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
            .build()
        return true
    }
}