// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

/**
 * 在线歌词源的一条候选。
 *
 * [source] 用字符串而不是枚举：后续换源不需要改协议，
 * 展示层只把 [sourceLabel] 拿来显示。
 */
data class LyricCandidate(
    val source: String,
    val sourceLabel: String,
    val remoteId: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
)

/** 匹配用的查询条件：来自当前曲目的标题与作者。 */
data class LyricQuery(val title: String, val artist: String, val durationSec: Int)

/**
 * 给候选打分，分越高越像同一首。
 *
 * 权重按「错了最难受」的顺序排：标题 > 时长 > 歌手。
 * 标题里常带「【】」「MV」这类噪声，先归一化再比。
 */
internal fun scoreCandidate(candidate: LyricCandidate, query: LyricQuery): Int {
    var score = 0
    val target = normalizeTitle(query.title)
    val title = normalizeTitle(candidate.title)
    if (target.isNotEmpty() && title.isNotEmpty()) {
        score += when {
            title == target -> 60
            title.contains(target) || target.contains(title) -> 40
            else -> (similarity(target, title) * 30f).toInt()
        }
    }
    val artist = query.artist.trim()
    if (artist.isNotEmpty() && candidate.artist.isNotBlank()) {
        score += if (candidate.artist.contains(artist) || artist.contains(candidate.artist)) 20 else 0
    }
    // 时长差 ±3s 内几乎可以确认是同一首；差得越多越可疑，最多扣 20 分。
    if (query.durationSec > 0 && candidate.durationMs > 0) {
        val diff = kotlin.math.abs(candidate.durationMs / 1000 - query.durationSec)
        score += when {
            diff <= 3 -> 20
            diff <= 10 -> 10
            diff <= 30 -> 0
            else -> -20
        }
    }
    return score
}

/**
 * 按分数排序取最佳候选。
 *
 * 分数相同按源顺序（调用方传进来时的顺序）稳定保留，避免每次搜索首选项乱跳。
 */
fun bestLyricCandidate(candidates: List<LyricCandidate>, query: LyricQuery): LyricCandidate? {
    if (candidates.isEmpty()) return null
    return candidates.withIndex()
        .maxByOrNull { (index, candidate) -> scoreCandidate(candidate, query) * 1000 - index }
        ?.value
}

private val NOISE = Regex("[\\[【(（].*?[\\]】)）]")
private val NON_WORD = Regex("[^\\p{L}\\p{N}]")

/** 归一化：去掉括号补充说明与标点空白，只留字母数字。 */
internal fun normalizeTitle(raw: String): String =
    raw.replace(NOISE, " ").replace(NON_WORD, "").lowercase()

/**
 * 粗略相似度：公共字符占比（按较短串归一）。
 * 够用即可——真正的判别靠「完全相同 / 互相包含」那两档。
 */
private fun similarity(a: String, b: String): Float {
    if (a.isEmpty() || b.isEmpty()) return 0f
    val short = if (a.length <= b.length) a else b
    val long = if (a.length <= b.length) b else a
    var hit = 0
    var from = 0
    short.forEach { ch ->
        val at = long.indexOf(ch, from)
        if (at >= 0) {
            hit++
            from = at + 1
        }
    }
    return hit.toFloat() / short.length
}