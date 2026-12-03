package com.aritxonly.bdfun.infra.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.aritxonly.bdfun.core.application.reducePlaybackSnapshot
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.Tracks
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.aritxonly.bdfun.core.application.*
import kotlinx.coroutines.*
import com.aritxonly.bdfun.core.domain.playbackNetworkRetryDelay
import com.aritxonly.bdfun.core.domain.playbackRestartPositionMs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList

/** 保留原解码、音频焦点；所有传输命令只落到这一个适配器。 */
@OptIn(UnstableApi::class)
class Media3PlaybackController(
    context: Context,
    decoderMode: Int,
    private val buffering: com.aritxonly.bdfun.core.domain.buffering.BufferSession,
    private val bufferOptions: () -> Pair<String, Boolean>,
    loudnessEq: Boolean,
    diagnosticLog: ((String) -> Unit)? = null,
) : PlaybackController {
    private val receivedBytes = java.util.concurrent.atomic.AtomicLong()
    override val transferredBytes: Long get() = receivedBytes.get()
    private val transferCounter = object : androidx.media3.datasource.TransferListener {
        override fun onTransferInitializing(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
        override fun onTransferStart(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
        override fun onBytesTransferred(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean, bytesTransferred: Int) {
            if (isNetwork) receivedBytes.addAndGet(bytesTransferred.toLong())
        }
        override fun onTransferEnd(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
    }
    private val appContext = context.applicationContext
    val player: ExoPlayer = buildPlayer(appContext, decoderMode, buffering, loudnessEq, diagnosticLog)
    private val diagnostics = diagnosticLog?.let { PlaybackDiagnostics(appContext, it) }
    private val mutableState = MutableStateFlow(PlaybackSnapshot())
    override val state = mutableState.asStateFlow()
    override val currentMediaUrl: String?
        get() = lastSource?.let { it.castUrl?.takeIf(String::isNotBlank) ?: it.videoUrl }
            ?.takeIf { it.isNotBlank() }
    private val listeners = CopyOnWriteArrayList<PlaybackController.Listener>()
    private var released = false
    private var lastSource: PlaybackSource? = null
    private var sourceRevision = 0L
    private var retryCount = 0
    private val recoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val videoHandoff = Media3VideoHandoff(player)
    val videoOutputTarget = videoHandoff.target
    private var retryJob: Job? = null
    private var mediaKey: String? = null
    /** 听视频的音量：退出听视频不重置，回来还是用户调过的那一档。 */
    private var listenVolume = 1f

    /** DASH 装载/换档/回退：同包独立实现，避免本文件继续膨胀。 */
    private val dash = Media3DashPlayback(
        context = appContext,
        player = player,
        recoveryScope = recoveryScope,
        videoEnabled = { videoHandoff.primaryVideoEnabled },
        sourceRevision = { sourceRevision },
        currentSource = { lastSource },
        fallbackToProgressive = { source -> prepareSource(source, recovering = true) },
    )

    // ---- DASH 自适应源 ----
    // 状态与换档逻辑搬到了同包的 Media3DashPlayback（那个文件单独成块，
    // 本文件因此回到 400 行以内）。这里保留创建顺序相关的少量字段。
    private var dashFallbackDone = false
    private var dashWatchdogJob: Job? = null

    private val observer = object : Player.Listener {
        override fun onRenderedFirstFrame() {
            dash.markRenderedFirstFrame()
            listeners.forEach { it.onRenderedFirstFrame() }
        }
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            refresh()
            if (isPlaying) mutableState.value = mutableState.value.copy(ended = false)
            listeners.forEach { it.onPlayingChanged(isPlaying) }
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            refresh()
            listeners.forEach { it.onPhaseChanged(mutableState.value.phase) }
        }
        override fun onTracksChanged(tracks: Tracks) {
            // 轨道表刚就绪时补一次挂起的换档；换档本身不会再重建 MediaSource。
            dash.onTracksChanged()
        }
        override fun onPlayerError(error: PlaybackException) {
            buffering.invalidate()
            val failure = PlaybackFailure(error.errorCodeName, error.message)
            mutableState.value = mutableState.value.copy(error = failure)
            // 本地 MPD 的兼容性因设备而异：首帧前失败先退回渐进流，别让整页直接报错。
            val source = lastSource
            if (dash.shouldFallbackOnError()) {
                dashFallbackDone = true
                dash.beginErrorFallback()
                prepareSource(source!!.copy(dash = null), recovering = true)
                return
            }
            if (!retryNetworkFailure(failure)) listeners.forEach { it.onError(failure) }
        }
    }
    init {
        player.addListener(observer)
        diagnostics?.let(player::addAnalyticsListener)
    }

    override fun currentPositionMs(): Long = if (released) 0L else player.currentPosition

    override fun refresh(): PlaybackSnapshot {
        if (released) return mutableState.value
        diagnostics?.sample(player)
        val phase = when (player.playbackState) {
            Player.STATE_BUFFERING -> PlaybackPhase.Buffering
            Player.STATE_READY -> PlaybackPhase.Ready
            Player.STATE_ENDED -> PlaybackPhase.Ended
            else -> PlaybackPhase.Idle
        }
        val (owner, enabled) = bufferOptions()
        buffering.configure(owner, enabled)
        buffering.sample(android.os.SystemClock.elapsedRealtime(), player.isPlaying,
            phase == PlaybackPhase.Buffering, phase == PlaybackPhase.Ended)
        val videoSize = videoHandoff.videoSize
        // 值没变就不重新发布：暂停/缓冲时 refresher 仍可安全调用，但不会无意义地惊动观察者。
        val next = reducePlaybackSnapshot(mutableState.value,
            phase, player.isPlaying, player.playWhenReady, player.currentPosition,
            player.bufferedPosition, player.duration, player.playbackParameters.speed,
        ).copy(videoWidth = videoSize.width.coerceAtLeast(0), videoHeight = videoSize.height.coerceAtLeast(0))
        if (next != mutableState.value) mutableState.value = next
        return mutableState.value
    }

    override fun prepare(source: PlaybackSource) {
        if (released) return
        videoHandoff.showPrimary(source.videoTarget)
        val dashSource = source.dash
        // 同一视频/分 P 只换画质：直接改轨道选择，播放位置和音频轨都不动。
        if (dashSource != null && dash.canSwitchInPlace(source)) {
            if (dash.selectQuality(dashSource.videoQualityId, mediaKey)) {
                lastSource = source
                refresh()
                return
            }
        }
        prepareSource(source, recovering = false)
    }

    override fun selectVideoQuality(qualityId: Int): Boolean = dash.selectQuality(qualityId, mediaKey)

    private fun prepareSource(source: PlaybackSource, recovering: Boolean) {
        if (released) return
        if (recovering) videoHandoff.showPrimary(source.videoTarget)
        if (!recovering) {
            sourceRevision++
            retryJob?.cancel()
            retryCount = 0
            dashFallbackDone = false
        }
        lastSource = source
        val continued = continuePlaybackSource(mediaKey, source, refresh())
        buffering.begin(source.mediaKey ?: source.videoUrl)
        val data = dataSource(source)
        val dashSource = source.dash
        // [合并] 本地的 DASH 拆到了 Media3DashPlayback（原文件超 400 行门槛）：
        // MPD 落盘、档位约束、首帧看门狗都在那里。听视频不换源：由 videoHandoff 关掉视频轨
        // （setVideoEnabled），所以这里不需要"只挂音轨"的渐进流分支，DASH 音频照常解码。
        val media = (dashSource?.let { dash.createMediaSource(it, data) })
            ?: createProgressiveMediaSource(source, data)
        mutableState.value = mutableState.value.copy(error = null)
        // 起始位置随媒体源一次提交，避免 prepare 后再 seek 短暂发布零进度。
        mediaKey = continued.mediaKey
        dash.resetFrameFlag()
        if (dashSource != null && media is DashMediaSource) {
            dash.attach(dashSource, continued.mediaKey)
        } else {
            dash.clear()
        }
        player.setMediaSource(media, continued.resumePositionMs.coerceAtLeast(0))
        player.prepare()
        player.playWhenReady = continued.autoPlay
        // 与 BiliPai 一致：显式给 pitch=1.0，避免某些设备 Sonic 组合把音高带偏。
        player.playbackParameters = PlaybackParameters(continued.speed.coerceAtLeast(0.1f), 1f)
        refresh()
    }

    private fun dataSource(source: PlaybackSource): androidx.media3.datasource.DataSource.Factory {
        val http = DefaultHttpDataSource.Factory()
            .setTransferListener(transferCounter)
            .setConnectTimeoutMs(15_000).setReadTimeoutMs(30_000)
            .setUserAgent(source.userAgent).setDefaultRequestProperties(source.headers)
        return PlaybackReplayCache.wrap(appContext, DefaultDataSource.Factory(appContext, http))
    }

    fun attachVideoOutput(output: Media3VideoHandoffOutput) {
        if (!released) videoHandoff.attach(output)
    }

    fun detachVideoOutput(output: Media3VideoHandoffOutput) = videoHandoff.detach(output)

    fun setVideoEnabled(enabled: Boolean) {
        if (!released) videoHandoff.setEnabled(enabled)
    }

    private fun createProgressiveMediaSource(source: PlaybackSource, data: androidx.media3.datasource.DataSource.Factory): MediaSource {
        val video: MediaSource = ProgressiveMediaSource.Factory(data).createMediaSource(MediaItem.fromUri(source.videoUrl))
        val audioUrl = source.audioUrl
        return if (audioUrl.isNullOrBlank()) video else MergingMediaSource(video,
            ProgressiveMediaSource.Factory(data).createMediaSource(MediaItem.fromUri(audioUrl)))
    }


    private fun retryNetworkFailure(failure: PlaybackFailure): Boolean {
        if (released || lastSource == null) return false
        val waitMs = playbackNetworkRetryDelay(failure.code, retryCount) ?: return false
        val revision = sourceRevision
        retryCount++
        retryJob?.cancel()
        retryJob = recoveryScope.launch {
            delay(waitMs)
            if (released || revision != sourceRevision) return@launch
            val current = refresh()
            val source = lastSource ?: return@launch
            if (retryCount <= 1) {
                // 第一次重试只在同一媒体源内恢复：已经缓冲的片段和解码器都留着，
                // 网络抖一下不用整条重搭，恢复更快。
                player.seekTo(current.positionMs)
                player.playWhenReady = current.playWhenReady
                player.prepare()
                refresh()
            } else {
                // 再不行才换一次新地址重搭（和原来一致）。
                prepareSource(source.copy(resumePositionMs = current.positionMs,
                    autoPlay = current.playWhenReady, speed = current.speed), recovering = true)
            }
        }
        return true
    }
    override fun play() {
        if (released) return
        // ExoPlayer 停在 Ended 时 playWhenReady 仍是 true，单发 play() 是空操作：
        // 必须先回到起点，用户点播放才真的能重看（拖进度条能重播就是这个原因）。
        playbackRestartPositionMs(player.playbackState == Player.STATE_ENDED)?.let {
            player.seekTo(it)
            // seek 之后到 Ready 之间 phase 仍是 Ended，「播放完成」会多挂一会儿，这里直接收掉。
            mutableState.value = mutableState.value.copy(ended = false)
        }
        player.play()
        refresh()
    }
    override fun pause() { if (!released) { player.pause(); refresh() } }
    override fun seekTo(positionMs: Long) {
        if (!released) {
            player.seekTo(positionMs)
            refresh()
        }
    }
    override fun seekToAndPlay(positionMs: Long) {
        if (released) return
        val target = positionMs.coerceAtLeast(0L)
        // 先 seek 再 play：seek 让 ExoPlayer 离开 Ended，play() 里的「回到起点重看」分支就不会命中；
        // 结束后每次点击时间点都被拉回 0 的问题也一起没了。
        player.seekTo(target)
        mutableState.value = mutableState.value.copy(ended = false)
        player.playWhenReady = true
        player.play()
        refresh()
    }
    override fun setSpeed(speed: Float) {
        if (!released) {
            player.playbackParameters = PlaybackParameters(speed.coerceAtLeast(0.1f), 1f)
            refresh()
        }
    }

    override val volume: Float get() = listenVolume
    override fun setVolume(volume: Float) {
        listenVolume = volume.coerceIn(0f, 1f)
        if (!released) player.volume = listenVolume
    }
    override fun acknowledgeEnd() { mutableState.value = mutableState.value.copy(ended = false) }
    override fun addListener(listener: PlaybackController.Listener) { listeners.addIfAbsent(listener) }
    override fun removeListener(listener: PlaybackController.Listener) { listeners.remove(listener) }
    override fun release() {
        // 后台退出入口可能从清理执行器调用，Media3 仍须在 applicationLooper 释放。
        if (android.os.Looper.myLooper() != player.applicationLooper) {
            android.os.Handler(player.applicationLooper).post { release() }
            return
        }
        if (released) return
        refresh()
        buffering.finish()
        released = true
        sourceRevision++
        recoveryScope.cancel()
        player.removeListener(observer)
        listeners.clear()
        player.release()
        dash.clear()
        mutableState.value = mutableState.value.copy(playing = false, playWhenReady = false, phase = PlaybackPhase.Idle)
    }
}

