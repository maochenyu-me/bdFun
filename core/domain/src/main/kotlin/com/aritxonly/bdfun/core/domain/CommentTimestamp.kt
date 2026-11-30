package com.aritxonly.bdfun.core.domain

/** 评论正文里能被点击跳转的时间点。 */
data class CommentTimestamp(val start: Int, val end: Int, val positionMs: Long)

/**
 * 评论正文里能被点击跳转的时间点。
 *
 * 写法与 B 站评论一致，允许四种常见变体：
 * - 冒号中英文都认：`1:00`、`1：00`
 * - 冒号两侧可以有空格：`1 : 00`、`1： 00`
 * - 秒可以是 1–2 位：`1:5`、`1:05`
 * - 小时段可选：`1:00`（1 分 0 秒）、`1:00:00`（1 小时）
 *
 * 秒仍然限制在 00–59（`1:67` 不是时间）；带小时段时分钟不能到 60（`1:67:03` 不是合法时间）。
 * 前后不能再接数字或冒号，避免把 `1234:56`、`1:00:00:00` 这类串切出一段。
 *
 * 分组含义：1=小时（可选）、2=分、3=秒。
 */
internal val textTimestampPattern = Regex(
    """(?<![\d:])(?:(\d{1,3})\s*[:：]\s*)?(\d{1,3})\s*[:：]\s*([0-5]\d?)(?![\d:])""",
)

/**
 * 扫出正文里的全部时间点。
 *
 * 评论会在一句话里提多个时间点（「前奏 0:10，正片 1:00」），这里全部返回；
 * 时长由调用方传入：0 表示还不知道（首帧未就绪），此时不做上限过滤，
 * 免得把合法时间点误判成越界。
 */
fun commentTimestamps(text: String, durationMs: Long = 0L): List<CommentTimestamp> {
    val result = ArrayList<CommentTimestamp>(2)
    for (match in textTimestampPattern.findAll(text)) {
        val hours = match.groupValues[1].toLongOrNull() ?: 0L
        val minutes = match.groupValues[2].toLong()
        // 秒允许 1 位（`1:5`）：`toLong` 直接解析，不需要补零。
        val seconds = match.groupValues[3].toLong()
        if (hours > 0L && minutes >= 60L) continue
        val positionMs = ((hours * 60 + minutes) * 60 + seconds) * 1000L
        if (durationMs > 0L && positionMs > durationMs) continue
        result += CommentTimestamp(match.range.first, match.range.last + 1, positionMs)
    }
    return result
}

/** 点击后能不能真的跳：超时长不跳，时长未知时按请求原样交给播放器。 */
fun commentSeekTarget(positionMs: Long, durationMs: Long): CommentSeekResult =
    if (durationMs > 0L && positionMs > durationMs) CommentSeekResult.OutOfRange
    else CommentSeekResult.Seek(positionMs.coerceAtLeast(0L))

sealed interface CommentSeekResult {
    data class Seek(val positionMs: Long) : CommentSeekResult
    data object OutOfRange : CommentSeekResult
}