// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem

/**
 * 文集上下篇导航的纯业务策略。
 *
 * 与 BiliPai `ArticleCollectionNavigationPolicy` 同一口径：
 * 上下篇按**文集接口返回的顺序**判定，不是按文章 id 大小（id 与阅读顺序无关）；
 * 到边界时返回 null 而不是回绕，界面据此禁用按钮并提示「已是第一篇/最后一篇」。
 */
data class ArticleCollectionNeighbors(
    /** 当前篇在文集中的下标（从 0 开始）；当前文章不在文集里时为 null。 */
    val position: Int?,
    /** 文集总篇数。 */
    val total: Int,
    val previous: ArticleCollectionItem?,
    val next: ArticleCollectionItem?,
)

/**
 * 计算当前文章的上下篇。
 *
 * @param articles 文集接口返回的文章列表（顺序即阅读顺序，可能含无效 id）
 * @param currentArticleId 当前正在阅读的文章 id
 * @return 当前篇位置与相邻文章；文集为空或当前篇不在其中时 position 为 null
 */
fun resolveArticleCollectionNeighbors(
    articles: List<ArticleCollectionItem>,
    currentArticleId: Long,
): ArticleCollectionNeighbors {
    // 过滤掉无效 id 与重复项，避免文集里夹带 0 或重复条目时把上下篇算错。
    val valid = articles.filter { it.id > 0L }.distinctBy { it.id }
    val index = valid.indexOfFirst { it.id == currentArticleId }
    if (index < 0) {
        return ArticleCollectionNeighbors(position = null, total = valid.size, previous = null, next = null)
    }
    return ArticleCollectionNeighbors(
        position = index,
        total = valid.size,
        previous = valid.getOrNull(index - 1),
        next = valid.getOrNull(index + 1),
    )
}
