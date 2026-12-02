// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.model.article.*
import org.json.JSONObject

/**
 * 专栏响应 → core:model。
 *
 * 字段名对齐 BiliPai 的 `ArticleModels`，三路正文输入在 `parseArticleContentBlocks` 里择优。
 */
internal fun mapArticleDetail(root: JSONObject, requestedId: Long): ArticleDetail {
    val opus = root.optJSONObject("opus")
    val structured = opus?.optJSONObject("content")?.optJSONArray("paragraphs")?.objects().orEmpty()
    val ops = root.optJSONArray("ops")?.objects().orEmpty()
    val blocks = parseArticleContentBlocks(structured, root.optString("content"), ops)

    val title = root.optString("title").ifBlank { opus?.optString("title").orEmpty() }
        .ifBlank { root.optString("summary") }
        .ifBlank { "专栏文章" }
    val summary = root.optString("summary").ifBlank {
        blocks.filterIsInstance<ArticleContentBlock.Paragraph>().firstOrNull()?.text.orEmpty()
    }
    val banner = listOf(
        root.optString("banner_url"),
        root.optJSONArray("origin_image_urls")?.optString(0).orEmpty(),
        root.optJSONArray("image_urls")?.optString(0).orEmpty(),
    ).firstOrNull { it.isNotBlank() }?.let(::normalizeImageUrl)

    val authorObj = root.optJSONObject("author")
    return ArticleDetail(
        articleId = root.l("id").takeIf { it > 0 } ?: requestedId,
        title = title,
        summary = summary,
        author = ArticleAuthor(
            mid = authorObj?.l("mid") ?: 0,
            name = authorObj?.s("name").orEmpty(),
            face = authorObj?.s("face")?.let(::normalizeImageUrl).orEmpty(),
        ),
        publishTimeText = formatPublishTime(root.l("publish_time")),
        bannerUrl = banner,
        blocks = blocks,
        dynamicId = root.s("dyn_id_str"),
        collection = root.optJSONObject("list")?.let(::mapArticleCollection),
        stats = mapArticleStats(root.optJSONObject("stats")),
    )
}

internal fun mapArticleInteraction(root: JSONObject): ArticleInteraction = ArticleInteraction(
    liked = root.optBoolean("like", false),
    favorited = root.optBoolean("favorite", false),
    stats = mapArticleStats(root.optJSONObject("stats")),
)

internal fun mapArticleCollection(info: JSONObject): ArticleCollection = ArticleCollection(
    id = info.l("id"),
    name = info.s("name"),
    imageUrl = info.s("image_url").let(::normalizeImageUrl),
    summary = info.s("summary"),
    articlesCount = info.optInt("articles_count", 0),
)

internal fun mapArticleCollectionDetail(root: JSONObject): ArticleCollectionDetail {
    val articles = root.optJSONArray("articles")?.objects().orEmpty().map { item ->
        ArticleCollectionItem(
            id = item.l("id"),
            title = item.s("title"),
            summary = item.s("summary"),
            cover = item.optJSONArray("image_urls")?.optString(0).orEmpty().let(::normalizeImageUrl),
            view = item.optJSONObject("stats")?.l("view"),
        )
    }
    return ArticleCollectionDetail(
        collection = root.optJSONObject("list")?.let(::mapArticleCollection) ?: ArticleCollection(),
        author = root.optJSONObject("author")?.let { a ->
            ArticleAuthor(a.l("mid"), a.s("name"), a.s("face").let(::normalizeImageUrl))
        } ?: ArticleAuthor(),
        articles = articles,
    )
}

internal fun mapArticleStats(stats: JSONObject?): ArticleStats? {
    if (stats == null) return null
    return ArticleStats(
        view = stats.optLongOrNull("view"),
        like = stats.optLongOrNull("like"),
        favorite = stats.optLongOrNull("favorite"),
        reply = stats.optLongOrNull("reply"),
        share = stats.optLongOrNull("share"),
    )
}

/** 专栏收藏（opus fav）：条目挂在 `data.items[]`，标题取正文首行。 */
internal fun mapArticleFavoritePage(root: JSONObject): ArticleFavoritePage {
    val items = root.optJSONArray("items")?.objects().orEmpty().mapNotNull { item ->
        val id = item.s("opus_id").trim().toLongOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
        val firstLine = item.s("content").lineSequence().firstOrNull()?.trim().orEmpty()
        val subtitle = listOf(
            item.optJSONObject("author")?.s("name").orEmpty(),
            item.s("publish_time"),
        ).filter { it.isNotBlank() }.joinToString(" · ")
        ArticleFavoriteItem(
            articleId = id,
            title = firstLine.ifBlank { "收藏的专栏" },
            subtitle = subtitle,
            cover = item.optJSONObject("cover")?.s("url").orEmpty().let(::normalizeImageUrl),
        )
    }
    return ArticleFavoritePage(items = items, hasMore = root.optBoolean("has_more", false) || items.size >= 20)
}

internal fun mapSearchArticles(root: JSONObject, cleanHtml: (String) -> String): List<SearchArticleItem> =
    root.optJSONArray("result")?.objects().orEmpty().mapNotNull { item ->
        val id = item.l("id").takeIf { it > 0 } ?: item.s("id").toLongOrNull()?.takeIf { it > 0 }
            ?: return@mapNotNull null
        val cover = item.optJSONArray("image_urls")?.optString(0).orEmpty()
            .ifBlank { item.s("pic") }
            .let { if (it.startsWith("//")) "https:$it" else it }
        SearchArticleItem(
            id = id,
            title = cleanHtml(item.s("title")),
            description = cleanHtml(item.s("desc")),
            cover = cover,
            authorName = item.s("author").ifBlank { item.s("name") },
            publishTime = item.optLongOrNull("pub_time") ?: 0,
            categoryName = item.optJSONObject("category")?.s("name").orEmpty(),
            view = item.optLongOrNull("view") ?: 0,
            reply = item.optLongOrNull("reply") ?: 0,
            like = item.optLongOrNull("like") ?: 0,
        )
    }

private fun JSONObject.optLongOrNull(key: String): Long? =
    if (has(key) && !isNull(key)) optLong(key, 0) else null

/** 专栏发布时间：接口给秒级时间戳，展示为 `yyyy-MM-dd`。 */
internal fun formatPublishTime(seconds: Long): String {
    if (seconds <= 0) return ""
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        .format(java.util.Date(seconds * 1000))
}