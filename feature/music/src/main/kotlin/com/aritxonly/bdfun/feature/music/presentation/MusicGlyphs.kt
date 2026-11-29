// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

/**
 * 音乐页的播放图标。
 *
 * 用 Canvas 画而不是引 drawable：音乐页只有三个图形（播放/暂停/切歌），
 * 加资源会在上游合并时多出一批 `res/` 冲突面；纯绘制也不随主题变色。
 */
@Composable
fun MusicPlayGlyph(playing: Boolean, tint: Color = Color.Black, modifier: Modifier = Modifier) {
    if (playing) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(7.dp).height(24.dp).clip(CircleShape).background(tint))
            Box(Modifier.width(7.dp).height(24.dp).clip(CircleShape).background(tint))
        }
    } else {
        Canvas(modifier = modifier.size(26.dp)) {
            val path = Path().apply {
                moveTo(size.width * 0.18f, 0f)
                lineTo(size.width * 0.18f, size.height)
                lineTo(size.width * 0.95f, size.height * 0.5f)
                close()
            }
            drawPath(path, tint)
        }
    }
}

/**
 * 切歌图标：竖条 + 三角，几何照 Material `Icons.Filled.SkipPrevious/SkipNext`
 * （BiliPai 的听视频页用的就是这一套）。
 *
 * [previous] = true 画 `|◀`：竖条在左、三角尖朝左；false 画 `▶|`：三角尖朝右、竖条在右。
 *
 * 之前用「画一个再水平镜像」得到另一侧，结果把上一首镜像成了下一首的形状
 * （竖条跑到外侧、尖朝反方向），所以这里两个方向各画一份，不再依赖镜像。
 */
@Composable
fun MusicSkipGlyph(previous: Boolean, tint: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val barWidth = size.width * 0.13f
        val barX = if (previous) size.width * 0.10f else size.width * 0.77f
        drawRoundRect(
            color = tint,
            topLeft = androidx.compose.ui.geometry.Offset(barX, size.height * 0.12f),
            size = androidx.compose.ui.geometry.Size(barWidth, size.height * 0.76f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth * 0.35f),
        )
        // 三角贴着竖条内侧，尖端朝 [previous] 的方向。
        // 注意三点顺序：底边两个端点 → 尖端。尖端写在错误的 x 上就会变成另一个方向的图标
        // （上一版把 previous 的尖端写到 0.90，结果和 next 长得一样）。
        val path = Path().apply {
            if (previous) {
                // |◀ 三角：底边在右（贴竖条内侧），尖朝左
                moveTo(size.width * 0.90f, size.height * 0.12f)
                lineTo(size.width * 0.90f, size.height * 0.88f)
                lineTo(size.width * 0.33f, size.height * 0.5f)
            } else {
                // ▶| 三角：底边在左（贴竖条内侧），尖朝右
                moveTo(size.width * 0.10f, size.height * 0.12f)
                lineTo(size.width * 0.10f, size.height * 0.88f)
                lineTo(size.width * 0.67f, size.height * 0.5f)
            }
            close()
        }
        drawPath(path, tint)
    }
}