package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.domain.shouldReportPlaybackHistory
import com.aritxonly.bdfun.core.domain.activeSponsorSegmentAt
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import com.aritxonly.bdfun.core.model.video.SponsorSegment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlaybackTrackingState(
    val bvid: String = "", val segments: List<SponsorSegment> = emptyList(),
    val reporting: Boolean = false, val lastReportedAtMs: Long = 0,
)

/** 历史请求不阻塞进度轮询；片段按 bvid/开关版本隔离，协程取消继续传播。 */
class PlaybackTrackingStateHolder(
    private val history: PlaybackHistoryRepository, private val sponsors: SponsorRepository,
) {
    private val mutableState = MutableStateFlow(PlaybackTrackingState())
    val state = mutableState.asStateFlow()
    private var segmentRevision = 0L
    fun activeSegment(
        snapshot: PlaybackTrackingState, bvid: String, positionMs: Long, dismissed: Set<String>,
        preferences: SponsorPreferences? = null,
    ): SponsorSegment? =
        activeSponsorSegmentAt(
            if (snapshot.bvid == bvid) snapshot.segments else emptyList(), positionMs, dismissed, preferences,
        )

    /** 提交成功直接用服务端返回的片段合并，不再额外请求；同 uuid 去重。 */
    fun refreshSegmentsAfterSubmission(bvid: String, submitted: List<SponsorSegment>) {
        // 版本号必须推进：进入视频时的那次 GET 可能还在飞，不能让它的旧结果
        // 覆盖刚合并进来的新片段。
        ++segmentRevision
        mutableState.update { current ->
            // 页面内 bvid 恒定；空态说明首次 GET 尚未回来，同样应该接受合并。
            if (current.bvid == bvid || current.bvid.isEmpty()) {
                val merged = (current.segments + submitted).distinctBy { it.uuid }
                current.copy(bvid = bvid, segments = merged)
            } else current
        }
    }

    suspend fun loadSegments(bvid: String, enabled: Boolean) {
        val version = ++segmentRevision
        if (!enabled) {
            mutableState.update { it.copy(bvid = bvid, segments = emptyList()) }
            return
        }
        val result = sponsors.segments(bvid)
        if (version == segmentRevision) mutableState.update { it.copy(bvid = bvid,
            segments = (result as? Outcome.Success)?.value.orEmpty()) }
    }
    suspend fun reportIfDue(aid: Long, cid: Long, playback: PlaybackSnapshot, nowMs: Long) {
        val before = state.value
        if (before.reporting || !shouldReportPlaybackHistory(playback.playing, playback.ended,
                playback.positionMs, nowMs, before.lastReportedAtMs)) return
        mutableState.update { it.copy(reporting = true, lastReportedAtMs = nowMs) }
        try { history.reportHistory(aid, cid, playback.positionMs / 1000) }
        finally { mutableState.update { it.copy(reporting = false) } }
    }
}
