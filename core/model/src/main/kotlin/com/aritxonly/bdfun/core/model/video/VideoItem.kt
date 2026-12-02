package com.aritxonly.bdfun.core.model.video

data class VideoItem(
    val bvid: String,
    val aid: Long,
    val title: String,
    val cover: String,
    val ownerName: String,
    val ownerFace: String,
    val ownerMid: Long,
    val play: Long,
    val danmaku: Long,
    val duration: Int,
    val pubdate: Long,
    val extras: VideoItemExtras = VideoItemExtras(),
) {
    val cid get() = extras.cid
    val reason get() = extras.reason
    val isFollowed get() = extras.isFollowed
    val startPositionMs get() = extras.startPositionMs
    val categoryName get() = extras.categoryName
    val recommendationTrackId get() = extras.recommendationTrackId
    val appRecommendation get() = extras.appRecommendation
    val dislikeReasons get() = extras.dislikeReasons
    val isCharge get() = extras.isCharge
    // [本地新增] 合作/联合投稿，用于封面角标；上游合并时保留。
    val isCooperation get() = extras.isCooperation
    // [本地新增] 付费/互动/竖屏等状态角标（对齐 BiliPai VideoStatusBadges）；上游合并时保留。
    val isPaid get() = extras.cardFlags.isPaid
    val isInteractive get() = extras.cardFlags.isInteractive
    val isVertical get() = extras.cardFlags.isVertical
    /** [本地新增] 专栏条目（历史/收藏里 bvid 为空的文章）；上游合并时保留。 */
    val articleId get() = extras.articleId
}

/** 列表来源/跳转与推荐扩展；不改变各字段的存储键与默认值。 */
data class VideoItemExtras(
    val cid: Long = 0L,
    val reason: String = "",
    val isFollowed: Boolean = false,
    /** 从「我的评论与弹幕」等入口跳转时，进入视频后直接定位到这个时间点。 */
    val startPositionMs: Long = 0L,
    val categoryName: String = "",
    val recommendationTrackId: String = "",
    val appRecommendation: Boolean = false,
    val dislikeReasons: List<RecommendationReason> = emptyList(),
    /** 包月充电专属视频：列表封面显示黄色「充电」标识。 */
    val isCharge: Boolean = false,
    /**
     * [本地新增] 合作/联合投稿视频；列表封面显示「合作」标识。
     * 仅当接口返回 `is_cooperation` / `is_union_video` / `rights.is_cooperation` 时才为 true，缺失一律 false。
     */
    val isCooperation: Boolean = false,
    /**
     * [本地新增] 付费/互动/竖屏等状态角标（对齐 BiliPai VideoStatusBadges）。
     * 收成子对象避免 VideoItemExtras 构造参数超过 12 个；上游合并时保留。
     */
    val cardFlags: VideoCardFlags = VideoCardFlags(),
    /** [本地新增] 专栏条目的 articleId；非 0 表示这不是视频，点击应进专栏阅读页。上游合并时保留。 */
    val articleId: Long = 0L,
)

/**
 * [本地新增] 视频卡片状态角标的扩展标志位（对齐 BiliPai）。
 * 仅当接口真实返回对应字段时为 true，缺失一律 false（不猜）。
 */
data class VideoCardFlags(
    /** 付费视频：`rights.pay > 0` 或 `rights.arc_pay > 0`。 */
    val isPaid: Boolean = false,
    /** 互动视频：`rights.is_stein_gate == 1`。 */
    val isInteractive: Boolean = false,
    /** 竖屏视频：`dimension.height > dimension.width`。 */
    val isVertical: Boolean = false,
)
