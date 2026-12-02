// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 文集上下篇策略的纯 JVM 测试。 */
class ArticleCollectionNavigationPolicyTest {
    private fun item(id: Long) = ArticleCollectionItem(id = id, title = "第 $id 篇")

    @Test
    fun `上下篇按文集顺序而不是文章id`() {
        val articles = listOf(item(300), item(100), item(200))
        val result = resolveArticleCollectionNeighbors(articles, 100)
        assertEquals(1, result.position)
        assertEquals(3, result.total)
        assertEquals(300L, result.previous?.id)
        assertEquals(200L, result.next?.id)
    }

    @Test
    fun `第一篇没有上一篇且不回绕`() {
        val result = resolveArticleCollectionNeighbors(listOf(item(1), item(2)), 1)
        assertEquals(0, result.position)
        assertNull(result.previous)
        assertEquals(2L, result.next?.id)
    }

    @Test
    fun `最后一篇没有下一篇且不回绕`() {
        val result = resolveArticleCollectionNeighbors(listOf(item(1), item(2)), 2)
        assertEquals(1, result.position)
        assertEquals(1L, result.previous?.id)
        assertNull(result.next)
    }

    @Test
    fun `单篇文章两向都为空`() {
        val result = resolveArticleCollectionNeighbors(listOf(item(7)), 7)
        assertEquals(0, result.position)
        assertEquals(1, result.total)
        assertNull(result.previous)
        assertNull(result.next)
    }

    @Test
    fun `当前文章不在文集里时不臆测邻居`() {
        val result = resolveArticleCollectionNeighbors(listOf(item(1), item(2)), 999)
        assertNull(result.position)
        assertEquals(2, result.total)
        assertNull(result.previous)
        assertNull(result.next)
    }

    @Test
    fun `过滤无效id与重复项后顺序仍正确`() {
        val articles = listOf(item(0), item(10), item(10), item(20), item(30))
        val result = resolveArticleCollectionNeighbors(articles, 20)
        assertEquals(1, result.position)
        assertEquals(3, result.total)
        assertEquals(10L, result.previous?.id)
        assertEquals(30L, result.next?.id)
    }

    @Test
    fun `空文集返回空结果`() {
        val result = resolveArticleCollectionNeighbors(emptyList(), 1)
        assertNull(result.position)
        assertEquals(0, result.total)
        assertNull(result.previous)
        assertNull(result.next)
    }
}
