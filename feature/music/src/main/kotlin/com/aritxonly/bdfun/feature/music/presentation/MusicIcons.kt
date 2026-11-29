// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 顶栏与面板用的小图标。
 *
 * 与播放图标同理：纯 Canvas 绘制，不加 drawable 资源，
 * 避免上游合并时在 `res/` 里多出一批冲突面。
 */
@Composable
fun MusicArrowGlyph(tint: Color = MusicColors.primary, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val stroke = size.minDimension * 0.09f
        val path = Path().apply {
            moveTo(size.width * 0.62f, size.height * 0.18f)
            lineTo(size.width * 0.32f, size.height * 0.5f)
            lineTo(size.width * 0.62f, size.height * 0.82f)
        }
        drawPath(path, tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

@Composable
fun MusicDotsGlyph(tint: Color = MusicColors.primary, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val radius = size.minDimension * 0.09f
        val y = size.height / 2f
        listOf(0.22f, 0.5f, 0.78f).forEach { x ->
            drawCircle(tint, radius, center = androidx.compose.ui.geometry.Offset(size.width * x, y))
        }
    }
}

@Composable
fun MusicCloseGlyph(tint: Color = MusicColors.primary, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val stroke = size.minDimension * 0.1f
        drawLine(tint, start = androidx.compose.ui.geometry.Offset(0.22f * size.width, 0.22f * size.height),
            end = androidx.compose.ui.geometry.Offset(0.78f * size.width, 0.78f * size.height),
            strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, start = androidx.compose.ui.geometry.Offset(0.78f * size.width, 0.22f * size.height),
            end = androidx.compose.ui.geometry.Offset(0.22f * size.width, 0.78f * size.height),
            strokeWidth = stroke, cap = StrokeCap.Round)
    }
}