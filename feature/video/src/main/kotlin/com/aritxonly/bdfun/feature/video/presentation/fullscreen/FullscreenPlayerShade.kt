package com.aritxonly.bdfun.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.dp

internal fun Modifier.fullscreenPlayerShade(
    portrait: Boolean,
    comments: Boolean,
    controlsOpacity: () -> Float,
    panelOpacity: () -> Float,
): Modifier = drawWithCache {
    val topHeight = (if (portrait) 260.dp else 190.dp).toPx()
    val bottomHeight = 235.dp.toPx()
    val screenHeight = size.height.coerceAtLeast(1f)
    val bandHeight = (topHeight + bottomHeight).coerceAtLeast(screenHeight)
    val top = topHeight / bandHeight
    val bottom = bottomHeight / bandHeight
    val controls = Brush.verticalGradient(
        0f to Color.Black.copy(alpha = 0.62f),
        top * 0.5f to Color.Black.copy(alpha = 0.25f),
        top to Color.Transparent,
        (1f - bottom).coerceAtLeast(top) to Color.Transparent,
        1f - bottom * 0.55f to Color.Black.copy(alpha = 0.35f),
        1f to Color.Black.copy(alpha = 0.82f),
    )
    val panel = fullscreenPanelGradient(comments)
    val bounds = Rect(Offset.Zero, size)
    val shadePaint = Paint()
    onDrawBehind {
        val outgoing = controlsOpacity()
        val incoming = panelOpacity()
        if (outgoing > 0f && incoming > 0f) {
            // 两份遮罩先在透明层内按比例相加，避免叠盖造成中途突然变亮。
            val canvas = drawContext.canvas
            canvas.saveLayer(bounds, shadePaint)
            drawRect(controls, alpha = outgoing)
            drawRect(panel, alpha = incoming, blendMode = BlendMode.Plus)
            canvas.restore()
        } else if (incoming > 0f) {
            drawRect(panel, alpha = incoming)
        } else if (outgoing > 0f) {
            drawRect(controls, alpha = outgoing)
        }
    }
}

private fun fullscreenPanelGradient(comments: Boolean): Brush = Brush.horizontalGradient(
    0f to Color.Transparent,
    (if (comments) 0.28f else 0.25f) to Color.Transparent,
    (if (comments) 0.48f else 0.45f) to Color.Black.copy(alpha = 0.25f),
    (if (comments) 0.62f else 0.58f) to Color.Black.copy(alpha = 0.74f),
    (if (comments) 0.72f else 0.68f) to Color.Black.copy(alpha = 0.95f),
    1f to Color.Black,
)
