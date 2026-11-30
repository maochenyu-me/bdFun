package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun VideoActivityContent(
    isLoggedIn: () -> Boolean, settings: com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings,
    route: com.aritxonly.bdfun.core.navigation.Route.Video?, requestedBvid: String?, requestedAid: Long,
    pipMode: Boolean, host: VideoActivityHostActions,
) {
    val page = LocalVideoPageState.current
    val video = rememberVideoActivityEntry(route?.snapshot, requestedBvid, requestedAid, host, page.dependencies.controllers) ?: return
    val ui = remember { VideoActivityPageStateHolder(page.autoNextRequest) }
    BindVideoActivityQueue(video, ui, host, page.dependencies.queue, { page.autoNextRequest }, page.dependencies.log)
    val pipWindow = pipMode
    val fullscreen = page.playerUi.fullscreen || pipWindow
    val alpha = rememberManualProgress(if (fullscreen) 0f else 1f, 200f)
    val commentRequest = remember { Triple(route?.commentRoot ?: 0L, route?.commentTarget ?: 0L, route?.seekMs ?: 0L) }
    val pager = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = if (commentRequest.first > 0L) 1 else 0, pageCount = { 2 },
    )
    val scope = rememberCoroutineScope()
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val smallestWidthDp = configuration.smallestScreenWidthDp
    val statusBarDp = rememberStatusBarTop()
    val playerHeightDp = (screenWidthDp * 9f / 16f).dp
    val immersiveStatus = settings.videoImmersiveStatusBar
    val playerTopInset = if (immersiveStatus) 0.dp else statusBarDp
    BindVideoActivityWindow(immersiveStatus, ui, host)
    // Tab 玻璃只盖在播放器下方，采不到视频像素；单独给它一份“播放器以下内容”的底片，
    // 避免整个视频层被卷进离屏合成。渐变遮罩仍在录制层里，模糊结果和原来一致。
    val contentBackground = com.aritxonly.teak.common.theme.LocalTeakContentColors.current.background
    val contentBackdrop = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop {
        drawRect(contentBackground)
        drawContent()
    }
    // 楼中楼的页面级覆盖宿主：评论页把运行时登记进来，渲染放在页面最顶层。
    val commentThreadOverlayHost = remember { CommentThreadOverlayHost() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val paneLayout = resolveVideoPaneLayout(maxWidth.value, maxHeight.value, smallestWidthDp)
        val layout = VideoActivityLayout(paneLayout, statusBarDp, fullscreen, pipMode, alpha, playerTopInset)
        androidx.compose.runtime.SideEffect { host.syncSystemBars(layout.splitPanes) }
        androidx.compose.runtime.CompositionLocalProvider(
            LocalCommentThreadOverlayHost provides commentThreadOverlayHost,
        ) {
            TeakActivityScaffold(
                settings = settings,
                onBack = { host.onBack() },
                options = ActivityPageOptions(
                    backRevealed = false,
                    showBackButton = false,
                    showTopBar = false,
                    // 全屏时评论页不可见，回到顶部控件也必须一起消失。
                    showScrollTop = !pipMode && !fullscreen,
                ),
                disc = ActivityDiscOptions(
                    showBackgroundDisc = false,
                ),
                slots = ActivityPageSlots(
                    overlay = { VideoActivityOverlay(layout, ui, pager, scope, contentBackdrop) },
                    // 楼中楼改成页面内覆盖层后画在最顶层：层级在 Tab 条、回复条、弹幕输入层之后，
                    // 和改造前的独立窗口一致；放到评论页里会被这些层压住。
                    // 顶层脱离了评论页的 CommentTimestampJumpHost 作用域，这里把 seek 端口显式接上去，
                    // 楼中楼里的「1:00」才和主评论区一样可点。
                    topOverlay = { CommentThreadOverlaySlot(onSeek = { positionMs -> page.requestSeek(positionMs) }) },
                ),
            ) {
                VideoActivityBody(isLoggedIn, settings,
                    VideoActivityScene(video, commentRequest, route?.epId ?: 0L, route?.seasonId ?: 0L),
                    layout, ui, pager, scope, host,
                    contentBackdrop = contentBackdrop)
            }
        }
    }
}
