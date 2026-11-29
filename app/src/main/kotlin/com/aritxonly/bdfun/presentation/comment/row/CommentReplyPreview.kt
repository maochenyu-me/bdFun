package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.comment.CommentItem
import com.aritxonly.teak.common.theme.LocalTeakContentColors

@Composable
internal fun ReplyBlock(item: CommentItem, actions: CommentPreviewActions) {
    if (item.replyCount <= 0) return
    val replyBackground = LocalTeakContentColors.current.groupedBackground
    val preview = item.previewReplies.take(2)
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            // 与详情合集共用分组底色，避免透明叠色随父背景变化。
            .background(replyBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (actions.repliesCollapsed) {
            // 折叠态只留一行，点一下就地展开；想进楼中楼再点展开后的「共 N 条回复」。
            CommentPreviewCollapsedRow(item, actions.onToggleReplies)
            return@Column
        }
        preview.forEachIndexed { replyIndex, reply ->
            CommentPreviewRow(reply, actions)
            // 折叠回复之间多留 2dp，避免两条挤在一起。
            if (replyIndex != preview.lastIndex) {
                Spacer(Modifier.height(2.dp))
            }
        }

        // 只有确实还有没展示的回复时才需要「展开」；1、2 条全部露出时不再多余地显示。
        if (item.replyCount > preview.size) {
            CommentPreviewOpenLink(item, actions.onOpen)
        }
        CommentPreviewCollapseLink(actions.onToggleReplies)
    }
}
