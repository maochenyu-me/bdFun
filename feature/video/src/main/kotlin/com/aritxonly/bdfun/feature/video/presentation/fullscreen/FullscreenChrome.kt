package com.aritxonly.bdfun.ui

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import com.aritxonly.bdfun.core.domain.usesPortraitChrome
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import com.aritxonly.teak.common.chrome.TeakMotion

@Composable
fun FullscreenPlayerChrome(
    info: FullscreenPlayerInfo,
    playback: FullscreenPlaybackState,
    actions: FullscreenActions,
    panel: FullscreenPanel,
    onPanelChanged: (FullscreenPanel) -> Unit,
    modifier: Modifier = Modifier,
    scrubOnly: Boolean = false,
    scrub: FullscreenScrubActions = FullscreenScrubActions({}, {}, {}, {}),
    onPanelHidden: () -> Unit = {},
    appearance: FullscreenAppearance,
    slots: FullscreenChromeSlots,
    portraitVideo: Boolean = false,
) {

    // 听视频：换成上游那套朴素整页（左封面、右标题与进度），不再画视频控件。
    // 以前这里 return 掉、由 VideoPlayerLayout 另画一整页 ListenVideo；那套已移除。
    if (playback.audioOnly) {
        val pages = info.pages
        val index = pages.indexOfFirst { it.cid == info.currentCid }
        FullscreenAudioMode(
            info = info, playback = playback,
            onBack = { actions.onAudioOnlyChanged(false) },
            onPlayPause = actions.onPlayPause,
            onSeek = actions.onSeek,
            onPrevious = { pages.getOrNull(index - 1)?.let(actions.onPageSelected) },
            onNext = { pages.getOrNull(index + 1)?.let(actions.onPageSelected) },
            hasPrevious = index > 0,
            hasNext = index >= 0 && index < pages.lastIndex,
            modifier = modifier, appearance = appearance, slots = slots,
        )
        return
    }

    val windowPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val portraitChrome = usesPortraitChrome(portraitVideo, windowPortrait)
    val ui = rememberFullscreenPanelState(panel, onPanelHidden)
    val lastPanel by ui.lastPanel
    val panelVisible = lastPanel != FullscreenPanel.None
    val controlsOpacity = {
        if (scrubOnly) 0f else if (panelVisible) ui.shade.value.x else 1f
    }
    val panelOpacity = { if (panelVisible) ui.shade.value.y else 0f }
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().fullscreenPlayerShade(
            windowPortrait, lastPanel == FullscreenPanel.Comments, controlsOpacity, panelOpacity,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = controlsOpacity() },
        ) {
            if (portraitChrome) {
                PortraitFullscreenChrome(info, playback, actions, onPanelChanged, appearance, slots, scrub)
            } else {
                FullscreenChromeStatus(appearance, windowPortrait, slots.deviceStatus)
                FullscreenHeader(info, actions, onPanelChanged, appearance, windowPortrait, playback.danmakuEnabled)
                FullscreenAuthor(info, actions, appearance, slots, windowPortrait)
                FullscreenTimeline(playback, actions, scrub, windowPortrait)
                FullscreenBottomControls(info, playback, actions, onPanelChanged, appearance, windowPortrait)
            }
        }

        // 二级面板：统一右侧渐变遮罩
        if (panelVisible) {
            FullscreenPanelHost(
                panel = lastPanel,
                info = info,
                playback = playback,
                actions = actions,
                onClose = { onPanelChanged(FullscreenPanel.None) },
                reveal = panelOpacity,
                accentColor = appearance.accentColor,
                danmakuSettings = slots.danmakuSettings,
                // 竖屏窗口换用底部实心面板，横屏仍是右侧渐变换出。
                portrait = portraitChrome,
                // 评论面板走自己的外壳，需要拿到评论列表与回复栏插槽。
                slots = slots,
            )
        }
    }
}


class FullscreenScrubActions(
    val onScrubStart: () -> Unit, val onScrubEnd: () -> Unit,
    val onScrubLook: (Float) -> Unit, val onScrubPreview: (Long) -> Unit,
)

private class FullscreenPanelPresentationStateHolder(initial: FullscreenPanel) {
    val lastPanel = mutableStateOf(initial)
    val shade = Animatable(Offset(1f, 0f), Offset.VectorConverter)
}

@Composable
private fun rememberFullscreenPanelState(
    panel: FullscreenPanel, onPanelHidden: () -> Unit,
): FullscreenPanelPresentationStateHolder {
    val ui = remember { FullscreenPanelPresentationStateHolder(panel) }
    var lastPanel by ui.lastPanel
    val onHidden by rememberUpdatedState(onPanelHidden)
    val animate = TeakMotion.enabled
    LaunchedEffect(panel, animate) {
        val opening = panel != FullscreenPanel.None
        if (opening) {
            if (lastPanel == FullscreenPanel.None) ui.shade.snapTo(Offset(1f, 0f))
            lastPanel = panel
        }
        if (lastPanel == FullscreenPanel.None) return@LaunchedEffect
        val target = if (opening) Offset(0f, 1f) else Offset.Zero
        if (animate) ui.shade.animateTo(target, tween(180)) else ui.shade.snapTo(target)
        // 保留面板直至退场结束，避免低帧率下结束时间早于最后一帧。
        if (!opening) {
            onHidden()
            lastPanel = FullscreenPanel.None
        }
    }
    return ui
}
