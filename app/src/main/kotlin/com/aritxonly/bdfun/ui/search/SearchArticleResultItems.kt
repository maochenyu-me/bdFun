// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.article.SearchArticleItem
import com.aritxonly.bdfun.feature.search.application.SearchUiState
import com.aritxonly.bdfun.ui.formatCount
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyGridScope.searchArticleResultItems(
    content: SearchUiState,
    pageColors: top.yukonga.miuix.kmp.theme.Colors,
    onOpen: (SearchArticleItem) -> Unit,
) {
    val items = content.article.articles
    if (items.isEmpty() && content.article.paging.loadingMore) {
        videoResultSkeleton(count = 5, keyPrefix = "article-skeleton")
    }
    itemsIndexed(items = items, key = { index, item -> "article-$index-${item.id}" }) { _, item ->
        SearchArticleRow(item, onOpen)
    }
    if (items.isEmpty() && !content.loading && content.loadedOnce) {
        item(key = "empty-article", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "没有找到相关专栏",
                color = pageColors.onBackgroundVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}

internal fun LazyGridScope.searchArticlePageFooter(
    content: SearchUiState,
    pageColors: top.yukonga.miuix.kmp.theme.Colors,
) {
    if (content.article.paging.loadingMore) {
        item(key = "article-loading-footer", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "正在加载…",
                color = pageColors.onBackgroundVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    } else if (content.article.articles.isNotEmpty() && content.article.paging.end) {
        item(key = "article-end-footer", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "没有更多了",
                color = pageColors.onBackgroundVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun SearchArticleRow(item: SearchArticleItem, onOpen: (SearchArticleItem) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainer)
            .padding(8.dp)
            .clickable { onOpen(item) },
        verticalAlignment = Alignment.Top,
    ) {
        AsyncImage(
            model = rememberImageRequest(item.cover),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(110.dp)
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerHigh),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = colors.onBackground,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            val meta = listOfNotNull(
                item.authorName.takeIf { it.isNotBlank() },
                item.categoryName.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, color = colors.onBackgroundVariant, fontSize = 11.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${formatCount(item.view)} 阅读 · ${formatCount(item.reply)} 评论 · ${formatCount(item.like)} 点赞",
                color = colors.onBackgroundVariant,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
    }
}