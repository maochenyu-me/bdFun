package com.aritxonly.bdfun.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val ui = rememberFullscreenPanelState(panel, onPanelHidden)
        val lastPanel by ui.lastPanel
        val panelVisible by ui.panelVisible
        // 竖屏视频在竖屏窗口下换用竖排 chrome：横向那一套在窄屏会把标题、互动挤成一排
        val windowPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
        val portraitChrome = usesPortraitChrome(portraitVideo, windowPortrait)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (!panelVisible && !scrubOnly) 1f else 0f
                },
        ) {
if (portraitChrome) {
            // [合并] 本地竖屏 chrome 优先：竖屏视频在竖屏窗口里横向控件会挤成一排。
            PortraitFullscreenChrome(info, playback, actions, onPanelChanged, appearance, slots, scrub)
        } else {
            // [合并] 上游新增 portrait/deviceStatus/danmakuEnabled 参数。本地的「竖屏窗口」判定
            // 叫 portraitChrome（还叠了 portraitVideo），这里把窗口朝向单独传下去，
            // 供上游的时钟/刘海留白分支使用。
            FullscreenChromeMasks(appearance, windowPortrait, slots.deviceStatus)
            FullscreenHeader(info, actions, onPanelChanged, appearance, windowPortrait, playback.danmakuEnabled)
            FullscreenAuthor(info, actions, appearance, slots, windowPortrait)
            FullscreenTimeline(playback, actions, scrub, windowPortrait)
            // [本地修改] 底部横排控件只在横向 chrome 下画；竖屏 chrome 自带的
            // PortraitChromeControls 已包含进度/播放/时间/入口，二者同画会重叠成两套。
            // 上游合并冲突时保留本段（把这一行留在 else 分支内）。
            FullscreenBottomControls(info, playback, actions, onPanelChanged, appearance, windowPortrait)
        }
        }

        // 二级面板：统一右侧渐变遮罩
        if (panelVisible && lastPanel != FullscreenPanel.None) {
            FullscreenPanelHost(
                panel = lastPanel,
                info = info,
                playback = playback,
                actions = actions,
                onClose = { onPanelChanged(FullscreenPanel.None) },
                visible = panel != FullscreenPanel.None,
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
    val panelVisible = mutableStateOf(initial != FullscreenPanel.None)
}

@Composable
private fun rememberFullscreenPanelState(
    panel: FullscreenPanel, onPanelHidden: () -> Unit,
): FullscreenPanelPresentationStateHolder {
    val ui = remember { FullscreenPanelPresentationStateHolder(panel) }
    var lastPanel by ui.lastPanel
    var panelVisible by ui.panelVisible
    LaunchedEffect(panel) {
        if (panel != FullscreenPanel.None) {
            lastPanel = panel
            panelVisible = true
        } else if (panelVisible) {
            delay(264L)
            panelVisible = false
            onPanelHidden()
        }
    }
    return ui
}
