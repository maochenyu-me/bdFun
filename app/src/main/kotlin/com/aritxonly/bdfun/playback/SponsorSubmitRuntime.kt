// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.ui

import android.content.Context
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.SponsorSubmissionRepository
import com.aritxonly.bdfun.core.domain.validSubmissionSegment
import com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment
import com.aritxonly.bdfun.infra.storage.SponsorSubmissionIdentityStore

class SponsorSubmitRuntime(context: Context, private val repository: SponsorSubmissionRepository) {
    private val identity = SponsorSubmissionIdentityStore(context.applicationContext)
    fun userId() = identity.userId()
    fun resetIdentity() = identity.reset()
    suspend fun submit(bvid: String, cid: Long, durationSeconds: Double, segments: List<SponsorSubmissionSegment>): Outcome<List<com.aritxonly.bdfun.core.model.video.SponsorSegment>> {
        if (segments.any { !validSubmissionSegment(it, durationSeconds) }) {
            return Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("片段时间范围或类别动作无效"))
        }
        return when (val result = repository.submit(bvid, cid, identity.userId(), durationSeconds, segments)) {
            is Outcome.Success -> result
            is Outcome.Failure -> result
        }
    }
}
