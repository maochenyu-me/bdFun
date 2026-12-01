// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.SponsorSubmissionRepository
import com.aritxonly.bdfun.core.model.video.SponsorSegment
import com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

internal fun sponsorSubmissionPayload(
    bvid: String, cid: Long, userId: String, durationSeconds: Double, segments: List<SponsorSubmissionSegment>,
): JSONObject = JSONObject().apply {
    put("videoID", bvid)
    put("cid", cid.toString())
    put("userID", userId)
    put("userAgent", "bdFun/1.0")
    put("videoDuration", durationSeconds)
    put("segments", JSONArray().apply {
        segments.forEach { segment ->
            put(JSONObject().apply {
                put("segment", JSONArray().put(segment.startSeconds).put(segment.endSeconds))
                put("category", segment.category)
                put("actionType", segment.actionType)
            })
        }
    })
}

class BiliSponsorSubmissionRepository(
    private val http: BiliHttpClient,
    private val cache: SponsorSegmentCache? = null,
) : SponsorSubmissionRepository {
    override suspend fun submit(
        bvid: String,
        cid: Long,
        userId: String,
        videoDurationSeconds: Double,
        segments: List<SponsorSubmissionSegment>,
    ): Outcome<List<SponsorSegment>> = withContext(Dispatchers.IO) {
        if (bvid.isBlank() || cid <= 0 || userId.isBlank() || segments.isEmpty()) {
            return@withContext Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("提交参数不完整"))
        }
        val payload = sponsorSubmissionPayload(bvid, cid, userId, videoDurationSeconds, segments)
        try {
            val request = Request.Builder()
                .url("https://www.bsbsb.top/api/skipSegments")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Origin", "bdFun")
                .header("User-Agent", "bdFun/1.0")
                .build()
            http.await(request).use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("SponsorBlock 提交失败 (${response.code}): ${body.take(180)}"))
                } else {
                    val array = JSONArray(body)
                    val mapped = buildList {
                        for (index in 0 until array.length()) {
                            val obj = array.optJSONObject(index) ?: continue
                            val range = obj.optJSONArray("segment") ?: continue
                            if (range.length() < 2) continue
                            val start = (range.optDouble(0) * 1000).toLong()
                            val end = (range.optDouble(1) * 1000).toLong()
                            if (end <= start) continue
                            add(SponsorSegment(start, end, obj.optString("category"), obj.optString("actionType", "skip"), obj.optString("UUID")))
                        }
                    }
                    Outcome.Success(mapped).also { cache?.invalidate(bvid) }
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown(error.message ?: "SponsorBlock 请求失败"))
        }
    }
}
