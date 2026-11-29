// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.aritxonly.bdfun.core.application.PlaybackController
import com.aritxonly.bdfun.core.application.PlaybackFailure
import com.aritxonly.bdfun.core.application.PlaybackPhase
import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import com.aritxonly.bdfun.core.application.PlaybackSource
import com.aritxonly.bdfun.core.domain.buffering.BufferSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Music 听视频专用的播放器适配。
 *
 * 与 [Media3PlaybackController] 的差异（这也是为什么不复用它）：
 * - **只有音轨**：`MediaSource` 只挂音频地址，完全没有视频轨，不建 `PlayerView`、不建 Surface；
 * - 不接管视频输出、不做 DASH 自适应/切档（音乐页没有画质概念）；
 * - 状态推进自己轮询，不依赖视频页那套 refresher。
 *
 * 保留的一致点：复用 [buildPlayer] 的 renderer 工厂，所以倍速走 WSOLA、
 * 响度均衡走软件 AGC，听感和视频页相同。
 */
@OptIn(UnstableApi::class)
class Media3MusicPlayerController(
    context: Context,
    decoderMode: Int,
    buffering: BufferSession,
    loudnessEq: Boolean,
    diagnosticLog: ((String) -> Unit)? = null,
) : PlaybackController {
    private val appContext = context.applicationContext
    private val player: ExoPlayer = buildPlayer(appContext, decoderMode, buffering, loudnessEq, diagnosticLog)
        .apply { repeatMode = Player.REPEAT_MODE_OFF }
    private val mutableState = MutableStateFlow(PlaybackSnapshot())
    override val state = mutableState.asStateFlow()
    private val listeners = CopyOnWriteArrayList<PlaybackController.Listener>()
    private val tickerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ticker: Job? = null
    private var released = false
    private var lastSource: PlaybackSource? = null
    private var acknowledgedEnd = false
    private var volumeValue = 1f

    override val volume: Float get() = volumeValue
    override val currentMediaUrl: String? get() = lastSource?.audioUrl

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            listeners.forEach { it.onPlayingChanged(isPlaying) }
            refresh()
        }
        override fun onPlaybackStateChanged(playbackState: Int) { refresh() }
        override fun onPlayerError(error: PlaybackException) {
            val failure = PlaybackFailure(error.errorCodeName, error.message)
            mutableState.value = mutableState.value.copy(error = failure, phase = PlaybackPhase.Idle)
            listeners.forEach { it.onError(failure) }
        }
    }

    init {
        player.addListener(listener)
        player.volume = volumeValue
        // 进度要靠轮询：Media3 没有「每秒回调一次位置」的接口，而歌词与进度条都要秒级精度。
        ticker = tickerScope.launch {
            while (isActive) {
                refresh()
                delay(250L)
            }
        }
    }

    override fun refresh(): PlaybackSnapshot {
        if (released) return mutableState.value
        val duration = player.duration.takeIf { it > 0 } ?: 0L
        val position = player.currentPosition.coerceAtLeast(0L)
        val ended = player.playbackState == Player.STATE_ENDED
        val phase = when (player.playbackState) {
            Player.STATE_BUFFERING -> PlaybackPhase.Buffering
            Player.STATE_READY -> if (ended) PlaybackPhase.Ended else PlaybackPhase.Ready
            Player.STATE_ENDED -> PlaybackPhase.Ended
            else -> PlaybackPhase.Idle
        }
        val next = mutableState.value.copy(
            playing = player.isPlaying,
            playWhenReady = player.playWhenReady,
            phase = phase,
            ready = player.playbackState == Player.STATE_READY,
            ended = ended,
            positionMs = position,
            bufferedMs = player.bufferedPosition.coerceAtLeast(0L),
            durationMs = duration,
            speed = player.playbackParameters.speed,
        )
        if (next != mutableState.value) {
            val previousPhase = mutableState.value.phase
            mutableState.value = next
            if (next.phase != previousPhase) {
                listeners.forEach { it.onPhaseChanged(next.phase) }
            }
            if (ended && !acknowledgedEnd) {
                acknowledgedEnd = true
            }
        }
        return mutableState.value
    }

    override fun currentPositionMs(): Long = if (released) 0L else player.currentPosition.coerceAtLeast(0L)

    override fun prepare(source: PlaybackSource) {
        if (released) return
        lastSource = source
        acknowledgedEnd = false
        val audioUrl = source.audioUrl?.takeIf { it.isNotBlank() } ?: source.videoUrl
        val http = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setUserAgent(source.userAgent)
            .setDefaultRequestProperties(source.headers)
        // 兜底重试沿用与视频页一致的 30s 读超时设置，但不做 CDN 重定向。
        val data = DefaultDataSource.Factory(appContext, http)
        val media = ProgressiveMediaSource.Factory(data)
            .createMediaSource(MediaItem.fromUri(audioUrl))
        player.setMediaSource(media, source.resumePositionMs.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = source.autoPlay
        // 与视频页一致：显式 pitch=1.0，避免某些设备的 Sonic 组合把音高带偏。
        player.playbackParameters = PlaybackParameters(source.speed.coerceAtLeast(0.1f), 1f)
        refresh()
    }

    override fun play() { if (!released) player.play() }

    override fun pause() { if (!released) player.pause() }

    override fun seekTo(positionMs: Long) {
        if (released) return
        player.seekTo(positionMs.coerceAtLeast(0L))
        refresh()
    }

    override fun setSpeed(speed: Float) {
        if (released) return
        player.playbackParameters = PlaybackParameters(speed.coerceAtLeast(0.1f), 1f)
        refresh()
    }

    override fun setVolume(volume: Float) {
        volumeValue = volume.coerceIn(0f, 1f)
        if (!released) player.volume = volumeValue
    }

    override fun acknowledgeEnd() { acknowledgedEnd = true }

    override fun release() {
        if (released) return
        released = true
        ticker?.cancel(); ticker = null
        tickerScope.cancel()
        player.removeListener(listener)
        player.release()
    }

    override fun addListener(listener: PlaybackController.Listener) {
        if (listeners.none { it === listener }) listeners.add(listener)
    }

    override fun removeListener(listener: PlaybackController.Listener) {
        listeners.removeAll { it === listener }
    }
}