// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.model.article

/**
 * 专栏正文块。
 *
 * 解析发生在 `infra:bili` 的 mapper（presentation 禁止 org.json），
 * 展示层只消费这里的纯 Kotlin 结构。块的种类与 BiliPai 的对齐：
 * 标题 / 段落 / 引用 / 列表 / 代码 / 图片 / 链接卡。
 */
sealed interface ArticleContentBlock {
    data class Heading(val text: String, val spans: List<ArticleTextSpan> = emptyList()) : ArticleContentBlock
    data class Paragraph(val text: String, val spans: List<ArticleTextSpan> = emptyList()) : ArticleContentBlock
    data class Quote(val text: String, val spans: List<ArticleTextSpan> = emptyList()) : ArticleContentBlock
    data class ListBlock(val ordered: Boolean, val items: List<ListItem>) : ArticleContentBlock
    data class Code(val language: String, val content: String) : ArticleContentBlock
    data class Image(val url: String, val width: Int = 0, val height: Int = 0) : ArticleContentBlock
    data class MediaCard(val card: ArticleLinkCard) : ArticleContentBlock
}

/** 列表项：可能带内联富文本，也可能只是一段纯文本。 */
data class ListItem(val text: String, val spans: List<ArticleTextSpan> = emptyList())

/**
 * 正文里的一段富文本。
 *
 * [colorArgb] 用 ARGB 长整型而不是平台 Color：模型层不依赖 Compose。
 */
data class ArticleTextSpan(
    val text: String,
    val fontSizeSp: Int? = null,
    val colorArgb: Long? = null,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val strikethrough: Boolean = false,
    val link: String? = null,
)

/** 正文里的卡片（视频 / 番剧 / 直播 / 音乐 / 投票等），只保留展示需要的字段。 */
data class ArticleLinkCard(
    val kind: ArticleLinkCardKind,
    val title: String,
    val cover: String = "",
    /** 卡片指向的内容身份，点击时按 kind 分流。 */
    val targetId: String = "",
    val subtitle: String = "",
)

enum class ArticleLinkCardKind { Video, Bangumi, Live, Music, Vote, Goods, Unknown }

data class ArticleAuthor(val mid: Long = 0, val name: String = "", val face: String = "")

data class ArticleStats(
    val view: Long? = null,
    val like: Long? = null,
    val favorite: Long? = null,
    val reply: Long? = null,
    val share: Long? = null,
)

/** 文集（专栏合集）。 */
data class ArticleCollection(
    val id: Long = 0,
    val name: String = "",
    val imageUrl: String = "",
    val summary: String = "",
    val articlesCount: Int? = null,
)

data class ArticleCollectionItem(
    val id: Long = 0,
    val title: String = "",
    val summary: String = "",
    val cover: String = "",
    val view: Long? = null,
)

data class ArticleCollectionDetail(
    val collection: ArticleCollection = ArticleCollection(),
    val author: ArticleAuthor = ArticleAuthor(),
    val articles: List<ArticleCollectionItem> = emptyList(),
)

/** 专栏详情：阅读页的唯一数据源。 */
data class ArticleDetail(
    val articleId: Long,
    val title: String,
    val summary: String = "",
    val author: ArticleAuthor = ArticleAuthor(),
    val publishTimeText: String = "",
    val bannerUrl: String? = null,
    val blocks: List<ArticleContentBlock> = emptyList(),
    /** opus / 动态专栏的 id_str；非空时点赞走动态接口、评论 oid 用它。 */
    val dynamicId: String = "",
    val collection: ArticleCollection? = null,
    val stats: ArticleStats? = null,
)

/** 互动状态（登录后由 viewinfo 拉取）。 */
data class ArticleInteraction(
    val liked: Boolean = false,
    val favorited: Boolean = false,
    val stats: ArticleStats? = null,
)

/** 专栏收藏页的一条条目（opus fav 接口）。 */
data class ArticleFavoriteItem(
    val articleId: Long,
    val title: String,
    val subtitle: String = "",
    val cover: String = "",
)

/** 搜索到的专栏条目。 */
data class SearchArticleItem(
    val id: Long,
    val title: String,
    val description: String = "",
    val cover: String = "",
    val authorName: String = "",
    val publishTime: Long = 0,
    val categoryName: String = "",
    val view: Long = 0,
    val reply: Long = 0,
    val like: Long = 0,
)

/** 分页结果。 */
data class ArticleFavoritePage(val items: List<ArticleFavoriteItem> = emptyList(), val hasMore: Boolean = false)