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
    Column {
        blocks.forEach { block ->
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
                    color = secondaryColor(),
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
    return buildAnnotatedString {
        spans.forEach { span ->
            val style = SpanStyle(
                color = span.colorArgb?.let { Color(it) } ?: contentColor(),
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
