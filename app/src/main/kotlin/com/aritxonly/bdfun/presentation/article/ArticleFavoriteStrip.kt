// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.article.ArticleFavoriteItem
import com.aritxonly.bdfun.ui.rememberImageRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 收藏页顶部「专栏收藏」区块的状态（按页面组合生命周期创建）。 */
class ArticleFavoriteStateHolder(private val repository: com.aritxonly.bdfun.core.domain.ArticleRepository) {
    private val mutable = MutableStateFlow(emptyList<ArticleFavoriteItem>())
    val items = mutable.asStateFlow()
    @Volatile private var closed = false

    suspend fun load() {
        when (val result = repository.favoriteArticles(1)) {
            is Outcome.Success -> if (!closed) mutable.value = result.value.items
            is Outcome.Failure -> Unit
        }
    }

    fun close() { closed = true }
}

/**
 * 收藏页专栏区块。
 *
 * [本地修改] 与收藏页视频行统一：左侧 150dp 封面（16:10）+ 右侧标题/作者，不再用横滑大卡。
 * 行内直接列出，样式与 `SearchResultRow` 对齐，避免同一页出现两种卡片语言。上游合并时保留。
 */
@Composable
internal fun ArticleFavoriteSection(
    holder: ArticleFavoriteStateHolder,
    onOpen: (ArticleFavoriteItem) -> Unit,
) {
    val items by holder.items.collectAsStateWithLifecycle()
    LaunchedEffect(holder) { holder.load() }
    if (items.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Text(
            text = "专栏收藏",
            color = colors.onBackground,
            fontSize = 15.sp,
            modifier = Modifier.padding(vertical = 6.dp),
        )
        items.forEach { item ->
            ArticleFavoriteRow(item, onOpen)
        }
    }
}

@Composable
private fun ArticleFavoriteRow(item: ArticleFavoriteItem, onOpen: (ArticleFavoriteItem) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val coverWidth = 150.dp
    val coverHeight = coverWidth * 10f / 16f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(item) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(coverWidth)
                .height(coverHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceContainerHigh),
        ) {
            if (item.cover.isNotBlank()) {
                AsyncImage(
                    model = rememberImageRequest(item.cover, crossfade = true),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).heightIn(min = coverHeight)) {
            Text(
                text = item.title,
                color = colors.onBackground,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.subtitle,
                    color = colors.onBackgroundVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}