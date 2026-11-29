// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.feature.music.application.MusicPlayMode
import com.aritxonly.bdfun.feature.music.application.MusicPlayModeUi
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 封面上展示的曲目信息，从 UiState 投影而来。 */
data class MusicCoverContent(
    val title: String,
    val author: String,
    val lyricPreview: String,
    val playing: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
    val playMode: MusicPlayModeUi,
    val volume: Float,
)

/**
 * 封面页。
 *
 * 竖排是「封面 → 实时歌词预览 → 标题/UP → 进度 → 传输 → 音量 → 次级按钮」，
 * 横排把封面放左边、其余信息放右边。封面统一静态圆角卡片（不做旋转唱片）。
 */
@Composable
internal fun MusicCoverPage(
    content: MusicCoverContent,
    transport: MusicTransportActions,
    preferences: MusicPreferenceActions,
    onOpenQueue: () -> Unit,
    onOpenMore: () -> Unit,
    layout: MusicLayoutSpec,
    cover: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress =
        if (content.durationMs > 0L) (content.positionMs.toFloat() / content.durationMs).coerceIn(0f, 1f) else 0f
    // 播放时封面极轻微放大、停住时回原尺寸：给「在放」一个不打扰的视觉线索。
    val coverScale by animateFloatAsState(if (content.playing) 1f else 0.985f, label = "coverScale")

    Box(modifier = modifier.fillMaxSize()) {
        if (layout.mode == MusicLayout.SideBySide) {
            MusicSideBySideLayout(content, transport, preferences, onOpenQueue, onOpenMore, layout, cover, coverScale, progress)
        } else {
            MusicStackedLayout(content, transport, preferences, onOpenQueue, onOpenMore, layout, cover, coverScale, progress)
        }
    }
}

@Composable
private fun MusicSideBySideLayout(
    content: MusicCoverContent,
    transport: MusicTransportActions,
    preferences: MusicPreferenceActions,
    onOpenQueue: () -> Unit,
    onOpenMore: () -> Unit,
    layout: MusicLayoutSpec,
    cover: @Composable (Modifier) -> Unit,
    coverScale: Float,
    progress: Float,
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(40.dp),
    ) {
        MusicCoverCard(layout, coverScale, cover)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            MusicTitleBlock(title = content.title, author = content.author)
            Spacer(Modifier.height(20.dp))
            MusicProgressRow(progress, content.positionMs, content.durationMs, transport)
            Spacer(Modifier.height(20.dp))
            MusicTransportRow(content.playing, content.hasPrevious, content.hasNext, transport)
            Spacer(Modifier.height(18.dp))
            MusicSecondaryRow(content.playMode, preferences, onOpenQueue, onOpenMore)
        }
    }
}

@Composable
private fun MusicStackedLayout(
    content: MusicCoverContent,
    transport: MusicTransportActions,
    preferences: MusicPreferenceActions,
    onOpenQueue: () -> Unit,
    onOpenMore: () -> Unit,
    layout: MusicLayoutSpec,
    cover: @Composable (Modifier) -> Unit,
    coverScale: Float,
    progress: Float,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MusicCoverCard(layout, coverScale, cover)
        Spacer(Modifier.height(14.dp))
        // 实时歌词预览：当前行，超长截断，最多两行。
        Text(
            text = content.lyricPreview,
            color = MusicColors.primary,
            style = MiuixTheme.textStyles.title3,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(14.dp))
        MusicTitleBlock(title = content.title, author = content.author)
        Spacer(Modifier.height(12.dp))
        MusicProgressRow(progress, content.positionMs, content.durationMs, transport)
        Spacer(Modifier.height(10.dp))
        MusicTransportRow(content.playing, content.hasPrevious, content.hasNext, transport)
        Spacer(Modifier.height(10.dp))
        MusicSecondaryRow(content.playMode, preferences, onOpenQueue, onOpenMore)
        Spacer(Modifier.height(6.dp))
        MusicVolumeRow(content.volume, transport)
    }
}

@Composable
private fun MusicCoverCard(
    layout: MusicLayoutSpec,
    scale: Float,
    cover: @Composable (Modifier) -> Unit,
) {
    Box(modifier = Modifier.size(layout.coverSizeDp.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
        cover(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)))
    }
}

/** 次级按钮：播放模式、队列、更多。 */
@Composable
private fun MusicSecondaryRow(
    playMode: MusicPlayModeUi,
    preferences: MusicPreferenceActions,
    onOpenQueue: () -> Unit,
    onOpenMore: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicCapsule(
            label = playMode.label,
            selected = playMode.shuffling || playMode.mode != MusicPlayMode.Sequential,
            onClick = preferences.onCyclePlayMode,
        )
        MusicCapsule(label = "队列", selected = false, onClick = onOpenQueue)
        MusicCapsule(label = "更多", selected = false, onClick = onOpenMore)
    }
}

/** 进度行：细滑条 + 左「已播」右「剩余」。 */
@Composable
private fun MusicProgressRow(
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    transport: MusicTransportActions,
) {
    Column(Modifier.fillMaxWidth()) {
        MusicSlider(
            value = progress,
            onValueChange = { fraction -> transport.onSeek((fraction * durationMs).toLong()) },
            onValueChangeFinished = transport.onSeekFinished,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMusicTime(positionMs), color = MusicColors.secondary, style = MiuixTheme.textStyles.footnote1)
            // 剩余时间用负号，与 B 站播放器一致。
            Text(
                text = "-" + formatMusicTime((durationMs - positionMs).coerceAtLeast(0L)),
                color = MusicColors.secondary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
    }
}

/** 音量行：只调应用内音量，不接管系统音量。 */
@Composable
private fun MusicVolumeRow(volume: Float, transport: MusicTransportActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("音量", color = MusicColors.tertiary, style = MiuixTheme.textStyles.footnote1)
        MusicSlider(
            value = volume,
            onValueChange = transport.onVolumeChange,
            onValueChangeFinished = {},
            modifier = Modifier.weight(1f),
        )
    }
}