package com.aritxonly.bdfun.feature.message.application

import com.aritxonly.bdfun.core.model.message.MessageItem

internal sealed interface MessageOpenTarget {
    data class Feed(val id: String?, val rootRpid: Long, val targetRpid: Long) : MessageOpenTarget
    data object MissingVideo : MessageOpenTarget
    data class Video(val rootRpid: Long, val targetRpid: Long) : MessageOpenTarget
}

internal fun messageOpenTarget(item: MessageItem, kind: MessageFeedKind): MessageOpenTarget {
    val looksLikeVideo = item.aid in 1L..9_999_999_999L
    val dynamicId = messageDynamicLinkId(item.nativeUri)
    val feedBusiness = item.businessId != 0 && item.businessId != 1
    val focus = if (kind == MessageFeedKind.Like) {
        item.targetRpid.takeIf { it > 0L } ?: item.sourceRpid
    } else {
        item.targetRpid.takeIf { it > 0L }
            ?: item.sourceRpid.takeIf { it > 0L }
            ?: item.rootRpid
    }
    val root = item.rootRpid.takeIf { it > 0L }
        ?: item.targetRpid.takeIf { it > 0L }
        ?: focus
    if (dynamicId != null || (feedBusiness && !looksLikeVideo)) {
        val feedId = dynamicId ?: item.aid.takeIf { it > Int.MAX_VALUE }?.toString()
        return MessageOpenTarget.Feed(feedId, root, focus)
    }
    if (item.aid <= 0L && item.bvid.isBlank()) return MessageOpenTarget.MissingVideo
    return MessageOpenTarget.Video(root, focus)
}

private val dynamicPath = Regex(
    "^(?:bilibili://(?:dynamic|opus)/(?:detail/)?|https?://(?:(?:www\\.|m\\.)?bilibili\\.com/opus/|t\\.bilibili\\.com/))([0-9]+)(?=[/?#]|$)",
    RegexOption.IGNORE_CASE,
)

private fun messageDynamicLinkId(link: String): String? {
    dynamicPath.find(link)?.groupValues?.get(1)?.let { return it }
    val query = link.substringBefore('#').substringAfter('?', "").split('&')
    fun parameter(key: String) = query.firstOrNull { it.substringBefore('=') == key }
        ?.substringAfter('=', "")
    fun numeric(key: String) = parameter(key)?.takeIf { it.toLongOrNull()?.let { id -> id > 0 } == true }
    return numeric("dynamic_id") ?: numeric("oid").takeIf {
        (parameter("type") ?: parameter("comment_type")) == "17"
    }
}
