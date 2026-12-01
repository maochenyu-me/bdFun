// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.model.video

data class SponsorSubmissionSegment(
    val startSeconds: Double,
    val endSeconds: Double,
    val category: String,
    val actionType: String,
)

data class SponsorSubmissionResult(val segments: List<SponsorSegment>)
