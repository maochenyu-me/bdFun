package com.aritxonly.bdfun.ui

import androidx.compose.ui.unit.Dp
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem

data class VideoScreenRequest(
    val video: VideoItem,
    val defaultQuality: Int = 80,
    val openedFromVideoPage: Boolean = false,
    val initialCommentRoot: Long = 0L,
    val initialCommentTarget: Long = 0L,
    val initialSeekMs: Long = 0L,
    /** PGC 入口：直接按 ep_id 取详情/播放源，评论也用 ep_id。普通稿件为 0。 */
    val epId: Long = 0L,
    val seasonId: Long = 0L,
)

data class VideoScreenPresentation(
    val paneLayout: VideoPaneLayout,
    val statusBarTop: Dp,
    val pictureInPicture: Boolean = false,
    val immersiveStatusBar: Boolean = false,
    val autoRotate: Boolean = true,
    /** 当前是否全屏：半屏播放把清晰度压到 720P，全屏后恢复。 */
    val fullscreen: Boolean = false,
    /**
     * 用户点了展开（点击瞬间为真）。
     *
     * 与 [fullscreen] 分开：横屏视频从竖屏点展开时，系统转屏要几百毫秒，
     * 这期间窗口还是竖的，立刻按全屏布局会闪一帧「竖屏窗口、视频缩在中间」。
     * 这条通道同时承担「面板收起后回到播放器」的命令，所以它必须立即成立。
     */
    val fullscreenIntent: Boolean = fullscreen,
    /** 竖屏评论以底部面板展开：播放器要再压一截，把画面让给评论列表。 */
    val commentSheetOpen: Boolean = false,
)

class VideoScreenEvents(
    val onOpenComments: (VideoDetail) -> Unit = {},
    val onBack: () -> Unit,
    /** 竖屏评论面板展开时点了画面：收起面板并回到全屏播放。 */
    val onDismissComments: () -> Unit = {},
    /** 详情接口的 stat.reply 变化时上报，供覆盖层的 Tab 显示评论数。 */
    val onCommentCount: (Long) -> Unit = {},
    val onPlayRelated: (VideoItem) -> Boolean = { false },
    val forceAutoPlay: Boolean = false,
    val onBrowseRelated: (VideoItem) -> Unit = { onPlayRelated(it); Unit },
)
