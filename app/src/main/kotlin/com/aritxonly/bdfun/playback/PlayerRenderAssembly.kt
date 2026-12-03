package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.BrandPink
import com.aritxonly.bdfun.ui.TeakIcon
import com.aritxonly.bdfun.cast.CastDialog
import com.aritxonly.bdfun.cast.CastRequestState
import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.feature.video.presentation.VideoPlaybackPlatform

/** 平台动作/资源按原页面装配；各getter与slot保留原条件分支中的读取时机。 */
@Composable
internal fun rememberPlayerRenderPorts(
    playback: VideoPlaybackPlatform, media: VideoMediaInput, presentation: VideoPlayerPresentation,
    actions: VideoPlayerActions, ui: VideoPlayerUiStateHolder,
): PlayerRenderPorts {
    val context = LocalContext.current
    val page = LocalVideoPageState.current
    val settings = page.settings
    // [本地修改] 提交片段面板与提交 effect 的挂载点；开关关闭时 enabled=false，sheet 不渲染。
    SponsorSubmitOverlay(media, presentation, playback, ui, page, settings.sponsorSubmitEnabled, context)
    // 全屏播放 60 / 全屏操作 120；半屏不锁，避免评论列表被压到 60。
    BindPlayerWindowRefreshRate(playback, ui, presentation.fullscreen)
    val viewer = com.aritxonly.bdfun.AppGraph.session.value
    // 全屏 chrome 与互动弹幕共用同一份头像 slot，关注弹幕直接复用它。
    val fullscreenChrome = rememberFullscreenChromeAssembly()
    val fsActions = VideoFullscreenActionBindings(
context, playback, presentation.fullscreenInfo, actions, ui, presentation.portraitVideo, page,
        dolbyVision = {
            playback.videoOutputTarget.value?.mode == com.aritxonly.bdfun.core.application.PlaybackVideoOutputMode.DolbyVision
        },
        // [本地修改] 提交片段可用性由装配层判定（开关 + UGC），关闭时全屏面板不出现入口。
        sponsorSubmitAvailable = { settings.sponsorSubmitEnabled && !media.isPgc },
    ).create()
    // 投屏面板与页面级 CDN 选择器装配在同一处，抽出后装配主函数仍保持在尺寸门槛内。
    val cdnSettings = PlayerCdnAndCastAssembly(presentation, page)
    return PlayerRenderPorts(
        page = page,
        gestures = PlayerGestureOptions({ settings.gestureBrightnessVolume }, { settings.boostDefaultSpeed },
            { settings.gestureCenterFullscreen }, { settings.gestureBoostSwipe },
            { settings.vibrationEnabled }),
        fullscreenActions = fsActions,
        picture = VideoPictureSettings(
            settings.progressBarMode,
            settings.hotDanmakuEnabled,
            BrandPink,
            settings.danmakuStroke,
            hotDanmakuTextScale = if (presentation.fullscreen) settings.danmakuScaleFullscreen else settings.danmakuScaleInline,
            danmakuOpacity = settings.danmakuOpacity,
            playIcon = TeakIcon.PlayerPlay,
        ),
        surface = rememberPlayerSurfaceSlots(),
        feedback = playerFeedbackSlots(playback, media.bvid, presentation.fullscreenInfo.currentCid) {
            settings.showFullscreenRecommendations
        },
        cover = { cover, modifier -> InlinePlayerCover(cover, modifier) },
        inlineAppearance = ::inlinePlayerAppearance,
        fullscreenVisuals = {
            PlayerFullscreenVisuals(fullscreenChrome.appearance, fullscreenChrome.slots, settings.danmakuOn, settings.backgroundPlay)
        },
        danmaku = PlayerDanmakuPorts(
            composer = PlayerDanmakuComposePorts(
                { page.styledDanmakuSender },
                allowVipColor = viewer?.vip == true,
                allowUpIdentity = viewer != null && viewer.mid > 0 && viewer.mid == page.danmakuOwnerMid,
            ),
            overlays = { visible ->
            if (visible && !settings.danmakuBlockAdvanced && !ui.fsAudioOnly.value) {
                SpecialVideoDanmakuOverlay(media.danmaku, playback, ui, page.aid, presentation.fullscreenInfo.currentCid)
                if (settings.videoInteraction) {
                    DanmakuCommandOverlay(playback, page.aid, presentation.fullscreenInfo.currentCid,
                        actions.interaction, presentation.fullscreenInfo.liked,
                        authorFace = presentation.fullscreenInfo.authorFace,
                        followed = presentation.fullscreenInfo.followed,
                        avatar = fullscreenChrome.slots.avatar)
                }
            }
DanmakuSelectionActions(playback, presentation.fullscreenInfo.currentCid)
            },
        ),
        inlineMore = { PlayerInlineMore(playback, media, presentation, actions, fsActions, ui, cdnSettings) },
    )
}

// [本地修改] 从 rememberPlayerRenderPorts 抽出的投屏/CDN 装配块：原语句逐行保留，
// 只为满足 80 行尺寸门槛；上游合并冲突时保留本拆分。
@Composable
private fun PlayerCdnAndCastAssembly(
    presentation: VideoPlayerPresentation, page: VideoPagePresentationState,
): com.aritxonly.bdfun.feature.settings.application.CdnSettingsStateHolder {
    // 全屏/半屏共用 onCast 写请求状态，这里统一挂一个投屏面板，避免复制第二份入口。
    val castUrl = CastRequestState.url
    // 半屏时投屏面板从播放器下边界开始，避免盖住正在看的画面；全屏仍用原高度。
    val castMaxHeight = rememberVideoSheetMaxHeight(
        playerBottomPx = if (presentation.fullscreen) 0f else page.playerBottomPx,
        fullscreen = presentation.fullscreen,
    )
    CastDialog(
        visible = castUrl != null,
        url = castUrl,
        onDismiss = CastRequestState::clear,
        maxBodyHeight = castMaxHeight,
    )
    // CDN 选择器按页面持有：装配层创建、离开页面关闭；展示层只拿实例，不直接查全局容器。
    val cdnSettings = androidx.compose.runtime.remember {
        com.aritxonly.bdfun.AppGraph.settingsCdnStateHolder()
    }
    androidx.compose.runtime.DisposableEffect(cdnSettings) {
        onDispose { cdnSettings.close() }
    }
    return cdnSettings
}

// [本地新增] 提交片段面板与提交 effect：请求经 ui.sponsorSubmitRequest 由 effect 消费，
// 不在点击回调内发起网络；关闭开关/切视频时面板与请求一起失效。
@Composable
private fun SponsorSubmitOverlay(
    media: VideoMediaInput, presentation: VideoPlayerPresentation, playback: VideoPlaybackPlatform,
    ui: VideoPlayerUiStateHolder, page: VideoPagePresentationState, enabled: Boolean, context: android.content.Context,
) {
    var visible by ui.sponsorSubmitOpen
    LaunchedEffect(media.bvid, presentation.fullscreenInfo.currentCid) { visible = false }
    val request = ui.sponsorSubmitRequest.value
    LaunchedEffect(request, media.bvid, presentation.fullscreenInfo.currentCid) {
        val segments = request ?: return@LaunchedEffect
        try {
            submitSponsorSegments(media, presentation, segments, page, context) { visible = it }
        } finally {
            if (ui.sponsorSubmitRequest.value === request) ui.sponsorSubmitRequest.value = null
        }
    }
    val playbackState by playback.state.collectAsState()
    SponsorSubmitSheet(
        visible = visible && enabled && !media.isPgc,
        durationSeconds = media.durationSeconds.toDouble(),
        positionMs = playbackState.positionMs,
        submitMessage = null,
        onDismiss = { visible = false },
        onSubmit = { ui.sponsorSubmitRequest.value = it },
    )
}

private suspend fun submitSponsorSegments(
    media: VideoMediaInput, presentation: VideoPlayerPresentation,
    segments: List<com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment>,
    page: VideoPagePresentationState, context: android.content.Context, setVisible: (Boolean) -> Unit,
) {
    when (val result = page.dependencies.sponsorSubmit.submit(
        media.bvid, presentation.fullscreenInfo.currentCid, media.durationSeconds.toDouble(), segments,
    )) {
        is Outcome.Success -> {
            setVisible(false)
            context.showToast("提交成功")
            page.dependencies.controllers.tracking().refreshSegmentsAfterSubmission(media.bvid, result.value)
        }
        is Outcome.Failure -> context.showToast("提交失败：${(result.error as? AppError.Unknown)?.message.orEmpty()}")
    }
}

private fun playerFeedbackSlots(
    playback: VideoPlaybackPlatform, bvid: String, cid: Long,
    showFullscreenRecommendations: () -> Boolean,
) = PlayerFeedbackSlots(
    buffering = { modifier ->
        TvBuffering(modifier = modifier, tvSize = 26.4.dp, transferredBytes = { playback.transferredBytes })
    },
    seekThumbnail = { position, modifier -> PlayerSeekThumbnail(bvid, cid, position, modifier) },
    endedRecommendations = playerEndedRecommendationSlots,
    showFullscreenRecommendations = showFullscreenRecommendations,
)
