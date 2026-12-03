package com.aritxonly.bdfun.ui


import com.aritxonly.bdfun.ui.LocalVideoPageState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.CommentScreen
import com.aritxonly.bdfun.ui.VideoScreen
import kotlinx.coroutines.launch

@Composable
internal fun VideoActivityBody(
    isLoggedIn: () -> Boolean, settings: com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings,
    scene: VideoActivityScene, layout: VideoActivityLayout, ui: VideoActivityPageStateHolder,
    pager: androidx.compose.foundation.pager.PagerState, scope: kotlinx.coroutines.CoroutineScope,
    navigation: VideoBrowsingPageActions,
    contentBackdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop? = null,
    forceAutoPlay: Boolean,
) {
    val VideoPageBus = LocalVideoPageState.current
    val PlayerUiState = VideoPageBus.playerUi
    val pipMode = layout.pictureInPicture
    val pageFullscreen = layout.fullscreen
    val pageOverlayAlpha = layout.overlayAlpha
    val paneLayout = layout.paneLayout
    val splitPanes = layout.splitPanes
    val statusBarDp = layout.statusBarTop
    val playerTopInset = layout.playerTopInset
    val loadedVideo = scene.video
    val commentRequest = scene.commentRequest
    var comments by ui.comments
    val portraitComments = isPortraitCommentMode(splitPanes)
    // [合并] 默认清晰度按「打开这个视频时」的网络二选一：网络类型只随 bvid 变化读一次，
    // 避免组合期反复访问系统网络接口；设置值本身仍参与观察，改完后新打开的视频即时生效。
    val cellularNetwork = remember(loadedVideo?.bvid) { navigation.isCellular() }
    val defaultQuality = com.aritxonly.bdfun.core.domain.defaultVideoQuality(
        cellular = cellularNetwork,
        wifiQuality = settings.wifiQualityPreference,
        cellularQuality = settings.cellularQualityPreference,
    )

    VideoPageBody(
        layout, ui, commentsVisible = pager.currentPage == 1,
        playerBottomPx = { VideoPageBus.playerBottomPx },
        contentBackdrop = contentBackdrop,
        onCommentsDismissed = { dismissPortraitComments(portraitComments, PlayerUiState) },
        detail = {
        VideoScreen(
            isLoggedIn = isLoggedIn,
            request = com.aritxonly.bdfun.ui.VideoScreenRequest(
                video = loadedVideo,
                defaultQuality = defaultQuality,
                openedFromVideoPage = navigation.hasPreviousVideo,
                initialCommentRoot = commentRequest.first,
                initialCommentTarget = commentRequest.second,
                initialSeekMs = commentRequest.third,
                epId = scene.epId,
                seasonId = scene.seasonId,
            ),
            presentation = com.aritxonly.bdfun.ui.VideoScreenPresentation(
                paneLayout = paneLayout,
                pictureInPicture = pipMode,
                autoRotate = settings.autoRotate,
                immersiveStatusBar = settings.videoImmersiveStatusBar,
                // 半屏播放限制到 720P，全屏恢复原档位。
                fullscreen = pageFullscreen,
                // 意图立即成立：朝向请求、清晰度回档、面板收起回播放器都按它走。
                fullscreenIntent = PlayerUiState.fullscreenIntent,
                // 从 Activity 根部读到的状态栏高度，避免页面内部读成 0。
                statusBarTop = statusBarDp,
                commentSheetOpen = portraitComments && comments != null,
            ),
            events = com.aritxonly.bdfun.ui.VideoScreenEvents(
                onOpenComments = {
                    if (paneLayout.isSplit) scope.launch { pager.animateScrollToPage(1) }
                    else comments = it
                },
                onBack = navigation.onBack,
                onDismissComments = {
                    comments = null
                    if (portraitComments) PlayerUiState.fullscreenIntent = true
                },
                onPlayRelated = { navigation.onOpenRelated(it, true) },
                onBrowseRelated = { navigation.onOpenRelated(it, false) },
                forceAutoPlay = forceAutoPlay,
                // Tab 条在覆盖层，通过这个单向通道拿到详情里的 stat.reply。
                onCommentCount = { ui.commentCount.value = it },
            ),
            pager = pager,
        )
    }, comments = { c, onBack ->
// [合并] 保留本地 PortraitCommentSlot：它带时间戳跳转、inset 策略与面板收起逻辑，
// 功能是上游那段内联 CommentScreen 的超集（上游此处只加了 showCommentCount=false）。
        PortraitCommentSlot(c, onBack, portraitComments, collapseOnJump = portraitComments && !pageFullscreen)
    })
}

/**
 * 竖屏评论面板里挂的评论区。
 *
 * [portraitComments] 同时决定沉浸与跳过状态栏留白：面板自己已经在状态栏下面，
 * 再补一次状态栏高度会让首条评论凭空下移。
 * [collapseOnJump] 只在「面板压着播放器」时打开：点时间戳先收面板回到画面，
 * 铺满整页的评论区（以及已经全屏的形态）不能跟着收。
 */
private fun dismissPortraitComments(portraitComments: Boolean, playerUiState: VideoPagePresentationState) {
    if (portraitComments) playerUiState.fullscreenIntent = true
}

@Composable
private fun isPortraitCommentMode(splitPanes: Boolean) =
    androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_PORTRAIT && !splitPanes

@Composable
private fun PortraitCommentSlot(
    video: com.aritxonly.bdfun.core.model.video.VideoDetail, onBack: () -> Unit,
    portraitComments: Boolean, collapseOnJump: Boolean,
) {
    val page = LocalVideoPageState.current
    val target = com.aritxonly.bdfun.core.domain.videoCommentTarget(video)
    key(video.bvid, video.aid, target.oid, target.type) {
        CommentTimestampJumpHost(onJump = { positionMs ->
            page.requestSeek(positionMs)
            if (collapseOnJump) onBack()
        }) {
            CommentScreen(
                request = CommentScreenRequest(
                    aid = video.aid, upMid = if (video.isPgc) 0L else video.ownerMid,
                    title = video.title, bvid = video.bvid,
                    commentOid = target.oid, commentType = target.type,
                ),
                onBack = onBack,
                // [合并] 上游在整页评论形态下不显示「评论 N」大标题；
                // 竖屏面板是整页铺满的评论区，同样跟随上游传 false。
                showCommentCount = false,
                // 竖屏面板顶部不再让状态栏留白，留白由面板自己的把手顶上。
                layout = CommentScreenLayout(
                    flatList = true,
                    insets = CommentInsetPolicy(
                        scrollTop = true,
                        immersiveStatusBar = portraitComments,
                        skipStatusInset = portraitComments,
                    ),
                ),
            )
        }
    }
}
