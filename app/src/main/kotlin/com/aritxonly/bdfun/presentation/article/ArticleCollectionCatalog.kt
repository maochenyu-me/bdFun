// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.domain.resolveArticleCollectionItemIndex
import com.aritxonly.bdfun.core.model.article.ArticleCollectionDetail
import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem
import com.aritxonly.bdfun.ui.formatCount
import com.aritxonly.bdfun.ui.rememberImageRequest
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 正文里的「文集 · 名称」入口。
 *
 * 对齐 BiliPai `ArticleCollectionEntry`：整行可点，右侧箭头提示能展开。
 * 只在当前文章确实属于某个文集时出现（由调用方判断）。
 */
@Composable
internal fun ArticleCollectionEntry(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppGlyph(icon = LucideIcons.BookOpen, tint = colors.primary, size = 18.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = "文集 · ${name.ifBlank { "查看全部文章" }}",
            color = colors.onBackground,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = MiuixIcons.ChevronForward,
            contentDescription = null,
            tint = colors.onBackgroundVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * 文集目录浮层：封面 + 名称 + 作者 + 篇数/字数/阅读 + 完整文章列表。
 *
 * 对齐 BiliPai `ArticleCollectionBody`：当前篇高亮并标「正在阅读」，
 * 顶部有「定位正在阅读」把列表滚到当前篇，点任意篇在页内替换文章。
 */
@Composable
internal fun ArticleCollectionSheet(
    show: Boolean,
    detail: ArticleCollectionDetail?,
    currentArticleId: Long,
    loading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenArticle: (ArticleCollectionItem) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    // 列表项与上下篇导航共用同一套过滤（丢无效 id、按 id 去重），位置才能对齐。
    val articles = remember(detail?.articles) {
        detail?.articles.orEmpty().filter { it.id > 0L }.distinctBy { it.id }
    }
    val listState = rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val currentIndex = remember(articles, currentArticleId) {
        resolveArticleCollectionItemIndex(articles, currentArticleId)
    }
    // 打开时定位到当前篇，不必手动找。
    LaunchedEffect(show, currentIndex) {
        if (show && currentIndex != null) listState.scrollToItem(currentIndex)
    }
    MiuixBottomSheet(
        show = show,
        title = detail?.collection?.name.orEmpty().ifBlank { "专栏文集" },
        onDismissRequest = onDismiss,
        // 文集目录内容可能很长：用全高面板，并让 LazyColumn 拿到有界高度才能滚动。
        sheetHeight = com.aritxonly.teak.common.modal.SheetHeight.FULL,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp + padding.calculateStartPadding(LocalLayoutDirection.current),
                end = 16.dp + padding.calculateEndPadding(LocalLayoutDirection.current),
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "collection-header") {
                ArticleCollectionSheetHead(
                    detail = detail,
                    articleCount = articles.size,
                    currentIndex = currentIndex,
                    onLocateCurrent = {
                        currentIndex?.let { scope.launch { listState.animateScrollToItem(it) } }
                    },
                )
            }
            when {
                loading && detail == null -> item(key = "loading") {
                    Text("正在加载文集…", color = colors.onBackgroundVariant, fontSize = 13.sp)
                }
                error != null -> item(key = "error") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = error,
                            color = colors.onBackgroundVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "重试",
                            color = colors.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable { onRetry() }.padding(8.dp),
                        )
                    }
                }
                articles.isEmpty() -> item(key = "empty") {
                    Text("文集暂无文章", color = colors.onBackgroundVariant, fontSize = 13.sp)
                }
                else -> items(articles, key = { it.id }) { item ->
                    ArticleCollectionRow(
                        item = item,
                        current = item.id == currentArticleId,
                        onClick = { onOpenArticle(item) },
                    )
                }
            }
        }
    }
}

/** 文集目录浮层的头部：封面 + 作者 + 篇数 + 简介 + 「定位正在阅读」。 */
@Composable
private fun ArticleCollectionSheetHead(
    detail: ArticleCollectionDetail?,
    articleCount: Int,
    currentIndex: Int?,
    onLocateCurrent: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val collection = detail?.collection
        Row(verticalAlignment = Alignment.CenterVertically) {
            val cover = collection?.imageUrl.orEmpty()
            if (cover.isNotBlank()) {
                AsyncImage(
                    model = rememberImageRequest(cover, size = 240),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 72.dp, height = 94.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val author = detail?.author
                if (author != null && author.name.isNotBlank()) {
                    Text(author.name, color = colors.onBackgroundVariant, fontSize = 12.sp)
                }
                // 篇数以实际列表为准：摘要里的 articles_count 可能为 0（已实测）。
                Text(
                    text = listOfNotNull(
                        "$articleCount 篇专栏",
                        collection?.articlesCount?.takeIf { it > 0 }?.let { "$it 篇" },
                    ).distinct().joinToString(" · "),
                    color = colors.onBackgroundVariant,
                    fontSize = 11.sp,
                )
            }
        }
        val summary = collection?.summary.orEmpty()
        if (summary.isNotBlank()) {
            Text(
                text = summary,
                color = colors.onBackgroundVariant,
                fontSize = 12.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (currentIndex != null) {
            Text(
                text = "定位正在阅读",
                color = colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceContainerHigh)
                    .clickable(onClick = onLocateCurrent)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun ArticleCollectionRow(item: ArticleCollectionItem, current: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (current) colors.primary.copy(alpha = 0.10f) else colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.cover.isNotBlank()) {
            AsyncImage(
                model = rememberImageRequest(item.cover, size = 200),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.title.ifBlank { "无标题" },
                color = colors.onBackground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (current) {
                Text("正在阅读", color = colors.primary, fontSize = 11.sp)
            }
            item.view?.takeIf { it > 0L }?.let {
                Text(formatCount(it) + " 阅读", color = colors.onBackgroundVariant, fontSize = 11.sp)
            }
        }
    }
}