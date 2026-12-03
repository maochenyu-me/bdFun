package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import coil.compose.AsyncImage
import kotlin.math.roundToInt

private data class ComposerEmote(val start: Int, val end: Int, val display: Int, val url: String)

/** 只在显示时替换表情名，输入法和发送仍使用原始文本。 */
internal class ComposerEmoteTransformation(private val text: String, emotes: Map<String, String>) : VisualTransformation {
    private val matches: List<ComposerEmote>
    private val displayText: String
    init {
        val result = StringBuilder()
        val found = mutableListOf<ComposerEmote>()
        var i = 0
        while (i < text.length) {
            val end = if (text[i] == '[') text.indexOf(']', i + 1) else -1
            val token = if (end >= 0) text.substring(i, end + 1) else ""
            val url = emotes[token] ?: emotes[token.removePrefix("[").removeSuffix("]")]
            if (url != null) {
                found += ComposerEmote(i, end + 1, result.length, url)
                result.append('\u2003')
                i = end + 1
            } else {
                result.append(text[i++])
            }
        }
        matches = found
        displayText = result.toString()
    }
    private val offsets = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int {
            var removed = 0
            for (m in matches) {
                if (offset <= m.start) break
                if (offset < m.end) return m.display
                removed += m.end - m.start - 1
            }
            return offset - removed
        }
        override fun transformedToOriginal(offset: Int): Int {
            var added = 0
            for (m in matches) {
                if (offset <= m.display) break
                added += m.end - m.start - 1
            }
            return offset + added
        }
    }
    override fun filter(text: AnnotatedString) =
        if (text.text == this.text) TransformedText(AnnotatedString(displayText), offsets)
        else VisualTransformation.None.filter(text)
    fun cursor(offset: Int) = offsets.originalToTransformed(offset)
    @Composable fun Images(layout: TextLayoutResult?, scroll: Float) {
        if (matches.isEmpty() || layout == null || layout.layoutInput.text.text != displayText) return
        val density = LocalDensity.current
        val loader = emoteImageLoader()
        matches.forEach { m ->
            val rect = layout.getBoundingBox(m.display)
            val side = minOf(rect.width, rect.height)
            AsyncImage(model = m.url, imageLoader = loader, contentDescription = null,
                modifier = Modifier.offset { IntOffset(rect.left.roundToInt(), (rect.top + (rect.height - side) / 2 - scroll).roundToInt()) }
                    .size(with(density) { side.toDp() }))
        }
    }
}

/** 用文本排版给表情留位，图片绘制在可见输入区域内。 */
@Composable
internal fun ComposerEmoteDecoration(
    transformation: ComposerEmoteTransformation,
    layout: TextLayoutResult?, selection: Int,
    placeholder: @Composable () -> Unit, inner: @Composable () -> Unit,
) {
    var height by remember { mutableStateOf(0) }
    var scroll by remember { mutableStateOf(0f) }
    val currentLayout = layout
    if (currentLayout != null && height > 0) {
        val cursor = transformation.cursor(selection).coerceIn(0, currentLayout.layoutInput.text.length)
        val rect = currentLayout.getCursorRect(cursor)
        val maxScroll = (currentLayout.size.height - height).coerceAtLeast(0).toFloat()
        scroll = when {
            rect.bottom - scroll > height -> rect.bottom - height
            rect.top < scroll -> rect.top
            else -> scroll
        }.coerceIn(0f, maxScroll)
    }
    Box(Modifier.clipToBounds().onSizeChanged { height = it.height }) {
        placeholder()
        inner()
        transformation.Images(currentLayout, scroll)
    }
}
