// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.article.ArticleContentBlock
import com.aritxonly.bdfun.core.model.article.ArticleTextSpan
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 文章正文块渲染：每个块都是普通 Compose，不引入 WebView。 */
@Composable
internal fun ArticleBlocks(
    blocks: List<ArticleContentBlock>,
    onImageClick: (String) -> Unit,
    onLinkClick: (String) -> Unit,
) {
    // [本地新增] 逐块复用同一个渲染入口：大纲跳转时每个块是独立的 Lazy item。
    blocks.forEach { block -> ArticleBlock(block, onImageClick, onLinkClick) }
}

/**
 * [本地新增] 单块渲染入口。
 *
 * 抽出来是为了让正文能按块作为 LazyList item 组合，
 * 正文大纲才能按块下标精确滚动；块本身的渲染与整体渲染完全一致。
 */
@Composable
internal fun ArticleBlock(
    block: ArticleContentBlock,
    onImageClick: (String) -> Unit,
    onLinkClick: (String) -> Unit,
) {
    when (block) {
                is ArticleContentBlock.Heading -> Text(
                    text = block.spans.annotated(onLinkClick),
                    color = contentColor(),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
                )
                is ArticleContentBlock.Paragraph -> Text(
                    text = block.spans.annotated(onLinkClick),
                    color = contentColor(),
                    fontSize = 16.sp,
                    lineHeight = 27.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                )
                is ArticleContentBlock.Quote -> Text(
                    text = block.spans.annotated(onLinkClick),
                    // [本地修改] 引用块用正文主色：原来用 secondaryColor() 配 surfaceContainer 背景，
                    // 深色模式下两者亮度接近，引用里的字几乎看不清。
                    color = contentColor(),
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(quoteBackground())
                        .padding(12.dp),
                )
                is ArticleContentBlock.ListBlock -> ArticleListBlock(block, onLinkClick)
                is ArticleContentBlock.Code -> Text(
                    text = block.content,
                    color = contentColor(),
                    fontSize = 13.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(codeBackground())
                        .padding(12.dp),
                )
                is ArticleContentBlock.Image -> ArticleImage(block, onImageClick)
                is ArticleContentBlock.MediaCard -> ArticleMediaCardView(block.card, onLinkClick)
    }
}

@Composable
private fun ArticleListBlock(block: ArticleContentBlock.ListBlock, onLinkClick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        block.items.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(
                    text = if (block.ordered) "${index + 1}. " else "• ",
                    color = secondaryColor(),
                    fontSize = 15.sp,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = item.spans.annotated(onLinkClick).let {
                        if (it.text == item.text) AnnotatedString(item.text) else it
                    },
                    color = contentColor(),
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun List<ArticleTextSpan>.annotated(onLinkClick: (String) -> Unit): AnnotatedString {
    val spans = this
    val base = contentColor()
    val dark = isDarkBackground()
    return buildAnnotatedString {
        spans.forEach { span ->
            // [本地修改] 富文本颜色要按主题做可读性校正：专栏编辑器会写死 #000000 / #333333
            // 这类「白底黑字」的颜色，深色模式下直接使用会看不清。
            // 只在颜色本身在当背景上足够可读时才保留，否则回退到主题正文色。
            val spanColor = span.colorArgb?.let { Color(it) }
                ?.takeIf { isReadableOn(it, dark) }
                ?: base
            val style = SpanStyle(
                color = spanColor,
                fontSize = span.fontSizeSp?.sp ?: TextUnit.Unspecified,
                fontWeight = if (span.bold) FontWeight.Bold else null,
                fontStyle = if (span.italic) FontStyle.Italic else null,
                textDecoration = if (span.strikethrough) TextDecoration.LineThrough else null,
            )
            val link = span.link
            if (link != null) {
                pushStringAnnotation(tag = "link", annotation = link)
                withStyle(style.copy(color = linkColor())) { append(span.text) }
                pop()
            } else {
                withStyle(style) { append(span.text) }
            }
        }
    }
}

/** 当前页面按深色还是浅色绘制（影响富文本颜色的可读性判定）。 */
@Composable
private fun isDarkBackground(): Boolean {
    val color = MiuixTheme.colorScheme.onBackground
    return (color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f) > 0.5f
}

/**
 * 颜色在当背景上是否可读。
 *
 * 深色背景要求文字足够亮、浅色背景要求足够暗；灰阶接近背景色的（例如深灰字配深色底）
 * 一律判为不可读，回退到主题色，避免出现「看不清」的正文。
 */
private fun isReadableOn(color: Color, darkBackground: Boolean): Boolean {
    val luminance = color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f
    return if (darkBackground) luminance >= 0.45f else luminance <= 0.72f
}

@Composable
private fun contentColor() = MiuixTheme.colorScheme.onBackground

@Composable
private fun secondaryColor() = MiuixTheme.colorScheme.onBackgroundVariant

@Composable
private fun linkColor() = MiuixTheme.colorScheme.primary

@Composable
private fun quoteBackground() = MiuixTheme.colorScheme.surfaceContainer

@Composable
private fun codeBackground() = MiuixTheme.colorScheme.surfaceContainerHigh
