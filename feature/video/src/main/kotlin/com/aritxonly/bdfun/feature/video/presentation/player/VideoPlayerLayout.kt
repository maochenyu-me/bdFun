package com.aritxonly.bdfun.ui

import androidx.activity.compose.BackHandler
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.core.domain.usesPortraitChrome
import com.aritxonly.bdfun.feature.video.presentation.VideoPlaybackPlatform

@Composable
fun VideoPlayerLayout(
    playback: VideoPlaybackPlatform, observed: PlayerObservedStateHolder,
    media: VideoMediaInput, presentation: VideoPlayerPresentation, actions: VideoPlayerActions,
    ui: VideoPlayerUiStateHolder, danmakuVisible: Boolean, btLatencyMs: Int,
    sponsor: PlayerSponsorPresentation, modifier: Modifier, ports: PlayerRenderPorts,
) {
    val fullscreen = presentation.fullscreen
    val fullscreenInfo = presentation.fullscreenInfo
    val windowPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val portraitChrome = usesPortraitChrome(presentation.portraitVideo, windowPortrait)
    val danmaku = media.danmaku
    val onToggleFullscreen = actions.navigation.onToggleFullscreen
    val playing by observed.playing
    val ended by observed.ended
    val positionMs by observed.positionMs
    val durationMs by observed.durationMs
    val bufferedMs by observed.bufferedMs
    // 听视频整页有自己的手势（横滑切页、拖音量），播放器那套点击/滑动会让横滑失效。
    val audioOnly by ui.fsAudioOnly
    val interaction = if (audioOnly) Modifier else
        playerInteractionModifier(playback, ui, fullscreen, ports.page, ports.gestures, onToggleFullscreen)
    Box(
        modifier = modifier
            .background(Color.Black)
            .onGloballyPositioned { ui.danmakuHit.coordinates = it }
            .then(interaction),
    ) {
        PlayerSurface(
            playback, media, presentation, ui, danmakuVisible, btLatencyMs,
            sponsor.prompt,
            picture = ports.picture,
            slots = ports.surface,
        ) { segment ->
            playback.seekTo(segment.endMs)
            sponsor.dismiss(segment)
        }

        // 自动跳过：进入片段即跳到结尾；不写 dismissed，用户拖回片段时会再次生效。
        SponsorAutoSkipEffect(sponsor, playback)

        BindPlayerOverlayBackHandling(ui, fullscreen)

        val fsActions = ports.fullscreenActions
        if (ended && !presentation.pictureInPicture && !ui.fsLocked.value && !ui.fsAudioOnly.value) {
            PlayerEndedOverlay(presentation, actions.navigation, ui, ports) {
                playback.seekTo(0)
                playback.play()
            }
            if (ui.fsPanel.value != FullscreenPanel.None) {
                PlayerFullscreenOverlay(media, presentation, ui, fsActions, playing,
                    positionMs, durationMs, bufferedMs, ports)
            }
            ports.inlineMore()
            return@Box
        }

        PlayerPrimaryOverlays(ui, fullscreen, media, presentation, fsActions, playing,
            positionMs, durationMs, bufferedMs, ports)
        PlayerTransientOverlays(ui, fullscreen, presentation, ports, positionMs, durationMs,
            bufferedMs, portraitChrome, audioOnly)

        PlayerInlineControls(playback, observed, presentation, actions, fsActions, ui, ports)
        PlayerInlineAudio(playback, observed, presentation, fsActions, ui, ports)

        PlayerDanmakuInputOverlay(fullscreen, danmaku, ui, ports.danmaku.composer)

        ports.inlineMore()
        if (!presentation.pictureInPicture) ports.danmaku.overlays(this, danmakuVisible)
        FullscreenRecommendations(media, presentation, actions.navigation, ui, ports)
    }
}

@Composable
private fun BoxScope.PlayerPrimaryOverlays(
    ui: VideoPlayerUiStateHolder,
    fullscreen: Boolean,
    media: VideoMediaInput,
    presentation: VideoPlayerPresentation,
    actions: FullscreenActions,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    ports: PlayerRenderPorts,
) {
    PlayerStatusOverlays(ui, fullscreen, ports.picture.playIcon, ports.feedback.buffering)
    PlayerZoomResetOverlay(ui, fullscreen)
    PlayerFullscreenOverlay(media, presentation, ui, actions, playing, positionMs, durationMs, bufferedMs, ports)
}

@Composable
private fun BoxScope.PlayerTransientOverlays(
    ui: VideoPlayerUiStateHolder,
    fullscreen: Boolean,
    presentation: VideoPlayerPresentation,
    ports: PlayerRenderPorts,
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    portraitChrome: Boolean,
    audioOnly: Boolean,
) {
    if (!portraitChrome && !audioOnly) PlayerLockOverlay(ui, fullscreen, ports.page)
    PlayerScrubOverlay(ui, fullscreen, positionMs, durationMs, bufferedMs)
    if (!audioOnly && !presentation.pictureInPicture) {
        PlayerSeekFeedback(ui, fullscreen, durationMs, ports.feedback.seekThumbnail)
    }
    PlayerSubtitleLayer(presentation.fullscreenInfo, fullscreen, ui, positionMs)
}

@Composable
private fun SponsorAutoSkipEffect(
    sponsor: PlayerSponsorPresentation,
    playback: VideoPlaybackPlatform,
) {
    val autoSkip = sponsor.autoSkip
    LaunchedEffect(autoSkip) {
        autoSkip?.let { playback.seekTo(it.endMs) }
    }
}

@Composable
private fun BindPlayerOverlayBackHandling(ui: VideoPlayerUiStateHolder, fullscreen: Boolean) {
    val controlsVisible by ui.controlsVisible
    var qualityMenu by ui.qualityMenu
    var speedMenu by ui.speedMenu
    var fsLocked by ui.fsLocked
    var fsPanel by ui.fsPanel
    var fsInputOpen by ui.fsInputOpen
    // 控件隐藏时画质/倍速面板一起收回（之前画质面板会一直挂着）
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) {
            qualityMenu = false
            speedMenu = false
        }
    }

    BackHandler(enabled = fullscreen && fsLocked) {
        // 锁屏时返回键只解锁，不退出全屏。
        fsLocked = false
    }

    BackHandler(enabled = fullscreen && (fsPanel != FullscreenPanel.None || fsInputOpen)) {
        if (fsInputOpen) {
            fsInputOpen = false
        } else {
            fsPanel = FullscreenPanel.None
        }
    }

}
