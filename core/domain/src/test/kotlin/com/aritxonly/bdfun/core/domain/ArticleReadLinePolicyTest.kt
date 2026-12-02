// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArticleReadLinePolicyTest {

    private val readLine = 292

    @Test
    fun `empty blocks returns null`() {
        assertNull(resolveArticleReadLineBlock(emptyList(), readLine))
    }

    @Test
    fun `block containing read line is picked`() {
        // 块 39 顶部已过线、块 40 顶部刚好贴线：判读线落在块 40 内。
        val blocks = listOf(39 to -184, 40 to 292, 41 to 473)
        assertEquals(40, resolveArticleReadLineBlock(blocks, readLine))
    }

    @Test
    fun `tall block spanning read line wins over nothing`() {
        // 高块从 -1449 延伸到 +1745，完全罩住判读线。
        val blocks = listOf(45 to -1449, 46 to 1745)
        assertEquals(45, resolveArticleReadLineBlock(blocks, readLine))
    }

    @Test
    fun `lowest crossed block wins`() {
        // 多个块都过了线，取最靠下的（包含判读线的那个）。
        val blocks = listOf(20 to -800, 21 to -400, 22 to 100, 23 to 400)
        assertEquals(22, resolveArticleReadLineBlock(blocks, readLine))
    }

    @Test
    fun `before first block falls back to first visible`() {
        // 所有可见块都在判读线之下（页面顶部附近）：用最靠前的可见块。
        val blocks = listOf(2 to 800, 3 to 1200)
        assertEquals(2, resolveArticleReadLineBlock(blocks, readLine))
    }

    @Test
    fun `heading exactly at read line counts as entered`() {
        val blocks = listOf(5 to 292)
        assertEquals(5, resolveArticleReadLineBlock(blocks, readLine))
    }
}
