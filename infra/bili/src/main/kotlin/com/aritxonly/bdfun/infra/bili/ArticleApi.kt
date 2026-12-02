// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 专栏接口分片。
 *
 * 端点与参数对齐 BiliPai 的 `ArticleApi`：
 * - 详情 `/x/article/view`（WBI 签名）
 * - 互动状态 `/x/article/viewinfo`（WBI 签名）
 * - 点赞 `/x/article/like`，收藏 `/x/article/favorites/add|del`
 * - 文集 `/x/article/list/web/articles`
 * - 专栏收藏 `/x/polymer/web-dynamic/v1/opus/feed/fav`
 *
 * 这里只负责请求与信封校验；字段解析放 `mapper/ArticleMapper`。
 * 不改既有 `BiliApi`（3758 行），避免上游合并冲突。
 */

private const val ARTICLE_VIEW_PATH = "/x/article/view"
private const val ARTICLE_VIEW_INFO_PATH = "/x/article/viewinfo"
private const val ARTICLE_LIKE_PATH = "/x/article/like"
private const val ARTICLE_FAVORITE_ADD_PATH = "/x/article/favorites/add"
private const val ARTICLE_FAVORITE_DEL_PATH = "/x/article/favorites/del"
private const val ARTICLE_COLLECTION_PATH = "/x/article/list/web/articles"
private const val ARTICLE_FAVORITE_FEED_PATH = "/x/polymer/web-dynamic/v1/opus/feed/fav"

/** 读取专栏详情原始信封；失败交给上层映射成 Outcome。 */
internal suspend fun BiliApiContext.articleView(articleId: Long): JSONObject = withContext(Dispatchers.IO) {
    dataRequest(
        ARTICLE_VIEW_PATH,
        mapOf(
            "id" to articleId.toString(),
            "gaia_source" to "main_web",
            "web_location" to "333.976",
        ),
        signed = true,
    )
}

internal suspend fun BiliApiContext.articleViewInfo(articleId: Long): JSONObject = withContext(Dispatchers.IO) {
    dataRequest(
        ARTICLE_VIEW_INFO_PATH,
        mapOf(
            "id" to articleId.toString(),
            "mobi_app" to "pc",
            "from" to "web",
            "gaia_source" to "main_web",
        ),
        signed = true,
    )
}

/** 文集详情。 */
internal suspend fun BiliApiContext.articleCollection(collectionId: Long): JSONObject = withContext(Dispatchers.IO) {
    dataRequest(
        ARTICLE_COLLECTION_PATH,
        mapOf(
            "id" to collectionId.toString(),
            "web_location" to "333.1400",
        ),
    )
}

/** 专栏收藏页（opus fav）。 */
internal suspend fun BiliApiContext.articleFavoriteFeed(page: Int): JSONObject = withContext(Dispatchers.IO) {
    dataRequest(
        ARTICLE_FAVORITE_FEED_PATH,
        mapOf(
            "page_size" to "20",
            "page" to page.toString(),
        ),
    )
}

/** 点赞：专栏本身。返回空信封就够，业务码由 dataRequest 校验。 */
internal suspend fun BiliApiContext.articleLike(articleId: Long, liked: Boolean): Unit = withContext(Dispatchers.IO) {
    dataRequest(
        ARTICLE_LIKE_PATH,
        mapOf(
            "id" to articleId.toString(),
            "type" to if (liked) "1" else "2",
            "csrf" to csrf,
        ),
        method = "POST",
    )
    Unit
}

/** 动态专栏点赞：有 dyn_id_str 时走动态接口（对齐 BiliPai）。 */
internal suspend fun BiliApiContext.thumbDynamic(dynamicId: String, liked: Boolean): Unit = withContext(Dispatchers.IO) {
    dataRequest(
        "/x/dynamic/feed/dyn/thumb",
        mapOf("dyn_id_str" to dynamicId, "up" to if (liked) "1" else "2"),
        method = "POST",
    )
    Unit
}

/** 收藏 / 取消收藏。 */
internal suspend fun BiliApiContext.articleFavorite(articleId: Long, favorited: Boolean): Unit =
    withContext(Dispatchers.IO) {
        dataRequest(
            if (favorited) ARTICLE_FAVORITE_ADD_PATH else ARTICLE_FAVORITE_DEL_PATH,
            mapOf(
                "id" to articleId.toString(),
                "csrf" to csrf,
            ),
            method = "POST",
        )
        Unit
    }