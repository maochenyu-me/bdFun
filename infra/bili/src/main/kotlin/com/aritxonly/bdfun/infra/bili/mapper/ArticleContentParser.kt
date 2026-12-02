// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.model.article.*
import org.json.JSONArray
import org.json.JSONObject

/**
 * 专栏正文解析：三路输入择优，对齐 BiliPai 的 `parseArticleContentBlocks`。
 *
 * 1. `structuredParagraphs`：opus 结构化段落（`para_type` 2 图片 / 3 行内图 / 4 引用 /
 *    5 列表 / 6 链接卡 / 7 代码，其余按 text/heading 的 nodes 解析）。
 * 2. `ops`：Opus 文档的富文本 op 列表（本实现只抽纯文本，复杂 op 由段落路覆盖）。
 * 3. `htmlContent`：老专栏的 HTML（正则抓 h/p/pre/blockquote/li/figure/img）。
 *
 * 输出按信息量取最丰富的一路，避免三路重复堆叠成一篇长文。
 */
internal fun parseArticleContentBlocks(
    structuredParagraphs: List<JSONObject>,
    htmlContent: String?,
    ops: List<JSONObject> = emptyList(),
): List<ArticleContentBlock> {
    val structured = structuredParagraphs.flatMap(::parseStructuredParagraph).mergeAdjacentLists()
    val html = if (structured.isEmpty() && ops.isEmpty()) parseHtmlBlocks(htmlContent) else emptyList()
    return selectRicher(structured, html)
}

private fun List<ArticleContentBlock>.mergeAdjacentLists(): List<ArticleContentBlock> {
    if (isEmpty()) return this
    val result = mutableListOf<ArticleContentBlock>()
    for (block in this) {
        val last = result.lastOrNull()
        if (block is ArticleContentBlock.ListBlock && last is ArticleContentBlock.ListBlock &&
            block.ordered == last.ordered
        ) {
            result[result.lastIndex] = last.copy(items = last.items + block.items)
        } else {
            result += block
        }
    }
    return result
}

/** 按「块数 + 正文长度」挑信息量最大的一路。 */
private fun selectRicher(vararg candidates: List<ArticleContentBlock>): List<ArticleContentBlock> =
    candidates.maxByOrNull { blocks ->
        blocks.sumOf { block ->
            when (block) {
                is ArticleContentBlock.Heading -> block.text.length + 20
                is ArticleContentBlock.Paragraph -> block.text.length
                is ArticleContentBlock.Quote -> block.text.length + 10
                is ArticleContentBlock.ListBlock -> block.items.sumOf { it.text.length + 4 }
                is ArticleContentBlock.Code -> block.content.length + 10
                is ArticleContentBlock.Image -> 40
                is ArticleContentBlock.MediaCard -> 30
            }
        }
    }.orEmpty()

private fun parseStructuredParagraph(paragraph: JSONObject): List<ArticleContentBlock> {
    return when (paragraph.optInt("para_type", 0)) {
        2 -> extractImages(paragraph)
        3 -> extractLineImage(paragraph)
        4 -> extractQuote(paragraph)
        5 -> extractList(paragraph)
        6 -> extractLinkCard(paragraph).ifEmpty { extractTextBlocks(paragraph) }
        7 -> extractCode(paragraph)
        else -> extractTextBlocks(paragraph)
    }
}

private fun extractTextBlocks(paragraph: JSONObject): List<ArticleContentBlock> {
    val blocks = mutableListOf<ArticleContentBlock>()
    paragraph.optJSONObject("heading")?.let { rich ->
        parseInlineRich(rich).takeIf { it.first.isNotBlank() }?.let { (text, spans) ->
            blocks += ArticleContentBlock.Heading(text, spans)
        }
    }
    paragraph.optJSONObject("text")?.let { rich ->
        val (text, spans) = parseInlineRich(rich)
        if (text.isNotBlank()) {
            val fontSize = maxFontSize(rich)
            blocks += if (fontSize >= 22) {
                ArticleContentBlock.Heading(text, spans)
            } else {
                ArticleContentBlock.Paragraph(text, spans)
            }
        }
    }
    blocks += extractImages(paragraph)
    blocks += extractLineImage(paragraph)
    return blocks
}

private fun extractQuote(paragraph: JSONObject): List<ArticleContentBlock> {
    val rich = paragraph.optJSONObject("text") ?: return emptyList()
    val (text, spans) = parseInlineRich(rich)
    return if (text.isBlank()) emptyList() else listOf(ArticleContentBlock.Quote(text, spans))
}

private fun extractList(paragraph: JSONObject): List<ArticleContentBlock> {
    val list = paragraph.optJSONObject("list") ?: return emptyList()
    val ordered = list.optInt("style", 0) == 1
    val items = list.optJSONArray("items").objects().mapNotNull { item ->
        val (text, spans) = parseInlineNodes(item.optJSONArray("nodes"))
        text.takeIf { it.isNotBlank() }?.let { ListItem(it, spans) }
    }
    return if (items.isEmpty()) emptyList() else listOf(ArticleContentBlock.ListBlock(ordered, items))
}

private fun extractCode(paragraph: JSONObject): List<ArticleContentBlock> {
    val code = paragraph.optJSONObject("code") ?: return emptyList()
    val content = decodeHtmlEntities(code.optString("content")).trim()
    return if (content.isBlank()) emptyList() else listOf(
        ArticleContentBlock.Code(
            language = code.optString("lang").removePrefix("language-").trim(),
            content = content,
        ),
    )
}

private fun extractImages(paragraph: JSONObject): List<ArticleContentBlock> {
    val results = mutableListOf<ArticleContentBlock>()
    collectPics(paragraph.opt("pic")).forEach { parseImage(it)?.let(results::add) }
    if (results.isEmpty()) collectPics(paragraph.opt("pics")).forEach { parseImage(it)?.let(results::add) }
    return results
}

private fun extractLineImage(paragraph: JSONObject): List<ArticleContentBlock> {
    val pic = paragraph.optJSONObject("line")?.optJSONObject("pic") ?: return emptyList()
    return parseImage(pic)?.let(::listOf).orEmpty()
}

private fun collectPics(element: Any?): List<JSONObject> {
    if (element == null) return emptyList()
    if (element is JSONArray) return element.objects()
    val obj = element as? JSONObject ?: return emptyList()
    val nested = obj.optJSONArray("pics")
    if (nested != null) return nested.objects()
    return listOf(obj)
}

private fun parseImage(image: JSONObject): ArticleContentBlock.Image? {
    val url = image.optString("url").trim()
    return if (url.isBlank()) null else ArticleContentBlock.Image(
        url = normalizeImageUrl(url),
        width = image.optInt("width", 0),
        height = image.optInt("height", 0),
    )
}

internal fun normalizeImageUrl(raw: String): String = when {
    raw.startsWith("//") -> "https:$raw"
    raw.startsWith("http://") -> raw.replaceFirst("http://", "https://")
    else -> raw
}

/** 链接卡：只提取能明确识别的类型，避免把不知道的卡当成正文文字。 */
private fun extractLinkCard(paragraph: JSONObject): List<ArticleContentBlock> {
    val cardRoot = paragraph.optJSONObject("link_card")?.optJSONObject("card")
        ?: paragraph.optJSONObject("card")
        ?: return emptyList()
    if (cardRoot.optString("type") == "LINK_CARD_TYPE_GOODS") return emptyList()
    val nested = listOf("ugc", "common", "opus", "live", "music", "vote")
        .firstNotNullOfOrNull { cardRoot.optJSONObject(it) } ?: return emptyList()
    val title = nested.optString("title").ifBlank { nested.optString("name") }
    if (title.isBlank() || title == "undefined") return emptyList()
    val kind = when {
        cardRoot.has("ugc") -> ArticleLinkCardKind.Video
        cardRoot.has("live") -> ArticleLinkCardKind.Live
        cardRoot.has("music") -> ArticleLinkCardKind.Music
        cardRoot.has("vote") -> ArticleLinkCardKind.Vote
        else -> ArticleLinkCardKind.Unknown
    }
    val targetId = nested.optString("bvid")
        .ifBlank { nested.optString("aid").takeIf { it != "0" }.orEmpty() }
        .ifBlank { nested.optString("id").takeIf { it != "0" }.orEmpty() }
    return listOf(
        ArticleContentBlock.MediaCard(
            ArticleLinkCard(
                kind = kind,
                title = title.trim(),
                cover = normalizeImageUrl(nested.optString("cover").ifBlank { nested.optString("pic") }),
                targetId = targetId,
                subtitle = nested.optString("desc").ifBlank { nested.optString("subtitle") },
            ),
        ),
    )
}

/** 内联富文本：返回 (纯文本, span 列表)。 */
private fun parseInlineRich(element: JSONObject): Pair<String, List<ArticleTextSpan>> =
    parseInlineNodes(element.optJSONArray("nodes"))

private fun parseInlineNodes(nodes: JSONArray?): Pair<String, List<ArticleTextSpan>> {
    if (nodes == null) return "" to emptyList()
    val plain = StringBuilder()
    val spans = mutableListOf<ArticleTextSpan>()
    for (node in nodes.objects()) {
        val word = node.optJSONObject("word")
        val rich = node.optJSONObject("rich")
        val text = word?.optString("words")
            ?.takeIf { it.isNotBlank() }
            ?: rich?.optString("text")
                ?.takeIf { it.isNotBlank() }
                ?: rich?.optString("orig_text")
                    ?.takeIf { it.isNotBlank() }
                    ?: rich?.optJSONObject("emoji")?.optString("text")
                        ?.takeIf { it.isNotBlank() }
                        ?: node.optJSONObject("formula")?.optString("latex_content")
                            ?.takeIf { it.isNotBlank() }
                            ?: continue
        plain.append(text)
        val style = word?.optJSONObject("style")
        val fontSize = word?.optInt("font_size", 0)?.takeIf { it in 8..64 }
        val color = word?.optString("color")?.let(::parseArticleColor)
        val bold = style?.optBoolean("bold") == true || style?.optInt("bold", 0) == 1
        val italic = style?.optBoolean("italic") == true || style?.optInt("italic", 0) == 1
        val strike = style?.optBoolean("strikethrough") == true || style?.optInt("strikethrough", 0) == 1
        val link = rich?.optString("jump_url")?.takeIf { it.isNotBlank() }
        spans += ArticleTextSpan(
            text = text,
            fontSizeSp = fontSize,
            colorArgb = color,
            bold = bold,
            italic = italic,
            strikethrough = strike,
            link = link,
        )
    }
    return plain.toString().trim() to spans
}

private fun maxFontSize(element: JSONObject): Int =
    element.optJSONArray("nodes")?.objects()?.maxOfOrNull {
        it.optJSONObject("word")?.optInt("font_size", 0) ?: 0
    } ?: 0

internal fun parseArticleColor(raw: String?): Long? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    val hex = when {
        value.startsWith("#") -> value.substring(1)
        value.startsWith("rgb(", ignoreCase = true) -> value.substringAfter("(")
            .substringBefore(")")
            .split(",", ";")
            .mapNotNull { it.trim().toIntOrNull() }
            .takeIf { it.size >= 3 }
            ?.joinToString("") { it.coerceIn(0, 255).toString(16).padStart(2, '0') }
            ?: return null
        else -> return null
    }
    return when (hex.length) {
        6 -> hex.toLongOrNull(16)?.let { 0xFF000000L or it }
        8 -> hex.toLongOrNull(16)
        else -> null
    }
}

private fun decodeHtmlEntities(raw: String): String = raw
    .replace("&quot;", "\"").replace("&#34;", "\"")
    .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
    .replace("&nbsp;", " ").replace("&#39;", "'").replace("&apos;", "'")

private val htmlBlockRegex =
    Regex("""(?is)<(h[1-6]|p|pre|blockquote|li|figure)\b[^>]*>(.*?)</\1>|<img\b[^>]*>""")

private fun parseHtmlBlocks(html: String?): List<ArticleContentBlock> {
    if (html.isNullOrBlank() || html.trimStart().startsWith("{")) return emptyList()
    val blocks = mutableListOf<ArticleContentBlock>()
    htmlBlockRegex.findAll(html).forEach { match ->
        val tag = match.groupValues.getOrNull(1).orEmpty().lowercase()
        val content = if (tag.isBlank()) match.value else match.groupValues[2]
        when {
            tag.startsWith("h") -> cleanupHtmlText(content).takeIf { it.isNotBlank() }?.let {
                blocks += ArticleContentBlock.Heading(it)
            }
            tag == "p" -> cleanupHtmlText(content).takeIf { it.isNotBlank() }?.let {
                blocks += ArticleContentBlock.Paragraph(it)
            }
            tag == "blockquote" -> cleanupHtmlText(content).takeIf { it.isNotBlank() }?.let {
                blocks += ArticleContentBlock.Quote(it)
            }
            tag == "pre" -> decodeHtmlEntities(cleanupHtmlText(content)).takeIf { it.isNotBlank() }?.let {
                blocks += ArticleContentBlock.Code("", it)
            }
            tag == "li" -> cleanupHtmlText(content).takeIf { it.isNotBlank() }?.let {
                blocks += ArticleContentBlock.ListBlock(false, listOf(ListItem(it)))
            }
            tag == "figure" -> cleanupHtmlText(content).takeIf { it.isNotBlank() }?.let {
                blocks += ArticleContentBlock.Paragraph(it)
            }
            match.value.startsWith("<img", ignoreCase = true) -> parseHtmlImage(match.value)?.let(blocks::add)
        }
    }
    return blocks.mergeAdjacentLists()
}

private fun parseHtmlImage(tag: String): ArticleContentBlock.Image? {
    val src = Regex("""(?i)\bsrc\s*=\s*["']([^"']+)["']""").find(tag)?.groupValues?.getOrNull(1)
        ?.let(::decodeHtmlEntities)?.takeIf { it.isNotBlank() } ?: return null
    return ArticleContentBlock.Image(normalizeImageUrl(src))
}

private fun cleanupHtmlText(raw: String): String = decodeHtmlEntities(
    Regex("""(?s)<[^>]+>""").replace(raw, "").trim(),
)