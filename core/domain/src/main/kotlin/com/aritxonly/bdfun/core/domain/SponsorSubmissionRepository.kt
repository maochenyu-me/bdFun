// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.SponsorSegment
import com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment

interface SponsorSubmissionRepository {
    suspend fun submit(bvid: String, cid: Long, userId: String, videoDurationSeconds: Double, segments: List<SponsorSubmissionSegment>): Outcome<List<SponsorSegment>>
}

val sponsorSubmissionActions = mapOf(
    "sponsor" to setOf("skip", "mute", "full"), "selfpromo" to setOf("skip", "mute", "full"),
    "exclusive_access" to setOf("full"), "interaction" to setOf("skip", "mute"),
    "poi_highlight" to setOf("poi"), "intro" to setOf("skip", "mute"), "outro" to setOf("skip", "mute"),
    "preview" to setOf("skip", "mute"), "padding" to setOf("skip"), "filler" to setOf("skip", "mute"),
    "music_offtopic" to setOf("skip"), "jumpscare" to setOf("mute"),
)

fun validSubmissionSegment(segment: SponsorSubmissionSegment, durationSeconds: Double): Boolean {
    if (durationSeconds <= 0.0 || !durationSeconds.isFinite()) return false
    if (segment.actionType !in sponsorSubmissionActions[segment.category].orEmpty()) return false
    if (!segment.startSeconds.isFinite() || !segment.endSeconds.isFinite()) return false
    return when (segment.actionType) {
        "full" -> segment.startSeconds == 0.0 && segment.endSeconds == durationSeconds
        "poi" -> segment.startSeconds in 0.0..durationSeconds && segment.endSeconds == segment.startSeconds
        else -> segment.startSeconds >= 0.0 && segment.endSeconds > segment.startSeconds && segment.endSeconds <= durationSeconds
    }
}
