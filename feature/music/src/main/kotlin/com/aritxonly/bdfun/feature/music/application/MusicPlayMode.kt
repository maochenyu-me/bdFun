// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.application

/**
 * Music 听视频的播放模式。
 *
 * 与视频播放器那套 `loopMode`（0 不循环 / 1 单曲 / 2 列表）刻意分开：
 * 那一套是「视频自动连播」的语义，这里要的是音乐播放器的四种互斥模式，
 * 混用会让两边互相污染。
 */
enum class MusicPlayMode(val label: String, val detail: String) {
    Sequential("顺序播放", "播完即停"),
    ListLoop("列表循环", "播完从头再来"),
    SingleLoop("单曲循环", "当前这首反复播放"),
    Shuffle("随机播放", "列表内随机跳转"),
    ;

    /** 面板里展示的顺序；顺序播放排第一，和常见播放器一致。 */
    companion object {
        val options: List<MusicPlayMode> = entries.toList()

        /** 未知值回落成列表循环，与默认值一致，不抛异常。 */
        fun fromId(id: Int): MusicPlayMode = entries.getOrNull(id) ?: ListLoop

        fun idOf(mode: MusicPlayMode): Int = mode.ordinal
    }
}

/** 队列前进一格的纯决策。
 *
 *
 * @param currentIndex 当前曲目在 [size] 里的下标；越界（比如刚换队列）按 0 处理。
 * @param size 队列长度。
 * @param mode 当前播放模式。
 * @param randomValue [0,1) 随机数，由调用方提供便于测试。
 * @return 下一首下表；null 表示应该停下（顺序播放到末尾 / 空队列）。
 */
fun nextMusicIndex(
    currentIndex: Int,
    size: Int,
    mode: MusicPlayMode,
    randomValue: Float = 0.5f,
): Int? {
    if (size <= 0) return null
    if (size == 1) return if (mode == MusicPlayMode.SingleLoop || mode == MusicPlayMode.ListLoop) 0 else null
    val index = currentIndex.coerceIn(0, size - 1)
    return when (mode) {
        MusicPlayMode.Sequential -> if (index + 1 < size) index + 1 else null
        MusicPlayMode.ListLoop -> (index + 1) % size
        MusicPlayMode.SingleLoop -> index
        MusicPlayMode.Shuffle -> shuffleOtherIndex(index, size, randomValue)
    }
}

/**
 * 上一首：随机模式不保留历史时退化成「随机挑一首别的」，
 * 因为真正维护已播历史需要额外的队列状态，收益不明显。
 */
fun previousMusicIndex(
    currentIndex: Int,
    size: Int,
    mode: MusicPlayMode,
    randomValue: Float = 0.5f,
): Int? {
    if (size <= 0) return null
    if (size == 1) return if (mode == MusicPlayMode.SingleLoop || mode == MusicPlayMode.ListLoop) 0 else null
    val index = currentIndex.coerceIn(0, size - 1)
    return when (mode) {
        MusicPlayMode.Sequential -> if (index > 0) index - 1 else null
        MusicPlayMode.ListLoop -> (index - 1 + size) % size
        MusicPlayMode.SingleLoop -> index
        MusicPlayMode.Shuffle -> shuffleOtherIndex(index, size, randomValue)
    }
}

/**
 * 在「除当前项之外」的序列里均匀采样再映射回真实下标。
 * 只用排除当前项这一条约束，不维护已播集合——队列会随分 P / 合集变化，维护成本高于收益。
 */
internal fun shuffleOtherIndex(currentIndex: Int, size: Int, randomValue: Float): Int {
    val slots = size - 1
    if (slots <= 0) return currentIndex
    val offset = (randomValue.coerceIn(0f, 0.9999f) * slots).toInt().coerceIn(0, slots - 1)
    return if (offset >= currentIndex) offset + 1 else offset
}

/**
 * 用户**手按**下一首时的目标下标。
 *
 * 与 [nextMusicIndex]（自动续播）的差别只在单曲循环：单曲循环约束的是「播完自动接哪首」，
 * 不该连手动切歌一起锁死。之前两个场景共用一条规则，用户按下一首也只会重载当前这首，
 * 看起来就是「切歌没反应」。这里让单曲循环下的手动切歌按列表走。
 *
 * @return null 表示没有可切项（空队列，或顺序播放已是最后一首）。
 */
fun nextManualIndex(
    currentIndex: Int,
    size: Int,
    mode: MusicPlayMode,
    randomValue: Float = 0.5f,
): Int? {
    if (size <= 0) return null
    val effective = if (mode == MusicPlayMode.SingleLoop) MusicPlayMode.ListLoop else mode
    return nextMusicIndex(currentIndex, size, effective, randomValue)
}

/** 用户**手按**上一首时的目标下标，语义与 [nextManualIndex] 对称。 */
fun previousManualIndex(
    currentIndex: Int,
    size: Int,
    mode: MusicPlayMode,
    randomValue: Float = 0.5f,
): Int? {
    if (size <= 0) return null
    val effective = if (mode == MusicPlayMode.SingleLoop) MusicPlayMode.ListLoop else mode
    return previousMusicIndex(currentIndex, size, effective, randomValue)
}