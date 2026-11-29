package com.aritxonly.bdfun.ui

import androidx.compose.runtime.*
import com.aritxonly.bdfun.core.model.comment.CommentItem

/** 菜单、展开动画与短暂高亮跟随原评论组合的生命周期。 */
internal class CommentPagePresentationStateHolder {
    var consumedFocusKey by mutableStateOf("")
    var highlightRpid by mutableStateOf(0L)
    /** 高亮序号；同一条评论再次定位时也要重新闪烁。 */
    var flashSeq by mutableIntStateOf(0)
    var replySheetTarget by mutableStateOf<CommentItem?>(null)
    var replySheetVisible by mutableStateOf(false)
    var replySheetFocusRpid by mutableStateOf(0L)
    val disliked = mutableStateMapOf<Long, Boolean>()

    /**
     * 主评论区「折叠回复」的总开关：默认展开，保持原来的浏览习惯。
     * 折叠后每条一级评论只留一行「共 N 条回复」，点一下就地展开，不弹楼中楼。
     */
    var repliesCollapsed by mutableStateOf(false)
        private set
    /** 行级覆盖：true = 这一条已就地展开；空表示跟随总开关。 */
    private val rowExpanded = mutableStateMapOf<Long, Boolean>()

    fun isRepliesCollapsed(rpid: Long): Boolean = rowExpanded[rpid]?.let { !it } ?: repliesCollapsed

    fun allRepliesCollapsed(): Boolean = repliesCollapsed

    /** 总开关：切完清空行级覆盖，免得上一轮展开的楼层把折叠吃掉。 */
    fun toggleAllReplies() {
        repliesCollapsed = !repliesCollapsed
        rowExpanded.clear()
    }

    fun toggleReplies(rpid: Long) {
        if (rpid <= 0L) return
        rowExpanded[rpid] = isRepliesCollapsed(rpid)
    }

    /** 自己回复成功：这一楼必须可见，否则刚发的回复被折叠藏起来。 */
    fun expandReplies(rpid: Long) {
        if (rpid > 0L) rowExpanded[rpid] = true
    }
}
