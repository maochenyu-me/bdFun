// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.application.PlaybackController
import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.PlayInfo
import com.aritxonly.bdfun.core.model.video.VideoDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Music 页的业务状态机。
 *
 * 与上游 `PlaybackSessionStateHolder` 完全无关：那是「视频会话」的单一所有者，
 * 这里只持有自己那条音轨的播放器，互不干扰（进页面时由页面调用一次暂停旧播放）。
 *
 * 所有异步请求前后都要核对 [generation]：切歌时旧请求晚到时不能改新曲目的状态。
 */
class MusicPlayerStateHolder(
    private val dependencies: MusicDependencies,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(MusicUiState())
    val state: StateFlow<MusicUiState> = mutableState.asStateFlow()

    private var controller: PlaybackController? = null
    private var controllerListening = false
    /** 每次切歌自增；老请求回来看见代数不一致就丢掉。 */
    private var generation = 0L
    private var loadJob: Job? = null
    private var sleepJob: Job? = null
    private var closed = false

    private companion object {
        /** 定时关闭每秒刷新一次剩余时间，界面之外没人读，频率不用更高。 */
        const val SLEEP_TICK_MS = 1_000L
    }

    /** 歌词子状态机：与播放链路拆开，主文件只管队列与传输。 */
    private val lyrics = MusicLyricsController(dependencies, scope, mutableState)

    init {
        // 播放模式跨页面持久化：用户上次选的档位在下次进页面时继续沿用。
        val saved = MusicPlayMode.fromId(dependencies.readPlayMode())
        mutableState.value = mutableState.value.copy(
            playMode = saved,
            // 「打开时自动播放」是设置项，界面要能反映当前值（面板里有同一条开关）。
            autoPlay = dependencies.readAutoPlay(),
        )
    }

    /** 当前正在播放的详情缓存：切音质、取歌词都要用它的 aid/cid。 */
    private var currentDetail: VideoDetail? = null
    private var currentPlayInfo: PlayInfo? = null

    // ---------------------------------------------------------------- 队列

    /**
     * 装入队列并开始播放。
     *
     * 单曲播放就是 `tracks` 只含一首；合集/收藏夹/稍后再看传整页。
     */
    fun start(queue: MusicQueue, anchor: MusicTrack? = queue.current) {
        if (closed) return
        val target = anchor ?: queue.current ?: return
        val selected = queue.select(target) ?: queue
        update { it.copy(queue = selected, track = trackInfoOf(selected), error = "") }
        // 进入页面 / 换视频重装队列：本来在播就继续播；否则看设置项。
        // 队列补全（合集、收藏夹）也会走这里，用 `playing` 兜住「用户已经按下播放」的情况，
        // 免得补全回来又把播放停掉。
        loadAndPlay(selected.current, autoPlay = state.value.playing || dependencies.readAutoPlay())
    }

    /** 从列表入口打开：只给列表和要播的那首。 */
    fun startFromVideos(videos: List<com.aritxonly.bdfun.core.model.video.VideoItem>, bvid: String, title: String = "") {
        val queue = MusicQueue.of(videos, bvid, title)
        start(queue)
    }

    fun playAt(target: Int) {
        val next = state.value.queue.selectAt(target) ?: return
        update { it.copy(queue = next, track = trackInfoOf(next)) }
        loadAndPlay(next.current)
    }

    fun next() {
        val current = state.value
        // 手动切歌用 manual 版本：单曲循环只约束自动续播，不该连按键一起锁死。
        val target = nextManualIndex(current.queue.index, current.queue.tracks.size, current.playMode) ?: return
        playAt(target)
    }

    fun previous() {
        val current = state.value
        val target = previousManualIndex(current.queue.index, current.queue.tracks.size, current.playMode) ?: return
        playAt(target)
    }

    fun setPlayMode(mode: MusicPlayMode) {
        update { it.copy(playMode = mode) }
        dependencies.writePlayMode(MusicPlayMode.idOf(mode))
    }

    /** 底部「播放模式」按钮：顺序 → 列表 → 单曲 → 随机 轮换一圈。 */
    fun cyclePlayMode() {
        val next = state.value.playMode.next()
        update { it.copy(playMode = next) }
        dependencies.writePlayMode(MusicPlayMode.idOf(next))
    }

    fun showQueue(visible: Boolean) = update { it.copy(chrome = it.chrome.copy(showQueue = visible, showMore = false)) }

    fun showMore(visible: Boolean) = update { it.copy(chrome = it.chrome.copy(showMore = visible, showQueue = false)) }

    // -------------------------------------------------------------- 传输

    fun toggle() {
        val controller = controller ?: return
        if (state.value.playing) controller.pause() else controller.play()
    }

    fun play() { controller?.play() }

    fun pause() { controller?.pause() }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun setSpeed(speed: Float) { controller?.setSpeed(speed) }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        controller?.setVolume(clamped)
        update { it.copy(playbackUi = it.playbackUi.copy(volume = clamped)) }
    }

    // -------------------------------------------------------------- 歌词

    fun setPage(page: MusicPage) = update { it.copy(chrome = it.chrome.copy(page = page)) }

    fun setLyricsTranslation(enabled: Boolean) = lyrics.setTranslation(enabled)

    fun shiftLyricsOffset(deltaMs: Long) = lyrics.shiftOffset(deltaMs)

    fun resetLyricsOffset() = lyrics.resetOffset()

    fun importLocalLyrics(raw: String) = lyrics.importLocal(raw)

    fun searchOnlineLyrics(keyword: String = "") = lyrics.searchOnline(keyword) { generation }

    /**
     * 定时关闭：设置倒计时并逐秒发布剩余时间，到点暂停播放。
     *
     * 只暂停不释放：用户醒来还能接着按播放。重复设置会用新值覆盖旧倒计时。
     */
    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        val safeMinutes = minutes.coerceAtLeast(0)
        val totalMs = safeMinutes * 60_000L
        if (totalMs <= 0L) {
            update { it.copy(chrome = it.chrome.copy(sleepRemainingMs = 0L, sleepMinutes = 0)) }
            return
        }
        update { it.copy(chrome = it.chrome.copy(sleepRemainingMs = totalMs, sleepMinutes = safeMinutes)) }
        sleepJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L) {
                delay(SLEEP_TICK_MS.coerceAtMost(remaining))
                remaining -= SLEEP_TICK_MS.coerceAtMost(remaining)
                update { it.copy(chrome = it.chrome.copy(sleepRemainingMs = remaining.coerceAtLeast(0L))) }
            }
            // 到点只暂停：用户醒来还能直接接着播。档位保留，界面据此显示「已结束」。
            pause()
        }
    }

    /** 取消定时关闭（面板里选「关闭定时」）。 */
    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        update { it.copy(chrome = it.chrome.copy(sleepRemainingMs = 0L, sleepMinutes = 0)) }
    }

    /** 页面层的可读错误（文件读不出来之类），和播放错误共用同一条提示位。 */
    fun showError(message: String) = update { it.copy(error = message) }

    /** 「打开时自动播放」开关：写设置并同步界面状态。 */
    fun setAutoPlay(enabled: Boolean) {
        dependencies.writeAutoPlay(enabled)
        update { it.copy(autoPlay = enabled) }
    }

    /** 当前是否有二级面板打开；返回键与侧滑手势据此决定「收面板」还是「退出页面」。 */
    fun hasOpenPanel(): Boolean = state.value.showMore || state.value.showQueue

    /** 收起当前打开的面板（优先收起最后打开的那个，语义与按返回一致）。 */
    fun dismissPanel() {
        val chrome = state.value.chrome
        update {
            when {
                chrome.showMore -> it.copy(chrome = chrome.copy(showMore = false))
                chrome.showQueue -> it.copy(chrome = chrome.copy(showQueue = false))
                else -> it
            }
        }
    }

    // -------------------------------------------------------------- 装配

    /** 进入页面前由 Activity 调用一次；重复调用不会重建播放器。 */
    fun attachController(): PlaybackController {
        controller?.let { return it }
        val created = dependencies.createPlayer()
        controller = created
        if (!controllerListening) {
            controllerListening = true
            created.addListener(object : PlaybackController.Listener {
                override fun onPlayingChanged(playing: Boolean) = update { it.copy(playbackUi = it.playbackUi.copy(playing = playing)) }
                override fun onPhaseChanged(phase: com.aritxonly.bdfun.core.application.PlaybackPhase) = Unit
                override fun onError(error: com.aritxonly.bdfun.core.application.PlaybackFailure) =
                    update { it.copy(error = error.message ?: "播放失败") }
                override fun onRenderedFirstFrame() = Unit
            })
        }
        scope.launch {
            created.state.collect { snapshot -> onSnapshot(snapshot) }
        }
        return created
    }

    fun controller(): PlaybackController? = controller

    /** Activity 真正销毁时调用；后台播放模式下由外部决定是否保留。 */
    fun release() {
        closed = true
        loadJob?.cancel()
        sleepJob?.cancel()
        lyrics.cancel()
        controller?.release()
        controller = null
    }

    // ------------------------------------------------------------ 内部

    private fun onSnapshot(snapshot: PlaybackSnapshot) {
        val wasPlaying = state.value.playing
        update { it.copy(playbackUi = it.playbackUi.copy(snapshot = snapshot, playing = snapshot.playing)) }
        // 播完自动续下一首：只在「之前在播 → 现在 ended」这一跳上触发，避免暂停也被当成结束。
        if (snapshot.ended && wasPlaying) {
            val current = state.value
            val target = nextMusicIndex(current.queue.index, current.queue.tracks.size, current.playMode)
            if (target == null) {
                update { it.copy(playbackUi = it.playbackUi.copy(playing = false)) }
            } else if (current.playMode != MusicPlayMode.SingleLoop) {
                playAt(target)
            }
        }
    }

    /**
     * 装载一首并准备播放。
     *
     * [autoPlay] 最终会被 `prepare()` 直接写进 `player.playWhenReady`，所以这个值必须
     * 由调用方按「当时的意图」决定，不能在这里读一次设置——自动续播和手动切歌都必须继续播。
     */
    private fun loadAndPlay(track: MusicTrack?, autoPlay: Boolean = true) {
        if (track == null || closed) return
        val token = ++generation
        loadJob?.cancel()
        lyrics.cancel()
        update {
            it.copy(
                playbackUi = it.playbackUi.copy(loading = true, playing = false),
                lyrics = MusicLyricsState(),
                track = trackInfoOf(it.queue),
                error = "",
            )
        }
        loadJob = scope.launch {
            try {
                val detail = when (val result = dependencies.detail(track.bvid)) {
                    is Outcome.Failure -> {
                        update { it.copy(playbackUi = it.playbackUi.copy(loading = false), error = result.error.musicMessage()) }
                        return@launch
                    }
                    is Outcome.Success -> result.value
                }
                if (token != generation) return@launch
                currentDetail = detail
                // 分 P / 合集换集时 cid 以详情为准，列表里的 cid 可能还是 0。
                val cid = track.cid.takeIf { it > 0 } ?: detail.cid
                // 标题/作者/封面可能来自「只听视频」入口（那里只带 bvid/cid），
                // 详情一到就回填，否则界面会一直停在默认的「未在播放」。
                val enriched = state.value.queue.enrich(detail, cid)
                if (enriched !== state.value.queue) {
                    update { it.copy(queue = enriched, track = trackInfoOf(enriched)) }
                }
                val playInfo = when (val result = dependencies.playInfo(detail, cid)) {
                    is Outcome.Failure -> {
                        update { it.copy(playbackUi = it.playbackUi.copy(loading = false), error = result.error.musicMessage()) }
                        return@launch
                    }
                    is Outcome.Success -> result.value
                }
                if (token != generation) return@launch
                currentPlayInfo = playInfo
                val controller = attachController()
                val source = musicPlaybackSource(
                    detail = detail,
                    playInfo = playInfo,
                    cid = cid,
                    userAgent = dependencies.playbackUserAgent,
                    headers = dependencies.playbackHeaders,
                    // 这个值会被 prepare() 直接写进 playWhenReady，写死 true 会让开关失效。
                    autoPlay = autoPlay,
                )
                if (source == null) {
                    update { it.copy(playbackUi = it.playbackUi.copy(loading = false), error = "这条视频没有可用音轨") }
                    return@launch
                }
                controller.prepare(source)
                // prepare() 已经按 source.autoPlay 设过 playWhenReady；这里不再无条件 play()。
                update { it.copy(playbackUi = it.playbackUi.copy(loading = false)) }
                lyrics.load(detail, cid) { generation }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Throwable) {
                update { it.copy(playbackUi = it.playbackUi.copy(loading = false), error = failure.message ?: "加载失败") }
            }
        }
    }

    private fun generationOf(track: MusicTrack): Long = generation

    private inline fun update(block: (MusicUiState) -> MusicUiState) {
        if (closed) return
        mutableState.update(block)
    }
}