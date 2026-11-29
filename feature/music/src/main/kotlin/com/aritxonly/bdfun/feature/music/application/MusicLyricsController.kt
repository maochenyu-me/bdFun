// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.VideoDetail
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * 歌词子状态机：加载、导入、在线搜索、偏移。
 *
 * 从 [MusicPlayerStateHolder] 拆出来有两个原因：
 * 一是主文件要守住 400 行门槛；二是歌词与播放是两条独立链路，
 * 切歌时只有「重新取歌词」这一个交叉点。
 */
internal class MusicLyricsController(
    private val dependencies: MusicDependencies,
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<MusicUiState>,
) {
    private var lyricsJob: Job? = null

    fun cancel() {
        lyricsJob?.cancel()
        lyricsJob = null
    }

    fun setTranslation(enabled: Boolean) = update { it.copy(lyrics = it.lyrics.copy(showTranslation = enabled)) }

    /**
     * 换歌词时间偏移。差值写盘，让下次进来还是用户调好的位置。
     * 只平移现有时间轴，不重新解析：避免重复下载字幕。
     */
    fun shiftOffset(deltaMs: Long) {
        val current = state.value
        val nextOffset = (current.lyrics.offsetMs + deltaMs).coerceIn(-60_000L, 60_000L)
        val target = current.current ?: return
        update {
            it.copy(
                lyrics = it.lyrics.copy(
                    offsetMs = nextOffset,
                    timeline = it.lyrics.timeline.withOffset(deltaMs),
                ),
            )
        }
        dependencies.writeLyricsOffset(target.cid, nextOffset)
    }

    fun resetOffset() {
        val current = state.value
        if (current.lyrics.offsetMs == 0L) return
        update {
            it.copy(
                lyrics = it.lyrics.copy(
                    offsetMs = 0L,
                    timeline = it.lyrics.timeline.withOffset(-current.lyrics.offsetMs),
                ),
            )
        }
        current.current?.let { dependencies.writeLyricsOffset(it.cid, 0L) }
    }

    /** 用户手动导入 LRC；成功即落盘，下次进同一 cid 自动带出。 */
    fun importLocal(raw: String) {
        val target = state.value.current ?: return
        val parsed = parseLrc(raw)
        if (parsed.isEmpty) {
            update { it.copy(error = "这个 LRC 里没有可识别的时间行") }
            return
        }
        dependencies.writeLocalLyrics(target.cid, raw)
        update {
            it.copy(
                lyrics = it.lyrics.copy(timeline = parsed.withOffset(it.lyrics.offsetMs), source = LyricsSource.Local),
                error = "",
            )
        }
    }

    /** 在线搜索并应用最匹配的一条。 */
    fun searchOnline(keyword: String = "", generation: () -> Long) {
        val current = state.value
        val target = current.current ?: return
        val query = LyricQuery(
            title = keyword.ifBlank { target.title },
            artist = target.author,
            durationSec = target.durationSec,
        )
        val token = generation()
        cancel()
        lyricsJob = scope.launch {
            update { it.copy(lyrics = it.lyrics.copy(loading = true), error = "") }
            val found = when (val result = dependencies.searchOnlineLyrics(query)) {
                is Outcome.Failure -> {
                    update { it.copy(lyrics = it.lyrics.copy(loading = false), error = result.error.musicMessage()) }
                    return@launch
                }
                is Outcome.Success -> result.value
            }
            val best = bestLyricCandidate(found, query)
            if (best == null) {
                update { it.copy(lyrics = it.lyrics.copy(loading = false), error = "没有找到匹配的歌词") }
                return@launch
            }
            when (val raw = dependencies.fetchOnlineLyrics(best)) {
                is Outcome.Failure -> update { it.copy(lyrics = it.lyrics.copy(loading = false), error = raw.error.musicMessage()) }
                is Outcome.Success -> {
                    val parsed = parseLrc(raw.value)
                    if (parsed.isEmpty) {
                        update { it.copy(lyrics = it.lyrics.copy(loading = false), error = "这条歌词没有时间轴") }
                        return@launch
                    }
                    // 在线源只缓存到本地，不写回服务端；cid 变了自然失效。
                    dependencies.writeLocalLyrics(target.cid, raw.value)
                    if (token == generation()) {
                        update {
                            it.copy(
                                lyrics = it.lyrics.copy(
                                    timeline = parsed.withOffset(it.lyrics.offsetMs),
                                    source = LyricsSource.Online,
                                    loading = false,
                                ),
                                error = "",
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * 歌词三级回退：本地 LRC → B 站字幕 → 什么都不做（等用户手动搜索）。
     * 在线源不在自动路径里：每次切歌都发第三方请求太吵，且匹配错更烦人。
     */
    fun load(detail: VideoDetail, cid: Long, generation: () -> Long) {
        val token = generation()
        lyricsJob = scope.launch {
            update { it.copy(lyrics = it.lyrics.copy(loading = true, emptyHint = "")) }
            // 先试本地 LRC：命中就不再发字幕请求。
            if (loadLocal(cid, token, generation)) return@launch
            loadSubtitle(detail, cid, token, generation)
        }
    }

    /** 本地 LRC 命中时返回 true，调用方就此收尾。 */
    private suspend fun loadLocal(cid: Long, token: Long, generation: () -> Long): Boolean {
        val localRaw = state.value.current?.let { dependencies.readLocalLyrics(cid) }
        if (localRaw.isNullOrBlank()) return false
        val parsed = parseLrc(localRaw)
        if (parsed.isEmpty) return false
        // 注意：解析成功但 token 已过期时也要返回 true —— 这条路径已经处理完了，
        // 不该再往下发字幕请求，只是结果不再写回界面。
        if (token == generation()) {
            update {
                it.copy(
                    lyrics = it.lyrics.copy(
                        timeline = parsed.withOffset(it.lyrics.offsetMs),
                        source = LyricsSource.Local,
                        loading = false,
                        emptyHint = "",
                    ),
                )
            }
        }
        return true
    }

    /**
     * B 站字幕回退。
     *
     * 三种失败必须分开说明原因：「没有字幕轨」「字幕接口失败」「字幕内容为空」
     * 在界面上原来都表现为「暂无歌词」，用户分不清该重试还是该手动搜索。
     */
    private suspend fun loadSubtitle(detail: VideoDetail, cid: Long, token: Long, generation: () -> Long) {
        val tracks = when (val result = dependencies.subtitleTracks(detail, cid)) {
            is Outcome.Failure -> {
                publishHint(token, generation, "字幕接口请求失败（${result.error.musicMessage()}）")
                return
            }
            is Outcome.Success -> result.value
        }
        // 多轨时优先中文，其次第一条；AI 字幕排在人工之后。
        val picked = tracks.filter { !it.isAi }.firstOrNull {
            it.label.contains("中文") || it.label.contains("Chinese", true)
        } ?: tracks.firstOrNull { !it.isAi } ?: tracks.firstOrNull()
        if (picked == null) {
            publishHint(
                token, generation,
                if (tracks.isEmpty()) "这条视频没有字幕轨" else "字幕轨都是 AI 生成或不可用",
            )
            return
        }
        when (val cues = dependencies.subtitleCues(picked.url)) {
            is Outcome.Failure -> publishHint(
                token, generation, "字幕内容下载失败（${cues.error.musicMessage()}）",
            )
            is Outcome.Success -> {
                val timeline = lyricsFromSubtitleCues(cues.value.map {
                    LyricLine(fromMs = it.fromMs, toMs = it.toMs, text = it.text)
                })
                if (token == generation()) {
                    update {
                        it.copy(
                            lyrics = it.lyrics.copy(
                                timeline = timeline.withOffset(it.lyrics.offsetMs),
                                source = if (timeline.isEmpty) LyricsSource.None else LyricsSource.Subtitle,
                                loading = false,
                                // 下载成功但一句都没解析出来：这是内容问题，不是没字幕。
                                emptyHint = if (timeline.isEmpty) "字幕内容为空或格式无法识别" else "",
                            ),
                        )
                    }
                }
            }
        }
    }

    /** 空歌词 + 一句原因：只在代数仍是最新时写回。 */
    private fun publishHint(token: Long, generation: () -> Long, hint: String) {
        if (token != generation()) return
        update { it.copy(lyrics = it.lyrics.copy(loading = false, emptyHint = hint)) }
    }

    private inline fun update(block: (MusicUiState) -> MusicUiState) {
        state.value = block(state.value)
    }
}