// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem
import com.aritxonly.bdfun.core.model.article.ArticleContentBlock

/**
 * 正文大纲（目录）的纯业务策略。
 *
 * 与 BiliPai `ArticleOutlinePolicy` 同一口径：只取 Heading 块，
 * 记下它在正文块列表里的下标，跳转时按「正文首项 + 块下标」定位。
 */
data class ArticleOutlineEntry(
    /** 该标题在正文块列表中的下标。 */
    val blockIndex: Int,
    val title: String,
)

/**
 * 从正文块里抽出标题目录。
 *
 * 标题文字优先用纯文本；纯文本为空时退到富文本 spans 拼接，
 * 再压缩连续空白，避免解析出来的标题里夹着换行把目录撑开。
 */
fun buildArticleOutline(blocks: List<ArticleContentBlock>): List<ArticleOutlineEntry> =
    blocks.mapIndexedNotNull { index, block ->
        val heading = block as? ArticleContentBlock.Heading ?: return@mapIndexedNotNull null
        val raw = heading.text.ifBlank { heading.spans.joinToString("") { it.text } }
        val title = raw.replace(WHITESPACE, " ").trim()
        title.takeIf { it.isNotBlank() }?.let { ArticleOutlineEntry(index, it) }
    }

private val WHITESPACE = Regex("\\s+")

/**
 * 滚动位置对应的「当前章节」标题块下标。
 *
 * @param entries 大纲条目（按 blockIndex 升序）
 * @param visibleBlockIndex 视口顶部正在显示的正文块下标
 * @return 不超过该块位置的最后一个标题；在第一个标题之前时为 null
 */
fun resolveArticleOutlineCurrentBlock(
    entries: List<ArticleOutlineEntry>,
    visibleBlockIndex: Int,
): Int? = entries.lastOrNull { it.blockIndex <= visibleBlockIndex }?.blockIndex

/**
 * 大纲条目在评论列表里的绝对位置。
 *
 * 专栏页把正文放在评论列表的 header 里：`正文首项下标 + 块下标`。
 * 下标越界返回 null，避免把列表滚到不存在的位置。
 */
fun resolveArticleOutlineListIndex(
    entry: ArticleOutlineEntry,
    bodyHeaderIndex: Int,
    blockCount: Int,
): Int? = entry.blockIndex
    .takeIf { it in 0 until blockCount }
    ?.let { bodyHeaderIndex + it }

/**
 * 当前文章在文集列表里的下标（用于「定位正在阅读」）。
 *
 * 与上下篇导航同一份过滤规则（丢无效 id、按 id 去重），保证两处算出来的位置一致。
 */
fun resolveArticleCollectionItemIndex(
    articles: List<ArticleCollectionItem>,
    currentArticleId: Long,
): Int? {
    val valid = articles.filter { it.id > 0L }.distinctBy { it.id }
    val index = valid.indexOfFirst { it.id == currentArticleId }
    return index.takeIf { it >= 0 }
}
