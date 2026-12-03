package com.aritxonly.bdfun.core.model.feed

import com.aritxonly.bdfun.core.model.video.VideoItem

data class FeedItem(
    val id: String,
    val author: FeedItemAuthor,
    val time: String,
    val text: String,
    val images: List<String>,
    val video: VideoItem?,
    val counts: FeedCounts,
    val attachments: FeedAttachments = FeedAttachments(),
    /** 评论区 oid / type：动态接口的 basic.comment_id_str / comment_type。 */
    val commentOid: String = id,
    val commentType: Int = 17,
    val imageAspectRatios: Map<String, Double?> = emptyMap(),
) {
    val articleId get() = attachments.articleId
    val mentions get() = attachments.mentions
    val name get() = author.name
    val face get() = author.face
    val mid get() = author.mid
    val like get() = counts.like
    val comment get() = counts.comment
    val forward get() = counts.forward
    val liked get() = counts.liked
    val title get() = attachments.title
    val orig get() = attachments.orig
    val authorVip get() = author.authorVip
    val isCollection get() = attachments.isCollection
    val isCharge get() = attachments.isCharge
    // [本地新增] 动态 archive 角标原文（合作视频等），供封面角标显示；上游合并时保留。
    val archiveBadgeText get() = attachments.archiveBadgeText
    val pgcCover get() = attachments.pgc.cover
    val pgcTitle get() = attachments.pgc.title
    val pgcLabel get() = attachments.pgc.label
    val pgcSeasonId get() = attachments.pgc.seasonId
    val pgcEpId get() = attachments.pgc.episodeId
    val moduleTag get() = attachments.moduleTag
    val liveRecommendation get() = attachments.liveRecommendation
    val ipLocation get() = author.ipLocation
}

data class FeedItemAuthor(
    val name: String,
    val face: String,
    val mid: Long,
    /** 年度大会员 UP：只有这种 UP 的名字在动态卡片里显示粉色。 */
    val authorVip: Boolean = false,
    /** 动态发布 IP 属地（接口 `module_author.pub_location_text`）。 */
    val ipLocation: String = "",
)

data class FeedCounts(
    val like: Int,
    val comment: Int,
    val forward: Int,
    val liked: Boolean = false,
)

data class FeedAttachments(
    /** 专栏动态 articleId；非 0 时点击进专栏阅读页。 */
    val articleId: Long = 0L,
    val mentions: Map<String, Long> = emptyMap(),
    /** 专栏 / 图文 opus 的标题（正文仍放 [FeedItem.text]）。 */
    val title: String = "",
    /** 转发动态的原动态内容。 */
    val orig: FeedItem? = null,
    /** 合集 / UGC 合集视频，封面上显示「合集」小胶囊。 */
    val isCollection: Boolean = false,
    /** 包月充电专属视频，封面上显示黄色「充电」小胶囊。 */
    val isCharge: Boolean = false,
    /**
     * [本地新增] 动态 archive 服务端下发的角标原文（如「合作视频」「充电专属」）。
     * 动态接口没有合作布尔字段，只能靠这段原文；空串或默认「投稿视频」时 UI 不显示。
     */
    val archiveBadgeText: String = "",
    /** 番剧 / 电影 / 纪录片等 PGC 内容（动态 PGC 卡）。 */
    val pgc: FeedPgcInfo = FeedPgcInfo(),
    val moduleTag: String = "",
    val liveRecommendation: FeedLiveRecommendation? = null,
    val imageAspectRatios: Map<String, Double?> = emptyMap(),
)

data class FeedPgcInfo(
    val cover: String = "",
    val title: String = "",
    val label: String = "",
    val seasonId: Long = 0L,
    val episodeId: Long = 0L,
)
