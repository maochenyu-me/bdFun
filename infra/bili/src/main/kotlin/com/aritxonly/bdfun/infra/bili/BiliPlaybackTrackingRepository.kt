package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.PlaybackHistoryRepository
import com.aritxonly.bdfun.core.domain.SponsorRepository
import com.aritxonly.bdfun.core.domain.SponsorSubmissionRepository
import com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment

// [本地修改] 接入独立 SponsorBlock 上传仓储，原查询与历史上报保持不变。
class BiliPlaybackTrackingRepository(private val backend: BiliBackend) : PlaybackHistoryRepository, SponsorRepository, SponsorSubmissionRepository {
    override suspend fun reportHistory(aid: Long, cid: Long, progressSec: Long) = biliOutcome {
        backend.reportHistory(aid, cid, progressSec); Unit
    }
    override suspend fun segments(bvid: String) = biliOutcome { backend.sponsorSegments(bvid) }
    override suspend fun submit(
        bvid: String, cid: Long, userId: String, videoDurationSeconds: Double,
        segments: List<SponsorSubmissionSegment>,
    ) = backend.submitSponsorSegments(bvid, cid, userId, videoDurationSeconds, segments)
}
