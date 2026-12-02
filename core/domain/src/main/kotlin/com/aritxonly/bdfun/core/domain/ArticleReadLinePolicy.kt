// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

/**
 * 「正在阅读」判读线对应的正文块下标。
 *
 * 正文块在列表里连续堆叠，[blocks] 是可见块的 (块下标, 顶部偏移) 列表，
 * 偏移相对内容区起点（即视口顶部）。判读线取顶栏底缘之下一小段：
 * 贴视口上沿会偏一格（标题滚进顶栏毛玻璃时高亮还停在上一章）。
 *
 * 规则：顶部已过判读线的块里最靠下的一个，就是包含判读线的块；
 * 都还没过线（页面顶部附近）时取最靠前的可见块；没有可见正文块返回 null。
 */
fun resolveArticleReadLineBlock(
    blocks: List<Pair<Int, Int>>,
    readLinePx: Int,
): Int? {
    if (blocks.isEmpty()) return null
    val crossed = blocks.filter { it.second <= readLinePx }
    return if (crossed.isNotEmpty()) {
        crossed.maxByOrNull { it.second }?.first
    } else {
        blocks.minByOrNull { it.first }?.first
    }
}
