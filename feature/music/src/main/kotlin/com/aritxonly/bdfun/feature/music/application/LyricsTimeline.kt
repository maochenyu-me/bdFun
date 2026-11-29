// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

/**
 * 歌词一行。解析、对齐、偏移都在这层算完，界面只负责画。
 *
 * [toMs] 永远是「下一行开始」或「本行开始 + 兜底时长」，保证高亮行不会一直不结束。
 */
data class LyricLine(
    val fromMs: Long,
    val toMs: Long,
    val text: String,
    /** 双语副行；没有翻译时为空串。 */
    val translation: String = "",
)

/**
 * 整首歌词。行按 [LyricLine.fromMs] 升序，[indexAt] 可以用二分定位。
 */
data class LyricsTimeline(val lines: List<LyricLine> = emptyList()) {
    val isEmpty: Boolean get() = lines.isEmpty()
    val hasTranslation: Boolean get() = lines.any { it.translation.isNotBlank() }

    /**
     * 当前播放位置命中的行下标。
     *
     * 播放位置落在第一行之前时返回 -1（界面据此不高亮任何行），
     * 落在最后一行之后时仍然返回最后一行——歌词唱完后不该整页变灰。
     */
    fun indexAt(positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        if (positionMs < lines.first().fromMs) return -1
        var low = 0
        var high = lines.lastIndex
        var hit = -1
        while (low <= high) {
            val mid = (low + high) / 2
            if (lines[mid].fromMs <= positionMs) {
                hit = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return hit
    }

    /** 整体平移；写进配置前统一夹到 0 以上，负时间会让二分失效。 */
    fun withOffset(offsetMs: Long): LyricsTimeline {
        if (offsetMs == 0L || lines.isEmpty()) return this
        val shifted = lines.map { it.copy(fromMs = (it.fromMs + offsetMs).coerceAtLeast(0L), toMs = (it.toMs + offsetMs).coerceAtLeast(0L)) }
        return LyricsTimeline(shifted.sortedBy { it.fromMs }.repairEnds())
    }

    companion object {
        val Empty = LyricsTimeline()
    }
}

/** 最后一行兜底停留时长：歌词文件经常不给结束时间。 */
private const val LAST_LINE_HOLD_MS = 6_000L

/**
 * 把结束时间补成「下一行开始」；最后一行用兜底时长。
 * 解析器和偏移都复用这一步，避免两处规则漂移。
 */
internal fun List<LyricLine>.repairEnds(): List<LyricLine> {
    if (isEmpty()) return this
    return mapIndexed { index, line ->
        val next = getOrNull(index + 1)
        val end = if (next != null) {
            next.fromMs.coerceAtMost(line.toMs.takeIf { it > line.fromMs } ?: next.fromMs)
                .coerceAtLeast(line.fromMs)
        } else {
            maxOf(line.toMs, line.fromMs + LAST_LINE_HOLD_MS)
        }
        line.copy(toMs = end)
    }
}

/** B 站字幕 → 时间轴。空文本行直接丢，避免出现空高亮。 */
fun lyricsFromSubtitleCues(cues: List<LyricLine>): LyricsTimeline {
    if (cues.isEmpty()) return LyricsTimeline.Empty
    val sorted = cues.filter { it.text.isNotBlank() }.sortedBy { it.fromMs }
    if (sorted.isEmpty()) return LyricsTimeline.Empty
    // 字幕的 toMs 常常被写长（尤其 AI 字幕），先按「下一行开始」夹住再用。
    return LyricsTimeline(sorted.mapIndexed { index, line ->
        val next = sorted.getOrNull(index + 1)
        line.copy(toMs = next?.fromMs?.coerceAtLeast(line.fromMs) ?: line.toMs.coerceAtLeast(line.fromMs))
    })
}

private val TIMESTAMP = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
private val OFFSET_TAG = Regex("^\\[offset:\\s*(-?\\d+)]$", RegexOption.IGNORE_CASE)

/**
 * 解析 LRC。
 *
 * 只认 `[mm:ss.xx]`，`[ti:]`/`[ar:]` 这类元信息整行丢掉；
 * 一行多个时间戳会展开成多行（副歌常这么写）。
 */
fun parseLrc(raw: String): LyricsTimeline {
    if (raw.isBlank()) return LyricsTimeline.Empty
    val parsed = mutableListOf<LyricLine>()
    var offset = 0L
    raw.lineSequence().forEach { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@forEach
        OFFSET_TAG.find(trimmed)?.let {
            offset = it.groupValues[1].toLongOrNull() ?: 0L
            return@forEach
        }
        val stamps = TIMESTAMP.findAll(trimmed).toList()
        if (stamps.isEmpty()) return@forEach
        val text = trimmed.substring(stamps.last().range.last + 1).trim()
        if (text.isEmpty()) return@forEach
        stamps.forEach { stamp ->
            parsed += LyricLine(fromMs = stamp.toMillis() + offset, toMs = 0L, text = text)
        }
    }
    if (parsed.isEmpty()) return LyricsTimeline.Empty
    return LyricsTimeline(parsed.sortedBy { it.fromMs }.repairEnds())
}

/**
 * 把翻译轨贴到主轨上：在所有重叠的候选里取「开始时间最接近」的那一条。
 *
 * 不能只取第一条重叠：主行只有整句时间，翻译行往往切得更细，
 * 主行起点常常落进上一句翻译的尾巴里，取第一条会整体错一行。
 * 也不做模糊配对——配错的翻译比没有翻译更误导。
 */
fun LyricsTimeline.withTranslation(other: LyricsTimeline): LyricsTimeline {
    if (other.isEmpty || isEmpty) return this
    return copy(lines = lines.map { line ->
        val hit = other.lines
            .filter { it.fromMs < line.toMs && line.fromMs < it.toMs }
            .minByOrNull { kotlin.math.abs(it.fromMs - line.fromMs) }
        if (hit == null) line else line.copy(translation = hit.text)
    })
}

private fun MatchResult.toMillis(): Long {
    val minutes = groupValues[1].toLong()
    val seconds = groupValues[2].toLong()
    val fractionText = groupValues.getOrNull(3).orEmpty()
    // 一位是百毫秒、两位是十毫秒、三位是毫秒。
    val fraction = when (fractionText.length) {
        0 -> 0L
        1 -> fractionText.toLong() * 100L
        2 -> fractionText.toLong() * 10L
        else -> fractionText.take(3).toLong()
    }
    return minutes * 60_000L + seconds * 1_000L + fraction
}