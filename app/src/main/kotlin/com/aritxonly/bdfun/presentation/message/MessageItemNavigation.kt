package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.navigateToVideoAtComment
import com.aritxonly.bdfun.navigateToFeed
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.bdfun.core.model.message.MessageItem
import kotlinx.coroutines.launch
import com.aritxonly.bdfun.feature.message.application.MessageOpenTarget
import com.aritxonly.bdfun.feature.message.application.messageOpenTarget

private val messageDynamicPathPattern = Regex("(?:dynamic|opus)/([0-9]+)")
private val messageDynamicHostPattern = Regex("(?:t\\.bilibili\\.com|bilibili\\.com/opus)/([0-9]+)")

/**
 * 从消息里找动态 id。
 *
 * 动态评论的回复/点赞消息经常没有 aid/bvid，只在 native_uri 里带动态链接；
 * 早先只认 `dynamic|opus/数字`，其他写法会被判成「没有可打开的视频」。
 */
private fun messageDynamicId(item: MessageItem): String? {
    val uri = android.net.Uri.parse(item.nativeUri)
    val uriType = uri.getQueryParameter("type") ?: uri.getQueryParameter("comment_type")
    return messageDynamicPathPattern.find(item.nativeUri)?.groupValues?.getOrNull(1)
        ?: messageDynamicHostPattern.find(item.nativeUri)?.groupValues?.getOrNull(1)
        ?: uri.getQueryParameter("dynamic_id")
        // 部分链接把动态 id 放在 oid 里，同时 comment_type/type=17。
        ?: uri.getQueryParameter("oid")?.takeIf { uriType == "17" }
        // 有的动态消息只把动态 id 放在 navigation.aid 里（新动态 id 是 64 位，不会和 av 号混淆）。
        ?: item.aid.takeIf { it > Int.MAX_VALUE.toLong() }?.toString()
}

internal fun openMessageItem(
    item: MessageItem, kind: MessageFeedKind,
    controller: com.aritxonly.bdfun.feature.message.application.MessageFeedStateHolder,
    scope: kotlinx.coroutines.CoroutineScope, context: android.content.Context,
) {
    com.aritxonly.bdfun.data.LogCollector.record(
        "MSGOPEN",
        "id=${item.id} business=${item.businessId} aid=${item.aid} bvid=${item.bvid} " +
            "root=${item.rootRpid} target=${item.targetRpid} source=${item.sourceRpid} " +
            "uri=${item.nativeUri} kind=$kind",
    )
    val target = messageOpenTarget(item, kind)
    val dynamicId = messageDynamicId(item)
    // 动态评论的回复/点赞消息常常没有 aid/bvid：只要能从链接里认出动态，就走动态详情，不再报「没有视频」。
    if (target == MessageOpenTarget.Feed ||
        (target == MessageOpenTarget.MissingVideo && dynamicId != null)
    ) {
        if (dynamicId.isNullOrBlank()) {
            context.showToast("这条消息未提供可打开的动态链接")
            return
        }
        scope.launch {
            try {
                val dynamic = when (val result = controller.dynamic(dynamicId)) {
                    is Outcome.Success -> result.value ?: error("动态已删除或暂不可用")
                    is Outcome.Failure -> error(result.error.messageOr("动态加载失败"))
                }
                // 动态评论的点赞/回复也要定位到具体楼层，而不是只打开动态详情。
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
                navigateToFeed(context, dynamic, commentRoot = root, commentTarget = focus)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { context.showToast(e.message ?: "动态加载失败") }
        }
        return
    }
    if (target == MessageOpenTarget.MissingVideo) {
        context.showToast("这条消息没有可打开的视频")
        return
    }
    target as MessageOpenTarget.Video
    navigateToVideoAtComment(
        context = context,
        aid = item.aid,
        bvid = item.bvid,
        title = item.title,
        rootRpid = target.rootRpid,
        targetRpid = target.targetRpid,
        seekMs = item.seekMs,
    )
}
