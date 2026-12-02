// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.model.article.ArticleContentBlock
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 专栏正文解析的纯 JVM 测试。
 *
 * 样本结构取自 BiliPai `ArticleContentBlockParser` 覆盖的字段形状
 * （opus.paragraphs 的 para_type、word/nodes 富文本、HTML 回退），不是真实接口抓包；
 * 真实响应落盘验证需登录或再采样，见 docs/ARTICLE_SUPPORT_DESIGN.md 的验收清单。
 *
 * 注意节点形状：正文节点是 `{"word": {"words": ...}}`，不是裸 `{"words": ...}`。
 */
class ArticleContentParserTest {

    private fun obj(vararg pairs: Pair<String, Any>): JSONObject {
        val o = JSONObject()
        pairs.forEach { (k, v) -> o.put(k, v) }
        return o
    }

    private fun array(vararg items: Any): JSONArray {
        val a = JSONArray()
        items.forEach { a.put(it) }
        return a
    }

    private fun word(text: String, fontSize: Int? = null, color: String? = null, bold: Boolean = false): JSONObject {
        val w = obj("words" to text)
        if (fontSize != null) w.put("font_size", fontSize)
        if (color != null) w.put("color", color)
        if (bold) w.put("style", obj("bold" to true))
        return w
    }

    /** 把若干词包成正文节点数组：`[{"word": {...}}, ...]`。 */
    private fun textNode(vararg words: JSONObject): JSONObject =
        obj("nodes" to array(*words.map { obj("word" to it) }.toTypedArray()))

    @Test
    fun `paragraph text is parsed into paragraph and heading by font size`() {
        val normal = obj("para_type" to 0, "text" to textNode(word("普通正文")))
        val big = obj("para_type" to 0, "text" to textNode(word("大标题", fontSize = 30)))
        val blocks = parseArticleContentBlocks(listOf(normal, big), null)
        assertEquals(2, blocks.size)
        assertTrue(blocks[0] is ArticleContentBlock.Paragraph)
        assertTrue(blocks[1] is ArticleContentBlock.Heading)
        assertEquals("普通正文", (blocks[0] as ArticleContentBlock.Paragraph).text)
    }

    @Test
    fun `quote list code and images are recognised`() {
        val quote = obj("para_type" to 4, "text" to textNode(word("引用")))
        val list = obj(
            "para_type" to 5,
            "list" to obj("style" to 1, "items" to array(obj("nodes" to array(obj("word" to word("第一项")))))),
        )
        val code = obj("para_type" to 7, "code" to obj("lang" to "language-kotlin", "content" to "val x = 1"))
        val image = obj("para_type" to 2, "pic" to obj("url" to "//i0.hdslb.com/a.jpg", "width" to 100, "height" to 50))
        val blocks = parseArticleContentBlocks(listOf(quote, list, code, image), null)
        assertTrue(blocks.any { it is ArticleContentBlock.Quote })
        val listBlock = blocks.filterIsInstance<ArticleContentBlock.ListBlock>().single()
        assertTrue(listBlock.ordered)
        assertEquals("第一项", listBlock.items.single().text)
        assertEquals("kotlin", blocks.filterIsInstance<ArticleContentBlock.Code>().single().language)
        assertEquals(
            "https://i0.hdslb.com/a.jpg",
            blocks.filterIsInstance<ArticleContentBlock.Image>().single().url,
        )
    }

    @Test
    fun `html fallback is used only when structured input is empty`() {
        val html = "<h1>标题</h1><p>正文<strong>加粗</strong></p><blockquote>引用</blockquote><img src=\"//x/y.png\">"
        val blocks = parseArticleContentBlocks(emptyList(), html)
        assertTrue(blocks.any { it is ArticleContentBlock.Heading })
        assertTrue(blocks.any { it is ArticleContentBlock.Quote })
        assertTrue(blocks.any { it is ArticleContentBlock.Image })
    }

    @Test
    fun `rich span carries bold color and link`() {
        val node = obj(
            "word" to word("链接文字", color = "#FF102030", bold = true),
            "rich" to obj("jump_url" to "https://www.bilibili.com"),
        )
        val p = obj("para_type" to 0, "text" to obj("nodes" to array(node)))
        val blocks = parseArticleContentBlocks(listOf(p), null)
        val textSpan = blocks.filterIsInstance<ArticleContentBlock.Paragraph>().single().spans.single()
        assertTrue(textSpan.bold)
        assertEquals(0xFF102030L, textSpan.colorArgb)
        assertEquals("https://www.bilibili.com", textSpan.link)
    }

    @Test
    fun `parseArticleColor handles rgb and invalid values`() {
        assertEquals(0xFFFF0000L, parseArticleColor("#FF0000"))
        assertEquals(0xFF102030L, parseArticleColor("rgb(16,32,48)"))
        assertEquals(null, parseArticleColor("blue"))
        assertEquals(null, parseArticleColor(""))
    }
}