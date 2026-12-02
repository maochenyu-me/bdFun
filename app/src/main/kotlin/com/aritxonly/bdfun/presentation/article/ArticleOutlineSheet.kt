// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.domain.ArticleOutlineEntry
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * [本地新增] 正文目录入口：正文之后的「目录 · N 个标题」行。
 */
@Composable
internal fun ArticleOutlineEntryRow(
    count: Int,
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
        // 目录图标沿用 Lucide 的 Captions（横线条目），项目里已有、不新增资源。
        AppGlyph(icon = LucideIcons.Captions, tint = colors.primary, size = 18.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = "目录 · $count 个标题",
            color = colors.onBackground,
            fontSize = 13.sp,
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
 * 正文目录浮层。
 *
 * 对齐 BiliPai `ArticleOutlineDialog`：按正文标题列出「1. 标题」，
 * 当前章节用主题色并标「正在阅读」，点击跳转到对应段落。
 */
@Composable
internal fun ArticleOutlineSheet(
    show: Boolean,
    entries: List<ArticleOutlineEntry>,
    currentBlock: Int?,
    onDismiss: () -> Unit,
    onSelect: (ArticleOutlineEntry) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    // 打开时把列表滚到当前章节附近，长文章不用自己找。
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = entries.indexOfFirst { it.blockIndex == currentBlock }.coerceAtLeast(0),
    )
    MiuixBottomSheet(
        show = show,
        title = "正文目录",
        onDismissRequest = onDismiss,
        // 长文目录需要能滚动：用全高面板让 LazyColumn 拿到有界高度。
        sheetHeight = com.aritxonly.teak.common.modal.SheetHeight.FULL,
    ) { padding ->
        if (entries.isEmpty()) {
            Text(
                text = "本文暂无标题目录",
                color = colors.onBackgroundVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp + padding.calculateStartPadding(LocalLayoutDirection.current),
                    end = 16.dp + padding.calculateEndPadding(LocalLayoutDirection.current),
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(entries, key = { _, entry -> entry.blockIndex }) { index, entry ->
                    val current = entry.blockIndex == currentBlock
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (current) colors.primary.copy(alpha = 0.10f) else colors.surfaceContainer)
                            .clickable { onSelect(entry) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${index + 1}. ${entry.title}",
                            color = if (current) colors.primary else colors.onBackground,
                            fontSize = 13.sp,
                            fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.heightIn(min = 20.dp),
                        )
                        if (current) {
                            Text("正在阅读", color = colors.primary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}