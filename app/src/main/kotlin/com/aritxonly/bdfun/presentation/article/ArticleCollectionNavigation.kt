// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.domain.ArticleCollectionNeighbors
import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 文集上下篇导航：贴在正文末尾、互动栏之上。
 *
 * 对齐 BiliPai `ArticleCollectionNavigation`：
 * 顶部显示「文集名 · 第 x / y 篇」，下方两枚相邻文章按钮；
 * 到首/末篇时按钮禁用并给出边界文案（不回绕），加载失败可重试。
 *
 * 只有当前文章确实属于某个文集时才渲染（[collection] 为 null 直接不画）。
 */
@Composable
internal fun ArticleCollectionNavigation(
    title: String,
    neighbors: ArticleCollectionNeighbors,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenArticle: (ArticleCollectionItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // 跨模块属性无法智能转换，先取局部变量。
            val position = neighbors.position
            if (position != null && neighbors.total > 0) {
                Text(
                    text = "第 ${position + 1} / ${neighbors.total} 篇",
                    fontSize = 12.sp,
                    color = colors.primary,
                )
            }
        }
        ArticleCollectionNavContent(
            neighbors = neighbors,
            loading = loading,
            error = error,
            onRetry = onRetry,
            onOpenArticle = onOpenArticle,
        )
    }
}

/** 上下篇按钮区：加载 / 失败 / 未收录 / 正常四态。 */
@Composable
private fun ArticleCollectionNavContent(
    neighbors: ArticleCollectionNeighbors,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenArticle: (ArticleCollectionItem) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    when {
        loading -> Text(
            text = "正在加载相邻文章…",
            fontSize = 12.sp,
            color = colors.onBackgroundVariant,
        )
        error != null -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = error,
                fontSize = 12.sp,
                color = colors.onBackgroundVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "重试",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.primary,
                modifier = Modifier.clickable { onRetry() },
            )
        }
        neighbors.position == null -> Text(
            text = if (neighbors.total > 0) "文集中未找到当前文章" else "文集暂无文章",
            fontSize = 12.sp,
            color = colors.onBackgroundVariant,
        )
        else -> BoxWithConstraints {
            // 宽屏并排、窄屏竖排，避免长标题在窄屏被压成一行省略号。
            val stacked = maxWidth < 360.dp
            val previous = articleNeighborText(
                label = "上一篇",
                boundary = "已是第一篇",
                item = neighbors.previous,
            )
            val next = articleNeighborText(
                label = "下一篇",
                boundary = "已是最后一篇",
                item = neighbors.next,
            )
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeighborButton(previous, Modifier.fillMaxWidth()) { neighbors.previous?.let(onOpenArticle) }
                    NeighborButton(next, Modifier.fillMaxWidth()) { neighbors.next?.let(onOpenArticle) }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeighborButton(previous, Modifier.weight(1f)) { neighbors.previous?.let(onOpenArticle) }
                    NeighborButton(next, Modifier.weight(1f)) { neighbors.next?.let(onOpenArticle) }
                }
            }
        }
    }
}

/** 「上一篇 · 标题」；到边界时只有标签，按钮禁用。 */
private fun articleNeighborText(label: String, boundary: String, item: ArticleCollectionItem?): String =
    if (item == null) boundary else "$label · ${item.title.ifBlank { "无标题" }}"

@Composable
private fun NeighborButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val enabled = !text.startsWith("已是")
    Text(
        text = text,
        fontSize = 12.sp,
        color = if (enabled) colors.onBackground else colors.onBackgroundVariant.copy(alpha = 0.5f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceContainerHigh)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}
