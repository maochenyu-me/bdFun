// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment
import org.junit.Assert.assertEquals
import org.junit.Test

class SponsorSubmissionPayloadTest {
    @Test fun requestPayloadUsesSponsorBlockFieldNamesAndSeconds() {
        val payload = sponsorSubmissionPayload("BV1x", 123L, "user", 42.5,
            listOf(SponsorSubmissionSegment(10.25, 20.5, "sponsor", "skip")))
        assertEquals("BV1x", payload.getString("videoID"))
        assertEquals("123", payload.getString("cid"))
        assertEquals("user", payload.getString("userID"))
        assertEquals(42.5, payload.getDouble("videoDuration"), 0.001)
        val segment = payload.getJSONArray("segments").getJSONObject(0)
        assertEquals("sponsor", segment.getString("category"))
        assertEquals("skip", segment.getString("actionType"))
        val range = segment.getJSONArray("segment")
        assertEquals(10.25, range.getDouble(0), 0.001)
        assertEquals(20.5, range.getDouble(1), 0.001)
    }
}
