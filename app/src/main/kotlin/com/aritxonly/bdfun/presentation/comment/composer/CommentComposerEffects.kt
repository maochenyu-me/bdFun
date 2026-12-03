package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.*
import com.aritxonly.bdfun.feature.comment.application.CommentComposerStateHolder
import com.aritxonly.bdfun.input.DismissOnBlank
import kotlinx.coroutines.delay

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun CommentComposerEffects(
    page: VideoPagePresentationState, controller: CommentComposerStateHolder, actions: CommentComposerActions,
    imagePickerOpen: Boolean,
) {
    // 先消费请求，延迟聚焦期间不要改动 key；保留原 60ms 和重复请求幂等规则。
    LaunchedEffect(controller, page.requestReplyFocus) {
        val tick = page.requestReplyFocus
        if (tick == 0 || tick == page.consumedReplyFocus) return@LaunchedEffect
        page.consumedReplyFocus = tick
        delay(60)
        actions.focusReply()
    }
    LaunchedEffect(controller, page.dismissReply) {
        val tick = page.dismissReply
        if (tick == 0 || tick == page.consumedDismissReply) return@LaunchedEffect
        page.consumedDismissReply = tick
        // 点空白处和返回键都先收起展开的输入框。
        actions.exit()
    }
    // 按回复对象记忆草稿（issue #144）：同一个视频里给 A 打了一半，转去回 B 再回来回 A，
    // 输入框要把上次对 A 写的内容捞回来。
    val targetName = page.replyTarget.name
    val targetMid = page.replyTarget.mid
    val targetRoot = page.replyTarget.root
    val targetParent = page.replyTarget.parent
    LaunchedEffect(controller, targetName, targetMid, targetRoot, targetParent) {
        controller.bindTarget(if (targetName != null) "$targetRoot:$targetParent:$targetMid" else "root")
    }
    // 键盘可见时按返回，事件先被输入法吃掉，BackHandler 收不到：所以监听「键盘由显示变隐藏」，
    // 在编辑中时等价于按了返回，直接整体退出输入栏。
    val imeVisible = WindowInsets.isImeVisible
    var wasImeVisible by remember { mutableStateOf(imeVisible) }
    LaunchedEffect(imeVisible, page.replyEditing) {
        if (wasImeVisible && !imeVisible && page.replyEditing && !controller.state.value.showEmoji && !controller.state.value.showMentionPicker && !imagePickerOpen) actions.exit()
        wasImeVisible = imeVisible
    }
    // 已收起时再返回，退出当前回复对象。
    androidx.activity.compose.BackHandler(enabled = page.replyEditing || page.replyTarget.name != null) {
        actions.exit()
    }
    DismissOnBlank(page.replyEditing && !imagePickerOpen) { actions.exit() }
    DisposableEffect(controller, page) { onDispose { page.replyEditing = false } }
}
