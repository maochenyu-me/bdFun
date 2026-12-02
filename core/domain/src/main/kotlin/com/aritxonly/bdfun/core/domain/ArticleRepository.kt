// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.article.*

/** 专栏只读仓储。实现放 infra:bili，feature 只看到这个接口。 */
interface ArticleRepository {
    suspend fun detail(articleId: Long): Outcome<ArticleDetail>
    suspend fun interaction(articleId: Long): Outcome<ArticleInteraction>
    suspend fun collection(collectionId: Long): Outcome<ArticleCollectionDetail>
    suspend fun favoriteArticles(page: Int): Outcome<ArticleFavoritePage>
    suspend fun search(keyword: String, page: Int, order: String, categoryId: Int): Outcome<List<SearchArticleItem>>
}

/** 专栏写操作。oid/type 规则由 core:domain 的纯函数决定，不在这里猜。 */
interface ArticleActionsRepository {
    suspend fun like(articleId: Long, dynamicId: String, liked: Boolean): Outcome<Unit>
    suspend fun favorite(articleId: Long, favorited: Boolean): Outcome<Unit>
}

/**
 * 专栏评论区身份。
 *
 * 与 BiliPai 对齐：专栏评论的 oid 是**文章 id**、type = 12（不是动态 type 17）。
 * BiliPai `ArticleComments` 构造的 basic 就是 `comment_id_str = articleId, comment_type = 12`，
 * 之前的 dyn_id/type 17 会拿到动态评论或空列表。
 */
data class ArticleCommentTarget(val oid: String, val type: Int = 12)

fun articleCommentTarget(articleId: Long, dynamicId: String): ArticleCommentTarget =
    ArticleCommentTarget(articleId.toString(), 12)
