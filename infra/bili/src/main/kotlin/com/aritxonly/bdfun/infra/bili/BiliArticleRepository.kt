// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.ArticleActionsRepository
import com.aritxonly.bdfun.core.domain.ArticleRepository
import com.aritxonly.bdfun.infra.bili.mapper.mapArticleCollectionDetail
import com.aritxonly.bdfun.infra.bili.mapper.mapArticleDetail
import com.aritxonly.bdfun.infra.bili.mapper.mapArticleFavoritePage
import com.aritxonly.bdfun.infra.bili.mapper.mapArticleInteraction
import com.aritxonly.bdfun.infra.bili.mapper.mapSearchArticles

/** 专栏只读仓储。所有网络都在 IO 上，协程取消由 biliOutcome 原样抛出。 */
class BiliArticleRepository(private val backend: BiliBackend) : ArticleRepository {
    private val api get() = backend.api

    override suspend fun detail(articleId: Long) = biliOutcome {
        mapArticleDetail(api.articleView(articleId), articleId)
    }

    override suspend fun interaction(articleId: Long) = biliOutcome {
        mapArticleInteraction(api.articleViewInfo(articleId))
    }

    override suspend fun collection(collectionId: Long) = biliOutcome {
        mapArticleCollectionDetail(api.articleCollection(collectionId))
    }

    override suspend fun favoriteArticles(page: Int) = biliOutcome {
        mapArticleFavoritePage(api.articleFavoriteFeed(page))
    }

    override suspend fun search(keyword: String, page: Int, order: String, categoryId: Int) = biliOutcome {
        // 走独立分片 searchArticles（infra:bili/SearchApi.kt），不复制搜索逻辑。
        api.searchArticles(keyword, page, order, categoryId)
    }
}

/** 专栏写操作：点赞 / 收藏。csrf 由 CookieJar 提供。 */
class BiliArticleActionsRepository(private val backend: BiliBackend) : ArticleActionsRepository {
    private val api get() = backend.api

    override suspend fun like(articleId: Long, dynamicId: String, liked: Boolean) = biliOutcome {
        if (dynamicId.isNotBlank()) {
            // 动态专栏：点赞走动态接口，与 BiliPai 的 ArticleRepository.setLike 一致。
            api.thumbDynamic(dynamicId, liked)
        } else {
            api.articleLike(articleId, liked)
        }
    }

    override suspend fun favorite(articleId: Long, favorited: Boolean) = biliOutcome {
        api.articleFavorite(articleId, favorited)
    }
}