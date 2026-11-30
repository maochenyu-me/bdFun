package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun CommentThreadDialog(
    content: ThreadSheetContent, layout: ThreadSheetLayout, transient: CommentThreadPresentationStateHolder,
    listState: androidx.compose.foundation.lazy.LazyListState,
    focusRequester: FocusRequester, callbacks: ThreadSheetCallbacks,
    animationsEnabled: Boolean = true,
) {
    val render = CommentThreadRender(content, layout, transient, listState, focusRequester, callbacks)
    // 楼中楼自己的图片查看器状态：列表里的缩略图只负责发起请求。
    val viewer = remember { PhotoViewerStateHolder() }
    var viewerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(viewer.request) {
        if (viewer.request != null) {
            viewerVisible = true
        } else {
            // 退场形变约 200ms，等它播完再移除全屏覆盖层。
            delay(320)
            viewerVisible = false
        }
    }
    // 全屏评论面板自己就是最上层：楼中楼直接铺满面板，和主评论区同一条动画。
    if (LocalFullscreenCommentPanel.current) {
        CommentThreadLayer(render, viewer, animationsEnabled)
        return
    }
    // 页面内覆盖层：几何和原来的独立窗口逐值一致（顶边贴播放器底边、底边到屏幕底）。
    // 换成同层后 Tab 条 / 回复条才盖得住，面板也不会再比播放器慢一帧。
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val rect = rememberCommentThreadPanelRect(
            layout = layout,
            containerWidthPx = with(density) { maxWidth.roundToPx() },
            containerHeightPx = with(density) { maxHeight.roundToPx() },
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(rect.x, rect.y) }
                .size(
                    width = with(density) { rect.width.toDp() },
                    height = with(density) { rect.height.toDp() },
                )
                .clipToBounds()
                // 面板区域的空白点击不能再落到下面的评论列表：原来的窗口天然挡住，覆盖层要自己兜住。
                .clickable(interactionSource = null, indication = null) {},
        ) {
            CommentThreadLayer(render, viewer, animationsEnabled)
        }
    }
    // 大图仍单独放在铺满屏幕的窗口里：楼中楼面板本身不改变几何，
    // 查看器与主评论区一致（缩略图 bounds 本来就是屏幕坐标）。
    if (viewerVisible) {
        Dialog(
            onDismissRequest = viewer::close,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnClickOutside = false,
            ),
        ) {
            ConfigureFullscreenViewerWindow()
            PhotoViewerRoot(animationsEnabled = animationsEnabled, state = viewer) {
                Box(Modifier.fillMaxSize())
            }
        }
    }
}

/** 楼中楼内容本体：全屏评论面板与页面覆盖层共用同一份，外观不分叉。 */
@Composable
private fun CommentThreadLayer(
    render: CommentThreadRender,
    viewer: PhotoViewerStateHolder,
    animationsEnabled: Boolean,
) {
    PhotoViewerRoot(animationsEnabled = animationsEnabled) {
        CompositionLocalProvider(LocalPhotoViewer provides viewer) {
            Box(modifier = Modifier.fillMaxSize()) {
                CommentThreadContent(render)
                CommentThreadComposer(
                    render.transient, render.layout.imeVisible, render.layout.navBottom,
                    render.focusRequester, render.content.sending, render.content.sendError, render.callbacks.onSend,
                )
            }
        }
    }
}

/** 全屏、无遮罩、无窗口动画：查看器自己负责背景与形变。 */
@Composable
private fun ConfigureFullscreenViewerWindow() {
    val view = androidx.compose.ui.platform.LocalView.current
    val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
    androidx.compose.runtime.SideEffect {
        window?.setDimAmount(0f)
        window?.setWindowAnimations(0)
        val lp = window?.attributes ?: return@SideEffect
        lp.gravity = android.view.Gravity.TOP or android.view.Gravity.START
        lp.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT
        lp.height = android.view.ViewGroup.LayoutParams.MATCH_PARENT
        lp.x = 0
        lp.y = 0
        window.attributes = lp
    }
}
