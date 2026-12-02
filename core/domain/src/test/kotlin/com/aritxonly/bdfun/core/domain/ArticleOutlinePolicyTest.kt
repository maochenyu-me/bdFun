// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem
import com.aritxonly.bdfun.core.model.article.ArticleContentBlock
import com.aritxonly.bdfun.core.model.article.ArticleTextSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 正文大纲与文集定位的纯 JVM 测试。 */
class ArticleOutlinePolicyTest {
    private fun heading(text: String) = ArticleContentBlock.Heading(text)
    private fun para(text: String) = ArticleContentBlock.Paragraph(text)

    @Test
    fun `只取标题块并记录正文下标`() {
        val blocks = listOf(para("开头"), heading("第一章"), para("正文"), heading("第二章"))
        val outline = buildArticleOutline(blocks)
        assertEquals(2, outline.size)
        assertEquals(1, outline[0].blockIndex)
        assertEquals("第一章", outline[0].title)
        assertEquals(3, outline[1].blockIndex)
        assertEquals("第二章", outline[1].title)
    }

    @Test
    fun `标题纯文本为空时退到富文本并压缩空白`() {
        val blocks = listOf(
            ArticleContentBlock.Heading("", listOf(ArticleTextSpan("  多  空格\n标题 "))),
        )
        assertEquals("多 空格 标题", buildArticleOutline(blocks).single().title)
    }

    @Test
    fun `没有任何标题时目录为空`() {
        assertEquals(emptyList<ArticleOutlineEntry>(), buildArticleOutline(listOf(para("a"), para("b"))))
    }

    @Test
    fun `纯空白标题不进目录`() {
        val blocks = listOf(heading("   "), heading("\n\t"), para("正文"))
        assertEquals(emptyList<ArticleOutlineEntry>(), buildArticleOutline(blocks))
    }

    @Test
    fun `当前章节取不超过视口位置的最后一个标题`() {
        val entries = listOf(ArticleOutlineEntry(1, "一"), ArticleOutlineEntry(5, "二"), ArticleOutlineEntry(9, "三"))
        assertEquals(1, resolveArticleOutlineCurrentBlock(entries, 1))
        assertEquals(1, resolveArticleOutlineCurrentBlock(entries, 4))
        assertEquals(5, resolveArticleOutlineCurrentBlock(entries, 5))
        assertEquals(9, resolveArticleOutlineCurrentBlock(entries, 100))
    }

    @Test
    fun `在第一个标题之前没有当前章节`() {
        val entries = listOf(ArticleOutlineEntry(3, "一"))
        assertNull(resolveArticleOutlineCurrentBlock(entries, 0))
        assertNull(resolveArticleOutlineCurrentBlock(emptyList(), 5))
    }

    @Test
    fun `大纲条目按正文首项偏移换算列表下标`() {
        val entry = ArticleOutlineEntry(2, "标题")
        assertEquals(12, resolveArticleOutlineListIndex(entry, bodyHeaderIndex = 10, blockCount = 5))
        assertNull(resolveArticleOutlineListIndex(ArticleOutlineEntry(5, "越界"), 10, 5))
        assertNull(resolveArticleOutlineListIndex(ArticleOutlineEntry(-1, "负数"), 10, 5))
    }

    @Test
    fun `文集当前篇下标与上下篇用同一套过滤规则`() {
        val articles = listOf(
            ArticleCollectionItem(id = 0),
            ArticleCollectionItem(id = 7),
            ArticleCollectionItem(id = 7),
            ArticleCollectionItem(id = 9),
        )
        assertEquals(0, resolveArticleCollectionItemIndex(articles, 7))
        assertEquals(1, resolveArticleCollectionItemIndex(articles, 9))
        assertNull(resolveArticleCollectionItemIndex(articles, 999))
        assertNull(resolveArticleCollectionItemIndex(emptyList(), 1))
    }
}