// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import com.aritxonly.bdfun.core.application.UiState
import com.aritxonly.bdfun.core.model.video.AudioQuality

/** 歌词来源，用于界面标注「当前歌词来自哪里」。 */
enum class LyricsSource(val label: String) {
    None("无歌词"),
    Subtitle("B 站字幕"),
    Local("本地 LRC"),
    Online("在线歌词"),
}

/**
 * 曲目相关的展示信息，从当前 [MusicTrack] 投影而来。
 *
 * 单独成组是为了让 [MusicUiState] 的参数保持在审计门槛内，
 * 同时保证「标题/作者/封面」三者永远同源，不会出现半新半旧。
 */
data class MusicTrackInfo(
    val title: String = "未在播放",
    val author: String = "",
    val cover: String = "",
    /** 当前曲目在队列里的位置：-1 表示没有可播放项。 */
    val index: Int = -1,
    val count: Int = 0,
)

/** 歌词相关的全部状态：内容、来源、偏移、加载态与翻译开关。 */
data class MusicLyricsState(
    val timeline: LyricsTimeline = LyricsTimeline.Empty,
    val source: LyricsSource = LyricsSource.None,
    val offsetMs: Long = 0L,
    val loading: Boolean = false,
    val showTranslation: Boolean = true,
    /**
     * 空态的原因说明。
     *
     * 「没有字幕」「字幕接口失败」「字幕内容为空」在界面上原来都表现为
     * 「暂无歌词」，用户无法判断是该手动搜索还是网络问题，所以单独记一句。
     */
    val emptyHint: String = "",
)

/** 可选的 DASH 音轨档位；`audioId` 为 null 表示自动。 */
data class MusicAudioState(
    val qualities: List<AudioQuality> = emptyList(),
    val audioId: Int? = null,
)

/** 播放会话快照：播放态 + 进度 + 音量，界面只读这一组。 */
data class MusicPlaybackUi(
    val snapshot: PlaybackSnapshot = PlaybackSnapshot(),
    val playing: Boolean = false,
    val loading: Boolean = false,
    val volume: Float = 1f,
)

/** 面板与页面位置：这两个开关只影响展示，和播放数据无关。 */
data class MusicChromeState(
    val page: MusicPage = MusicPage.Cover,
    val showQueue: Boolean = false,
    val showMore: Boolean = false,
    /** 定时关闭剩余时间（毫秒）；0 表示没有开启。 */
    val sleepRemainingMs: Long = 0L,
    /**
     * 用户选的是哪一档（分钟）；0 表示未开启。
     *
     * 单独存一份而不是用剩余时间反推：剩余是递减的，反推只能得到「小于等于某档」，
     * 于是选了 15 之后 30/45/60 也全部命中，界面上会出现多个选中项。
     */
    val sleepMinutes: Int = 0,
)

/**
 * 音乐页的完整界面状态。
 *
 * 所有字段都不可变；播放进度这类高频变化的值来自 [PlaybackSnapshot]，
 * 不在这里另存一份，避免出现「两份进度」。
 */
data class MusicUiState(
    val queue: MusicQueue = MusicQueue(),
    val track: MusicTrackInfo = MusicTrackInfo(),
    val playbackUi: MusicPlaybackUi = MusicPlaybackUi(),
    val playMode: MusicPlayMode = MusicPlayMode.ListLoop,
    /** 打开听视频是否自动播放；来源是设置项，面板里也能改。 */
    val autoPlay: Boolean = true,
    val lyrics: MusicLyricsState = MusicLyricsState(),
    val audio: MusicAudioState = MusicAudioState(),
    val chrome: MusicChromeState = MusicChromeState(),
    val palette: Int = 0,
    val error: String = "",
) : UiState {
    val current: MusicTrack? get() = queue.current
    val title: String get() = track.title
    val author: String get() = track.author
    val cover: String get() = track.cover
    val playing: Boolean get() = playbackUi.playing
    val loading: Boolean get() = playbackUi.loading
    val volume: Float get() = playbackUi.volume
    val playback: PlaybackSnapshot get() = playbackUi.snapshot
    val page: MusicPage get() = chrome.page
    val showQueue: Boolean get() = chrome.showQueue
    val showMore: Boolean get() = chrome.showMore
    val sleepRemainingMs: Long get() = chrome.sleepRemainingMs
    val sleepActiveMinutes: Int get() = if (sleepTimerActive) chrome.sleepMinutes else 0
    val sleepTimerActive: Boolean get() = chrome.sleepRemainingMs > 0L
    val hasPrevious: Boolean get() = queue.tracks.size > 1
    val hasNext: Boolean get() = queue.tracks.size > 1
    val queueTitle: String get() = queue.title
}

/** 页面位置放在这里而不是 Composable 里，旋转后由 Activity 重建时保留。 */
enum class MusicPage { Cover, Lyrics }

/**
 * 播放模式的展示投影。
 *
 * 状态层只存 [MusicPlayMode]，界面上的「随机」按钮要不要点亮、
 * 循环按钮显示哪个标签都从这里算，避免两处各判一次。
 */
data class MusicPlayModeUi(
    val mode: MusicPlayMode,
    val shuffling: Boolean = mode == MusicPlayMode.Shuffle,
    val label: String = when (mode) {
        MusicPlayMode.Sequential -> "顺序"
        MusicPlayMode.ListLoop -> "列表循环"
        MusicPlayMode.SingleLoop -> "单曲循环"
        MusicPlayMode.Shuffle -> "随机"
    },
)

fun MusicPlayMode.toUi(): MusicPlayModeUi = MusicPlayModeUi(mode = this)

/** 点一下模式按钮轮换到的下一档；随机和循环互斥，走一圈回到顺序。 */
fun MusicPlayMode.next(): MusicPlayMode = when (this) {
    MusicPlayMode.Sequential -> MusicPlayMode.ListLoop
    MusicPlayMode.ListLoop -> MusicPlayMode.SingleLoop
    MusicPlayMode.SingleLoop -> MusicPlayMode.Shuffle
    MusicPlayMode.Shuffle -> MusicPlayMode.Sequential
}

/**
 * 定时关闭的可选档位（分钟）。0 表示「关闭定时」。
 *
 * 取 15 的倍数：音乐场景里用户想的是「听完这段睡」，档位太密没有意义。
 */
val sleepTimerOptions: List<Int> = listOf(15, 30, 45, 60, 90)

/** 定时关闭文案：未开启显示「未开启」，否则显示剩余 mm:ss。 */
fun sleepTimerLabel(remainingMs: Long): String {
    if (remainingMs <= 0L) return "未开启"
    val totalSeconds = (remainingMs + 999L) / 1000L
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d 后停止".format(minutes, seconds)
}

/** 「已选档位」的展示文案：0 表示关闭。 */
fun sleepTimerOptionLabel(minutes: Int): String = if (minutes <= 0) "关闭定时" else "$minutes 分钟"

/** 从队列投影出曲目信息：切歌后界面只读这一份，不再各自拼字段。 */
fun trackInfoOf(queue: MusicQueue): MusicTrackInfo {
    val current = queue.current
    return MusicTrackInfo(
        title = current?.title?.ifBlank { "未在播放" } ?: "未在播放",
        author = current?.author.orEmpty(),
        cover = current?.cover.orEmpty(),
        index = queue.index,
        count = queue.tracks.size,
    )
}