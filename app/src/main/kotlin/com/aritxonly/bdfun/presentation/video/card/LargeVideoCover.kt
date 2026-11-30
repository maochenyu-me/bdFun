package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.VolumeOff
import top.yukonga.miuix.kmp.icon.extended.VolumeUp
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 大卡封面底部压暗；常量复用，避免每次重组重建 Brush。 */
private val LargeCoverScrim = Brush.verticalGradient(listOf(Color.Transparent, Color(0x66000000)))

@Composable
internal fun LargeVideoCover(
    video: VideoItem, progress: Float, blurred: Boolean = false, undoMessage: String? = null,
    media: (@Composable BoxScope.() -> Unit)? = null,
    muted: Boolean = true,
    onToggleMute: (() -> Unit)? = null,
) {
    VideoCoverFrame(video, imageSize = 1080, blurred = blurred, undoMessage = undoMessage, media = media) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(48.dp)
                .background(LargeCoverScrim),
        )
        LargeCoverMetrics(video)
        // [本地修改] 多标签角标（充电/合作/恰饭），替代原单充电角标；上游合并冲突时保留本段。
        VideoCoverBadges(video)
        if (onToggleMute != null) {
            LargeCoverMuteButton(muted, onToggleMute)
        }
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(2.dp)
                    .background(MiuixTheme.colorScheme.primary),
            )
        }
    }
}

/** 自动播放时的静音开关：和动态卡一样点一下切换声音，不跳转视频。 */
@Composable
private fun BoxScope.LargeCoverMuteButton(muted: Boolean, onToggleMute: () -> Unit) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 6.dp, bottom = 4.dp)
            .size(30.dp)
            .clip(CircleShape)
            .clickable(interactionSource = null, indication = null) { onToggleMute() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (muted) MiuixIcons.VolumeOff else MiuixIcons.VolumeUp,
            contentDescription = if (muted) "大卡自动播放静音" else "大卡自动播放声音",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}
