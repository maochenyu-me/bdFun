package com.aritxonly.bdfun.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.comment.CommentItem
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.teak.common.interaction.blockTouches
import com.aritxonly.teak.common.theme.LocalTeakContentColors

private const val CommentReplyFoldDurationMs = 240

@Composable
internal fun ReplyBlock(item: CommentItem, actions: CommentPreviewActions) {
    if (item.replyCount <= 0) return
    val animate = LocalSettingsBindings.current.animationsEnabled
    val transition = updateTransition(!actions.repliesCollapsed, label = "comment-reply-preview")
    val progress = transition.animateFloat(
        transitionSpec = { if (animate) tween(CommentReplyFoldDurationMs) else snap() },
        label = "comment-reply-fold-progress",
    ) { if (it) 1f else 0f }
    // 全屏面板没有内容页的分组底色：浅色主题的 groupedBackground 是近白色，会在黑面板上糊成一块白斑。
    // 面板里改用和倍速/画质面板相同的半透明灰，和下面的输入框保持一致。
    val replyBackground = if (LocalFullscreenCommentPanel.current) {
        FullscreenCommentPanelFill
    } else {
        LocalTeakContentColors.current.groupedBackground
    }
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            // 非面板入口沿用分组底色，和详情合集保持一致，避免透明叠色随父背景变化。
            .background(replyBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (item.previewReplies.isNotEmpty()) {
            transition.AnimatedVisibility(
                visible = { it },
                modifier = Modifier.blockTouches(actions.repliesCollapsed),
                enter = if (animate) expandVertically(tween(CommentReplyFoldDurationMs), expandFrom = Alignment.Top) else EnterTransition.None,
                exit = if (animate) shrinkVertically(tween(CommentReplyFoldDurationMs), shrinkTowards = Alignment.Top) else ExitTransition.None,
            ) {
                Column {
                    item.previewReplies.take(2).forEachIndexed { index, reply ->
                        if (index > 0) Spacer(Modifier.height(2.dp))
                        CommentPreviewRow(reply, actions)
                    }
                }
            }
        }
        CommentPreviewLinks(item.replyCount, !actions.repliesCollapsed && item.replyCount <= 2 && item.previewReplies.size >= item.replyCount, actions) { progress.value }
    }
}
