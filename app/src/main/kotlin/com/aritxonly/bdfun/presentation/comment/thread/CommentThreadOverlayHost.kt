package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 楼中楼覆盖层的页面级宿主。
 *
 * 楼中楼原来是独立 Dialog 窗口，天然压在 Tab 条、回复条和弹幕输入层之上。
 * 改成页面内覆盖层后必须画在页面最顶层（`ActivityPageSlots.topOverlay`），
 * 否则 Tab 条会浮到面板标题上、回复条会压在输入框上。
 * 评论页只负责把运行时登记到这里，真正的渲染由页面顶层完成。
 */
internal class CommentThreadOverlayHost {
    var backdropProgress by mutableStateOf(0f)
    var binding by mutableStateOf<CommentThreadOverlayBinding?>(null)
        private set

    fun attach(value: CommentThreadOverlayBinding) {
        binding = value
    }

    fun detach(value: CommentThreadOverlayBinding) {
        if (binding === value) binding = null
    }
}

/**
 * 评论页交给页面顶层的楼中楼绑定。
 *
 * [layout] 随后页面布局（分栏、横屏、动态详情）更新，等价于原来每次重设窗口几何。
 */
internal class CommentThreadOverlayBinding(val runtime: CommentPageRuntime) {
    var layout by mutableStateOf(CommentScreenLayout())
}

/** 页面没提供覆盖槽（例如全屏评论面板）时为空，评论页会退回就地渲染。 */
internal val LocalCommentThreadOverlayHost = staticCompositionLocalOf<CommentThreadOverlayHost?> { null }

/**
 * 画在页面最顶层的楼中楼入口。
 *
 * 视频页、动态详情页都把它挂进 [ActivityPageSlots.topOverlay]，
 * 层级在 Tab 条 / 回复条 / 弹幕输入层之后，和改造前的独立窗口一致。
 *
 * [onSeek] 是楼中楼里评论正文的时间点跳转端口：这个槽位在页面顶层，
 * 已经脱离了 `CommentScreen` 里 `CommentTimestampJumpHost` 的作用域，
 * 不在这里再包一层，`LocalCommentTimestampJump` 就会是 null、时间点退化成普通文字。
 *
 * 传 null（动态详情这类没有播放器的页面）时不提供跳转，正文按普通文字渲染——
 * 不要在这里直接读 `LocalVideoPageState` 的 seek，那样动态页也会把时间点染成可点击却点不动。
 */
@Composable
internal fun CommentThreadOverlaySlot(onSeek: ((Long) -> Unit)? = null) {
    val host = LocalCommentThreadOverlayHost.current ?: return
    val binding = host.binding ?: return
    if (onSeek == null) {
        CommentThreadSheetFor(binding.runtime, binding.layout)
        return
    }
    CommentTimestampJumpHost(onJump = onSeek) {
        CommentThreadSheetFor(binding.runtime, binding.layout)
    }
}
