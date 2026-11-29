package com.aritxonly.bdfun.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.group
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.DislikeSelected
import top.yukonga.miuix.kmp.icon.glass.LikeSelected

// 线宽按 Forward / Reply 的视口比例取值，左右各移少许给描边留出间隔。
internal object MiuixReactionIcons {
    private val likeFilled get() = MiuixIcons.Glass.Light.LikeSelected
    private val dislikeFilled get() = MiuixIcons.Glass.Light.DislikeSelected
    private val likeOutline by lazy { outlineOf(likeFilled) }
    private val dislikeOutline by lazy { outlineOf(dislikeFilled) }

    fun like(selected: Boolean): ImageVector = if (selected) likeFilled else likeOutline
    fun dislike(selected: Boolean): ImageVector = if (selected) dislikeFilled else dislikeOutline
}

private fun outlineOf(source: ImageVector): ImageVector {
    val glyph = source.root[0] as VectorGroup
    val contours = (glyph[0] as VectorPath).pathData
    val cuffStart = contours.indexOfLast { it is PathNode.MoveTo }
    return ImageVector.Builder(
        name = "${source.name}.Outline",
        defaultWidth = source.defaultWidth,
        defaultHeight = source.defaultHeight,
        viewportWidth = source.viewportWidth,
        viewportHeight = source.viewportHeight,
    ).apply {
        group(
            scaleX = glyph.scaleX,
            scaleY = glyph.scaleY,
            translationX = glyph.translationX,
            translationY = glyph.translationY,
        ) {
            group(translationX = 28f) {
                addReactionContour(contours.subList(0, cuffStart))
            }
            group(translationX = -28f) {
                addReactionContour(contours.subList(cuffStart, contours.size))
            }
        }
    }.build()
}

private fun ImageVector.Builder.addReactionContour(path: List<PathNode>) {
    addPath(
        pathData = path,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 96f,
        strokeLineJoin = StrokeJoin.Round,
    )
}
