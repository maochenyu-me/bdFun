package com.aritxonly.bdfun.core.navigation

import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.feed.FeedItem

sealed interface Route {
    data class MessageInbox(val pageType: Int, val title: String) : Route
    data class MessageTools(val kind: String, val id: String = "", val type: Int = 0, val count: Int = 0,
        val navigation: com.aritxonly.bdfun.core.model.message.MessageNavigation = com.aritxonly.bdfun.core.model.message.MessageNavigation()) : Route
    data class Video(
        val bvid: String, val aid: Long = 0, val snapshot: VideoItem? = null,
        val fromVideoPage: Boolean = false,
        val commentRoot: Long = 0, val commentTarget: Long = 0, val seekMs: Long = 0,
        /** PGC 入口：ep_id 决定播放源与评论区身份；普通稿件为 0。 */
        val epId: Long = 0, val seasonId: Long = 0,
    ) : Route
    data class Space(val mid: Long) : Route
    data class Feed(
        val id: String, val snapshot: FeedItem? = null,
        /** 动态评论定位：消息中心点「评论被点赞/回复」时要滚到对应楼并闪灰。 */
        val commentRoot: Long = 0, val commentTarget: Long = 0,
    ) : Route
    // [本地修改] 专栏阅读页入口；上游合并时保留这个分支。
    data class Article(
        val articleId: Long,
        /** opus / 动态专栏的 id_str：非空时点赞走动态接口、评论 oid 用它。 */
        val dynamicId: String = "",
        /** 卡片快照标题，加载中先显示，避免空白。 */
        val title: String = "",
    ) : Route
    data class PrivateChat(
        val talkerId: Long, val sessionType: Int = 1, val name: String = "", val avatar: String = "",
        val unread: Int = 0, val maxSeqno: Long = 0,
    ) : Route
}
