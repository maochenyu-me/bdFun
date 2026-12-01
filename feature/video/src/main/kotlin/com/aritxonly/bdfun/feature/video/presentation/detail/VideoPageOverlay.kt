package com.aritxonly.bdfun.ui


import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.interaction.blockTouches
import com.aritxonly.teak.common.chrome.rememberManualProgress
import top.yukonga.miuix.kmp.blur.layerBackdrop

@Composable
fun androidx.compose.foundation.layout.BoxScope.VideoPageOverlay(
    layout: VideoActivityLayout, ui: VideoActivityPageStateHolder,
    pager: androidx.compose.foundation.pager.PagerState, host: VideoPageOverlayHost, slots: VideoPageOverlaySlots,
) {
    if (layout.pictureInPicture) return
    val page = host
    LaunchedEffect(layout.fullscreen) {
        if (layout.fullscreen) {
            page.dismissReply++
            ui.danmakuInputOpen.value = false
            // 全屏只放视频：竖屏评论面板此时必须让位，否则「全屏 + 面板未清」会渲染成整页评论，
            // 表现就是点播放器上的展开按钮却展开了评论区。
            ui.comments.value = null
        }
    }
    // 评论以面板形式覆盖页面时（竖屏底部评论面板），"简介/评论/发弹幕"这一条会被面板压住，
    // 留着只会从评论列表中间透出来，所以只把这一条让位；回复栏和弹幕输入必须保留，
    // 否则面板里的评论「回复」点了没有任何反应。
    val commentSheetOpen = ui.comments.value != null
    if (layout.overlayAlpha > 0.01f) {
        // 进独占全屏的那一瞬间 overlayAlpha 还要淡出 200ms，中间播放器已经铺满，
        // 这一条却还在原位闪一下；全屏时直接不画。竖屏评论面板打开时也让位。
        if (!commentSheetOpen && !layout.fullscreen) slots.tabs(this)
        // 楼中楼画在回复条之下：主评论区输入框要始终浮在展开页上面，展开后也不能消失。
        // 展开时单独录一份楼中楼底片给输入框：否则玻璃仍然采样被盖住的主评论区，
        // 看起来就是「楼中楼开了，输入框还是糊着后面的列表」。
        val threadVisible = host.commentThreadVisible
        val threadBackdrop = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop { drawContent() }
        if (threadVisible) {
            Box(Modifier.fillMaxSize().layerBackdrop(threadBackdrop)) { slots.thread(this) }
        } else {
            slots.thread(this)
        }
        androidx.compose.runtime.CompositionLocalProvider(
            com.aritxonly.teak.common.material.LocalTeakBackdrop provides
                if (threadVisible) threadBackdrop else com.aritxonly.teak.common.material.LocalTeakBackdrop.current,
        ) {
            VideoActivityReplyLayer(layout, pager, host, slots, commentSheetOpen)
            VideoActivityInputLayer(layout, ui, host, slots)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.VideoActivityReplyLayer(
    layout: VideoActivityLayout, pager: androidx.compose.foundation.pager.PagerState,
    host: VideoPageOverlayHost, slots: VideoPageOverlaySlots,
    /** 竖屏评论面板展开：评论不在 pager 第 1 页，但回复栏同样要挂在页面底部。 */
    commentSheetOpen: Boolean = false,
) {
    val VideoPageBus = host
    val PlayerUiState = host
    val pipMode = layout.pictureInPicture
    val pageFullscreen = layout.fullscreen
    val pageOverlayAlpha = layout.overlayAlpha
    val paneLayout = layout.paneLayout
    val splitPanes = layout.splitPanes
    val statusBarDp = layout.statusBarTop
    val playerTopInset = layout.playerTopInset
    val fs = pageFullscreen
    // 评论输入框跟随评论页一起滑动：组合期只判断“是否离开第一页”，
    // 位移在 graphicsLayer 里读连续进度，滑动时不会逐帧重组整层。
    val commentProgress = remember(pager) {
        derivedStateOf {
            (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
        }
    }
    val commentVisible = remember(commentProgress) {
        derivedStateOf { commentProgress.value > 0.001f }
    }
    val commentSettled = remember(commentProgress) {
        derivedStateOf { commentProgress.value >= 0.99f }
    }
    val density = LocalDensity.current
    val barWidthPx = with(density) {
        (if (splitPanes) paneLayout.detailsWidthDp else paneLayout.widthDp).dp.toPx()
    }
    // 评论回复栏属于详情栏；只有独占全屏才隐藏。
    // [commentSheetOpen] 是竖屏底部评论面板：它不在 pager 里，pager 停在简介页（进度 0），
    // 既不能等 commentSettled，也不能跟着 commentProgress 位移，否则输入框会被整条推出屏幕。
    if (!fs && (commentVisible.value || commentSheetOpen)) {
        // 编辑中：铺一层全屏点击层，点空白处直接退出（同时杜绝点击穿透到播放器）。
        // 只在评论页真正落位后挂，避免刚滑一半就抢走 pager 的手势。
        if (VideoPageBus.replyEditing && (commentSettled.value || commentSheetOpen)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val down = event.changes.firstOrNull { it.pressed }
                                if (down != null) {
                                    VideoPageBus.dismissReply++
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }
        // 长按评论弹出的下拉是独立 Dialog 窗口，层级本来就在输入栏之上；
        // 不能再因为菜单打开把人输入栏淡出，否则用户会以为输入框被吞了。
        slots.replyBar(
            Modifier
                .align(if (splitPanes) Alignment.BottomEnd else Alignment.BottomCenter)
                .then(if (splitPanes) Modifier.width(paneLayout.detailsWidthDp.dp) else Modifier)
                .graphicsLayer {
                    // 和评论页同一个水平位移：进度 1 在窗口内，进度 0 刚好移出右侧。
                    // 竖屏面板不走 pager（进度恒 0），这里必须按 0 位移，否则输入栏整条推到屏幕外。
                    translationX = if (commentSheetOpen) 0f else barWidthPx * (1f - commentProgress.value)
                },
        )
    }

}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.VideoActivityInputLayer(
    layout: VideoActivityLayout, ui: VideoActivityPageStateHolder,
    host: VideoPageOverlayHost, slots: VideoPageOverlaySlots,
) {
    val VideoPageBus = host
    val PlayerUiState = host
    val pipMode = layout.pictureInPicture
    val pageFullscreen = layout.fullscreen
    val pageOverlayAlpha = layout.overlayAlpha
    val paneLayout = layout.paneLayout
    val splitPanes = layout.splitPanes
    val statusBarDp = layout.statusBarTop
    val playerTopInset = layout.playerTopInset
    val fs = pageFullscreen
    var danmakuInputOpen by ui.danmakuInputOpen
    // 发弹幕输入
    if (danmakuInputOpen && !fs) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val down = event.changes.firstOrNull { it.pressed }
                            if (down != null) VideoPageBus.danmakuInputClose++
                            event.changes.forEach { it.consume() }
                        }
                    }
                },
        )
        slots.inputBar(
            { danmakuInputOpen = false },
            Modifier
                .align(if (splitPanes) Alignment.BottomStart else Alignment.BottomCenter)
                .then(if (splitPanes) Modifier.width(paneLayout.playerWidthDp.dp) else Modifier),
        )
    }
}
