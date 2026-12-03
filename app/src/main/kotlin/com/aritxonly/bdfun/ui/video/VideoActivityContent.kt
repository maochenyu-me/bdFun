package com.aritxonly.bdfun.ui

import android.graphics.Rect
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.TeakOneTake
import com.aritxonly.bdfun.VideoActivity
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.feature.video.application.VideoBrowsingState
import com.aritxonly.bdfun.feature.video.application.VideoBrowsingStateHolder

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun VideoActivityContent(
    isLoggedIn: () -> Boolean, settings: SettingsBindings,
    route: Route.Video?, requestedBvid: String?, requestedAid: Long,
    pipMode: Boolean, host: VideoActivityHostActions, browsing: VideoBrowsingStateHolder,
) {
    val page = LocalVideoPageState.current
    val initialVideo = rememberVideoActivityEntry(route?.snapshot, requestedBvid, requestedAid, host, page.dependencies.controllers) ?: return
    LaunchedEffect(initialVideo) { browsing.start(initialVideo) }
    val session by browsing.state.collectAsState()
    val video = session.current?.video ?: initialVideo
    val back = {
        if (browsing.state.value.backStack.size > 1) {
            page.pauseAll(allowResume = false)
            browsing.goBack()
        } else {
            host.onBack()
        }
        Unit
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val activity = TeakOneTake.findActivity(context) as? VideoActivity
    val pauseAndOpen: (VideoItem, Boolean) -> Unit = { item, force ->
        if (browsing.open(item, force)) page.pauseAll(allowResume = false)
    }
    val relatedTransition = rememberRelatedVideoTransition(activity, browsing, pauseAndOpen)
    val navigation = VideoBrowsingPageActions(
        onBack = back,
        onOpenRelated = pauseAndOpen,
        hasPreviousVideo = session.backStack.size > 1 || host.openedFromVideoPage(),
        isCellular = host.isCellular,
        onRemoveVisit = { browsing.remove(it) },
        playRelatedTransition = relatedTransition,
    )
    val ui = remember { VideoActivityPageStateHolder(page.autoNextRequest) }
    BindVideoActivityQueue(video, ui, host, page.dependencies.queue, { page.autoNextRequest }, page.dependencies.log)
    val initialRoute = route.takeIf { video.bvid == initialVideo.bvid && video.aid == initialVideo.aid }
    val commentRequest = if (session.visits.size <= 1 && initialRoute != null) {
        Triple(initialRoute.commentRoot, initialRoute.commentTarget, initialRoute.seekMs)
    } else Triple(0L, 0L, 0L)
    val scene = VideoActivityScene(video, commentRequest, initialRoute?.epId ?: 0L, initialRoute?.seasonId ?: 0L)
    VideoBrowsingScene(isLoggedIn, settings, scene, pipMode, host, ui, navigation, session) { item, bounds, dismiss ->
        val next = browsing.snapshotAfterOpen(item, forceAutoPlay = true)
        when {
            next == null -> dismiss()
            activity == null -> {
                dismiss()
                navigation.onOpenRelated(item, true)
            }
            else -> {
                val radius = with(density) { (if (settings.homeCardStyle == 1) 14.dp else 16.dp).toPx() }
                TeakOneTake.openBrowsingVideo(activity, bounds, radius, next) {
                    dismiss()
                    navigation.onOpenRelated(item, true)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun VideoBrowsingScene(
    isLoggedIn: () -> Boolean, settings: SettingsBindings, scene: VideoActivityScene, pipMode: Boolean,
    host: VideoActivityHostActions, ui: VideoActivityPageStateHolder, navigation: VideoBrowsingPageActions,
    session: VideoBrowsingState,
    onStackSelect: (VideoItem, Rect?, () -> Unit) -> Unit,
) {
    val page = LocalVideoPageState.current
    var stackVisible by remember { mutableStateOf(false) }
    var stackTransitioning by remember { mutableStateOf(false) }
    val fullscreen = page.playerUi.fullscreen || pipMode
    val alpha = rememberManualProgress(if (fullscreen) 0f else 1f, 200f)
    val pager = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = if (scene.commentRequest.first > 0L) 1 else 0, pageCount = { 2 },
    )
    val scope = rememberCoroutineScope()
    LaunchedEffect(pipMode, fullscreen) {
        if (pipMode || fullscreen) stackVisible = false
    }
    BindBrowsingPageChange(scene.video, session.visits.size > 1, ui, pager)
    val smallestWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp
    val statusBarDp = rememberStatusBarTop()
    val playerTopInset = if (settings.videoImmersiveStatusBar) 0.dp else statusBarDp
    BindVideoActivityWindow(settings.videoImmersiveStatusBar, ui, host)
    val contentBackdrop = rememberVideoBrowsingContentBackdrop()
    val commentThreadOverlayHost = remember { CommentThreadOverlayHost() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val paneLayout = resolveVideoPaneLayout(maxWidth.value, maxHeight.value, smallestWidthDp)
        val layout = VideoActivityLayout(paneLayout, statusBarDp, fullscreen, pipMode, alpha, playerTopInset)
        androidx.compose.runtime.SideEffect { host.syncSystemBars(layout.splitPanes) }
        CompositionLocalProvider(
            LocalCommentThreadOverlayHost provides commentThreadOverlayHost,
            LocalRelatedVideoTransition provides navigation.playRelatedTransition,
            LocalOpenVideoStack provides (if (!fullscreen && session.current != null) {
                { stackVisible = true }
            } else null),
        ) {
            TeakActivityScaffold(
                settings = settings,
                onBack = navigation.onBack,
                options = ActivityPageOptions(
                    backRevealed = false,
                    showBackButton = false,
                    showTopBar = false,
                    showScrollTop = !pipMode && !fullscreen,
                ),
                disc = ActivityDiscOptions(showBackgroundDisc = false),
                slots = ActivityPageSlots(
                    overlay = { VideoActivityOverlay(layout, ui, pager, scope, contentBackdrop) },
                    topOverlay = {
                        VideoBrowsingStack(
                            visible = stackVisible && !fullscreen,
                            session = session,
                            largeCards = settings.homeCardStyle == 1,
                            onDismiss = { if (!stackTransitioning) stackVisible = false },
                            onRemove = navigation.onRemoveVisit,
                            onSelect = { item, bounds ->
                                if (!stackTransitioning) {
                                    stackTransitioning = true
                                    onStackSelect(item, bounds) {
                                        stackVisible = false
                                        stackTransitioning = false
                                    }
                                }
                            },
                        )
                    },
                ),
            ) {
                VideoActivityBody(isLoggedIn, settings, scene, layout, ui, pager, scope, navigation,
                    contentBackdrop = contentBackdrop,
                    forceAutoPlay = session.current?.forceAutoPlay == true,
                )
            }
        }
    }
}

@Composable
private fun rememberVideoBrowsingContentBackdrop(): top.yukonga.miuix.kmp.blur.LayerBackdrop {
    // Tab 只采播放器下方的内容，避免整个视频层参与离屏合成。
    val contentBackground = com.aritxonly.teak.common.theme.LocalTeakContentColors.current.background
    return top.yukonga.miuix.kmp.blur.rememberLayerBackdrop {
        drawRect(contentBackground)
        drawContent()
    }
}

@Composable
private fun BindBrowsingPageChange(
    video: VideoItem, switched: Boolean, ui: VideoActivityPageStateHolder,
    pager: androidx.compose.foundation.pager.PagerState,
) {
    LaunchedEffect(video) {
        if (!switched) return@LaunchedEffect
        ui.comments.value = null
        ui.commentCount.value = 0L
        ui.danmakuInputOpen.value = false
        pager.scrollToPage(0)
    }
}

@Composable
private fun rememberRelatedVideoTransition(
    activity: VideoActivity?, browsing: VideoBrowsingStateHolder,
    onOpen: (VideoItem, Boolean) -> Unit,
): (VideoItem, Rect?, Float) -> Unit {
    var opening by remember { mutableStateOf(false) }
    return action@{ item, bounds, radius ->
        if (opening) return@action
        val next = browsing.snapshotAfterOpen(item) ?: return@action
        if (activity == null) {
            onOpen(item, false)
        } else {
            opening = true
            TeakOneTake.openBrowsingVideo(activity, bounds, radius, next, useWindowThumbnail = true) {
                opening = false
                if (!activity.isFinishing) onOpen(item, false)
            }
        }
    }
}
