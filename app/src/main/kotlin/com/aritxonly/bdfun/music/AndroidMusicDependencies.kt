// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.music

import android.content.Context
import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.core.application.PlaybackController
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.VideoStreamRequest
import com.aritxonly.bdfun.core.domain.buffering.BufferSession
import com.aritxonly.bdfun.core.model.video.PlayInfo
import com.aritxonly.bdfun.core.model.video.SubtitleCue
import com.aritxonly.bdfun.core.model.video.SubtitleTrack
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.data.LogCollector
import com.aritxonly.bdfun.feature.music.application.LyricCandidate
import com.aritxonly.bdfun.feature.music.application.LyricQuery
import com.aritxonly.bdfun.feature.music.application.MusicDependencies
import com.aritxonly.bdfun.infra.bili.BiliBackend
import com.aritxonly.bdfun.infra.playback.Media3MusicPlayerController
import java.io.File

/**
 * `:app` 侧把 Music 模块的端口接到现有基础设施上。
 *
 * 只读现有仓储，不改它们的行为；写操作只有歌词文件与偏移量，
 * 都落在本功能自己的目录里（`music_lyrics/` 与 `music_lyrics_offset`），
 * 不与视频页的 `listen_lyrics` 混用。
 */
internal class AndroidMusicDependencies(private val context: Context) : MusicDependencies {

    private val backend: BiliBackend get() = AppGraph.api

    override suspend fun detail(bvid: String): Outcome<VideoDetail> =
        // 复用视频页的详情仓储：它已经处理了错误信封与 PGC 分流。
        AppGraph.videoRepository.videoDetail(bvid)

    override suspend fun playInfo(detail: VideoDetail, cid: Long): Outcome<PlayInfo> =
        AppGraph.videoPlaybackRepository.playInfo(
            VideoStreamRequest(
                detail = detail,
                quality = AppGraph.settings.qualityPreference,
                cid = cid,
                codecPreference = AppGraph.settings.codecPreference,
                cdnService = AppGraph.settings.cdnService,
            ),
        )

    override suspend fun subtitleTracks(detail: VideoDetail, cid: Long): Outcome<List<SubtitleTrack>> =
        AppGraph.videoMetadataRepository.subtitles(detail.aid, cid)

    override suspend fun subtitleCues(url: String): Outcome<List<SubtitleCue>> =
        AppGraph.videoMetadataRepository.subtitleCues(url)

    override suspend fun favoriteFolderVideos(folderId: Long, page: Int): Outcome<Pair<List<VideoItem>, Boolean>> =
        AppGraph.libraryRepository.videos(folderId, page)

    override suspend fun watchLater(): Outcome<List<VideoItem>> =
        AppGraph.libraryRepository.watchLater().let { outcome ->
            when (outcome) {
                is Outcome.Failure -> outcome
                is Outcome.Success -> Outcome.Success(outcome.value.map { item ->
                    VideoItem(
                        bvid = item.bvid,
                        aid = item.aid,
                        title = item.title,
                        cover = item.cover,
                        ownerName = item.author,
                        ownerFace = "",
                        ownerMid = 0L,
                        play = item.play.toLong(),
                        danmaku = item.danmaku.toLong(),
                        duration = item.duration,
                        pubdate = 0L,
                        extras = com.aritxonly.bdfun.core.model.video.VideoItemExtras(cid = item.cid),
                    )
                })
            }
        }

    // ---- 歌词持久化：按 cid 落盘，进程被杀也能恢复 ----

    private val lyricsDir: File get() = File(context.filesDir, "music_lyrics").apply { mkdirs() }

    private fun lyricsFile(cid: Long) = File(lyricsDir, "$cid.lrc")

    private val offsetPrefs by lazy { context.getSharedPreferences("music_lyrics_offset", Context.MODE_PRIVATE) }

    override fun readLocalLyrics(cid: Long): String? =
        runCatching { lyricsFile(cid).takeIf { it.isFile }?.readText() }.getOrNull()

    override fun writeLocalLyrics(cid: Long, raw: String) {
        runCatching { lyricsFile(cid).writeText(raw) }
            .onFailure { LogCollector.record("MUSIC", "写歌词失败: ${it.message}") }
    }

    override fun readLyricsOffset(cid: Long): Long = offsetPrefs.getLong(cid.toString(), 0L)

    override fun writeLyricsOffset(cid: Long, offsetMs: Long) {
        offsetPrefs.edit().putLong(cid.toString(), offsetMs).apply()
    }

    // ---- 播放模式：与歌词偏移共用一个偏好文件，但键独立 ----

    override fun readPlayMode(): Int =
        offsetPrefs.getInt("play_mode", com.aritxonly.bdfun.feature.music.application.MusicPlayMode.ListLoop.ordinal)

    override fun writePlayMode(id: Int) {
        offsetPrefs.edit().putInt("play_mode", id).apply()
    }

    /**
     * 打开时自动播放。
     *
     * 读写的是「设置 → 播放器 → 界面与手势 → 听视频打开时自动播放」那一条，
     * 但落在自己的偏好文件里，不往上游 SettingsStore 堆字段；设置页通过
     * `ListenPlayerSettings.listenAutoPlay` 投影到同一份存储。
     */
    override fun readAutoPlay(): Boolean = AppGraph.settings.repository.listenPlayer.listenAutoPlay

    override fun writeAutoPlay(enabled: Boolean) {
        AppGraph.settings.repository.listenPlayer.listenAutoPlay = enabled
    }

    // ---- 在线歌词 ----

    override suspend fun searchOnlineLyrics(query: LyricQuery): Outcome<List<LyricCandidate>> =
        MusicLyricsNetwork.search(query, lyricsClient)

    override suspend fun fetchOnlineLyrics(candidate: LyricCandidate): Outcome<String> =
        MusicLyricsNetwork.fetchLyrics(candidate, lyricsClient)

    /** 歌词请求只需要一个普通客户端；不与 B 站请求共用连接池，避免互相排队。 */
    private val lyricsClient by lazy { com.aritxonly.bdfun.infra.bili.HttpClients.base }

    // ---- 播放器 ----

    override fun createPlayer(): PlaybackController = Media3MusicPlayerController(
        context = context.applicationContext,
        decoderMode = AppGraph.settings.decoderMode,
        // 音乐页不做缓冲自适应：用一个禁用自适应的独立会话，
        // 避免和视频页共享同一份 BufferHistory（那是按视频会话统计的）。
        buffering = BufferSession(AppGraph.musicBufferHistory),
        loudnessEq = AppGraph.settings.loudnessEq,
        diagnosticLog = if (com.aritxonly.bdfun.BuildConfig.DEBUG) {
            { message -> LogCollector.record("MUSIC_TRACE", message) }
        } else {
            null
        },
    )

    override val playbackUserAgent: String get() = BiliBackend.UA
    override val playbackHeaders: Map<String, String>
        get() = mapOf("Referer" to "https://www.bilibili.com/")

    override fun isLoggedIn(): Boolean = runCatching { backend.isLoggedIn }.getOrDefault(false)
}