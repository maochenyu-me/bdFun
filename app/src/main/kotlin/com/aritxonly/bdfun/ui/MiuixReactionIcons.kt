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
    private val likeOutline by lazy { outlineOf(likeFilled, normalizeLike = true) }
    private val commentLikeOutline by lazy { insideOutlineOf(likeFilled) }
    private val dislikeOutline by lazy { outlineOf(dislikeFilled) }

    fun like(selected: Boolean): ImageVector = if (selected) likeFilled else likeOutline
    fun commentLike(selected: Boolean): ImageVector = if (selected) likeFilled else commentLikeOutline
    fun dislike(selected: Boolean): ImageVector = if (selected) dislikeFilled else dislikeOutline
}

/** 评论区的描边裁在填充轮廓内，切换时两个状态共用像素外框。 */
private fun insideOutlineOf(source: ImageVector): ImageVector {
    val glyph = source.root[0] as VectorGroup
    val contours = (glyph[0] as VectorPath).pathData
    return ImageVector.Builder(
        name = "${source.name}.CommentOutline",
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
            clipPathData = contours,
        ) {
            addPath(
                pathData = contours,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 176f,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
}

private fun outlineOf(source: ImageVector, normalizeLike: Boolean = false): ImageVector {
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
            // 描边向外扩 48 个视口单位，且两段各偏移 28；按原图轮廓边界缩回，
            // 避免点赞状态切换时图标尺寸跳变。仅点赞使用这一组源图坐标。
            group(
                scaleX = if (normalizeLike) 0.867f else 1f,
                scaleY = if (normalizeLike) 0.906f else 1f,
                pivotX = 675f, pivotY = 398.3f,
            ) {
                group(translationX = 28f) {
                    addReactionContour(contours.subList(0, cuffStart))
                }
                group(translationX = -28f) {
                    addReactionContour(contours.subList(cuffStart, contours.size))
                }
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
