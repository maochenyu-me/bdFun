package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import com.aritxonly.bdfun.core.common.messageOr

/** 展开窗口继续跟随播放器底边，挂载、退场与原 220ms 减速动画保持一致。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun CommentThreadSheet(
    input: CommentThreadInput, viewport: CommentThreadViewport, navigation: CommentThreadNavigation,
    /** 和主评论区同一套左右留白：视频详情是平铺列表（4dp），其它入口 12dp。 */
    flatList: Boolean = false,
    animationsEnabled: Boolean = true,
) {
    val runtime = rememberCommentThreadRuntime(input)
    val state by key(runtime.controller) { runtime.controller.state.collectAsState() }
    val actions by key(runtime.actions) { runtime.actions.state.collectAsState() }
    val page = LocalVideoPageState.current
    val navBottom = rememberNavigationBarBottom()
    // 只有输入法真的占了高度才算「键盘弹起」：部分 ROM/模拟器会报 isImeVisible=true 但 inset 为 0，
    // 这时若按键盘态去掉导航栏留白，输入框会压到导航栏底下（楼中楼改成页内覆盖层后尤其明显）。
    val imeVisible = WindowInsets.isImeVisible &&
        WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val mount = remember { CommentThreadMountStateHolder() }
    LaunchedEffect(Unit) { mount.mounted = true }
    DisposableEffect(page, input.visible) {
        if (input.visible) page.commentThreadVisible = true
        onDispose { page.commentThreadVisible = false }
    }
    // 展开/关闭比原来慢 20%（220ms → 264ms），并换成更柔和的先快后慢曲线，
    // 收起时不会一下子"抽"走。
    val progress = rememberSmoothFloat(
        target = if (input.visible && mount.mounted) 1f else 0f,
        durationMs = 264f, easing = EaseOutSoft,
    )
    // 全屏评论面板里主评论区要在楼中楼完整退场后再回来，避免两层文字叠在一起。
    // 其它入口仍保留原来的 page 状态用途，只把动画存活期同步出去。
    SideEffect {
        page.commentThreadVisible = input.visible || progress > 0.005f
    }
    if (!input.visible && progress <= 0.005f) return
val allReplies = remember(input.replies, state.extra, state.deleted) {
        mergeThreadReplies(input.replies, state.extra, state.deleted)
    }
    CommentThreadEffects(runtime, input, viewport, allReplies, navigation)
    // 展开页里的根评论、回复行共用同一个高亮目标；定位失败时也能退化到根评论。
    androidx.compose.runtime.CompositionLocalProvider(
        LocalCommentFlashTarget provides CommentFlashTarget(
            runtime.transient.flashRpid, runtime.transient.flashSeq,
        ),
    ) {
    val targetRpid = runtime.transient.replyTarget?.rpid
    // 切到另一个回复对象时先把上一条草稿存好、再取回这一条上次写的内容（issue #144）。
    LaunchedEffect(runtime.transient, targetRpid) {
        if (targetRpid != null) runtime.transient.bindDraft(targetRpid)
    }
    CommentThreadDialog(
        content = ThreadSheetContent(input.comment, allReplies, state.extra.size, input.loading, input.end,
            input.sortHot, actions.sending, actions.sendError?.messageOr("发送失败，请重试")),
        layout = ThreadSheetLayout(progress, viewport.minTopPx, viewport.playerBottomDp, viewport.paneWidth, imeVisible, navBottom, flatList),
        transient = runtime.transient, listState = runtime.listState,
        focusRequester = runtime.focusRequester,
        callbacks = ThreadSheetCallbacks(navigation.onDismiss, navigation.onToggleSort, runtime::exitReply,
            { runtime.send(input, actions.sending) }, runtime::toggleLike),
        animationsEnabled = animationsEnabled,
    )
    }
    CommentThreadMenu(runtime, input)
}
