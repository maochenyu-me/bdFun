package com.aritxonly.bdfun.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import kotlinx.coroutines.launch

@Composable
internal fun CommentScreen(
    request: CommentScreenRequest, onBack: () -> Unit,
    layout: CommentScreenLayout = CommentScreenLayout(), header: CommentScreenHeader? = null,
    showCommentCount: Boolean = true,
    // [本地新增] 外部列表状态：专栏大纲需要按块位置滚动，由调用方持有。上游合并时保留。
    listState: androidx.compose.foundation.lazy.LazyListState? = null,
) {
    val runtime = rememberCommentPageRuntime(request, listState)
    CommentPageEffects(runtime, layout)
    if (layout.insets.scrollTop) RegisterScrollTop(runtime.listState, "comment")
    if (layout.trackBackProgress) TrackTeakPageScroll(runtime.listState)
    if (!layout.bare) BackHandler(onBack = onBack)
    val fullscreenThreadVisible = LocalFullscreenCommentPanel.current &&
        LocalVideoPageState.current.commentThreadVisible
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (fullscreenThreadVisible) 0f else 1f },
        ) {
            CommentPageList(runtime, layout, header, showCommentCount)
        }
        CommentMenu(runtime.menu, LocalVideoPageState.current.dependencies.comments.session.value?.mid ?: 0L)
        CommentPageThread(runtime, layout)
    }
}

@Composable
private fun CommentPageList(
    runtime: CommentPageRuntime, layout: CommentScreenLayout, header: CommentScreenHeader?, showCommentCount: Boolean,
) {
    val state by key(runtime.list) { runtime.list.state.collectAsState() }
    val ui = runtime.ui
    CommentListView(
        state = CommentListViewState(state.items, state.total, state.loading, state.loadingMore, state.end,
            state.error?.messageOr("评论加载失败"), state.query.sortHot, ui.highlightRpid, ui.disliked,
            ui.flashSeq),
        // [合并] 保留本地的 CommentInsetPolicy 封装（immersiveStatusBar + skipStatusInset），
        // 同时接上上游新增的 showCommentCount 与 horizontalPadding。
        layout = CommentListViewLayout(layout.bare, runtime.request.title, layout.topInset,
            layout.bottomPadding, layout.showLoading, header, layout.flatList, layout.compactHeaderSpacing,
            layout.insets.immersiveStatusBar, layout.insets.skipStatusInset, showCommentCount),
        actions = CommentListViewActions(
            onSort = { runtime.scope.launch { runtime.list.reset(state.query.copy(sortHot = !state.query.sortHot)) } },
            onLike = runtime::toggleLike,
            onDislike = { ui.disliked[it.rpid] = ui.disliked[it.rpid] != true },
            onReply = runtime::startReply,
            onMenu = { item, state, point -> runtime.menu.open(item, state, point) },
            onOpenReplies = runtime::openReplySheet,
            repliesCollapsed = ui::allRepliesCollapsed,
            onToggleAllReplies = ui::toggleAllReplies,
            isRepliesCollapsed = ui::isRepliesCollapsed,
            onToggleReplies = ui::toggleReplies,
        ),
        listState = runtime.listState,
    )
}
