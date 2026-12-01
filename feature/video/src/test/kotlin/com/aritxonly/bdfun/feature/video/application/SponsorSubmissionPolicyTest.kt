// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.domain.sponsorSubmissionActions
import com.aritxonly.bdfun.core.domain.validSubmissionSegment
import com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SponsorSubmissionPolicyTest {
    @Test fun actionsMatchSponsorBlockCategoryRules() {
        assertEquals(setOf("full"), sponsorSubmissionActions["exclusive_access"])
        assertEquals(setOf("poi"), sponsorSubmissionActions["poi_highlight"])
        assertEquals(setOf("mute"), sponsorSubmissionActions["jumpscare"])
    }

    @Test fun validatesIntervalsAndSpecialWholeVideoAndPoiSemantics() {
        assertTrue(validSubmissionSegment(SponsorSubmissionSegment(4.0, 8.0, "sponsor", "skip"), 100.0))
        assertFalse(validSubmissionSegment(SponsorSubmissionSegment(8.0, 4.0, "sponsor", "skip"), 100.0))
        assertTrue(validSubmissionSegment(SponsorSubmissionSegment(0.0, 100.0, "exclusive_access", "full"), 100.0))
        assertTrue(validSubmissionSegment(SponsorSubmissionSegment(30.0, 30.0, "poi_highlight", "poi"), 100.0))
        assertFalse(validSubmissionSegment(SponsorSubmissionSegment(30.0, 31.0, "poi_highlight", "poi"), 100.0))
    }
}
