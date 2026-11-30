package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 封面底部压暗，让白色播放量/时长在任何封面上都可读；常量复用，避免每张卡每次重组重建 Brush。 */
private val CoverScrim = Brush.verticalGradient(listOf(Color.Transparent, Color(0x4D000000)))

@Composable
internal fun GridVideoCover(
    video: VideoItem,
    progress: Float,
    selectionEnabled: Boolean,
    selected: Boolean,
    reserveMeta: Boolean,
    blurred: Boolean = false,
    undoMessage: String? = null,
) {
    VideoCoverFrame(video, imageSize = 720, blurred = blurred, undoMessage = undoMessage) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(42.dp)
                .background(CoverScrim),
        )

        GridCoverMetrics(video, reserveMeta)

        // [本地修改] 多标签角标（充电/合作/恰饭），替代原单充电角标；上游合并冲突时保留本段。
        VideoCoverBadges(video)

        // 历史记录：封面底部一条已看进度
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(2.dp)
                    .background(MiuixTheme.colorScheme.primary),
            )
        }

        GridCoverSelection(selectionEnabled, selected)
    }
}
