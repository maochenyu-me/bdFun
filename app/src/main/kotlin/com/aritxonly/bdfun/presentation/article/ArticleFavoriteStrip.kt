// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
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

/** 收藏页专栏区块：默认不显示，只有设置开关打开且登录时才组合。 */
@Composable
internal fun ArticleFavoriteStrip(
    holder: ArticleFavoriteStateHolder,
    onOpen: (ArticleFavoriteItem) -> Unit,
) {
    val items by holder.items.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    LaunchedEffect(holder) { holder.load() }
    if (items.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            text = "专栏收藏",
            color = MiuixTheme.colorScheme.onBackground,
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            items(items, key = { "fav-article-${it.articleId}" }) { item ->
                Column(
                    modifier = Modifier
                        .width(160.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .clickable { onOpen(item) }
                        .padding(8.dp),
                ) {
                    Box(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(8.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)) {
                        if (item.cover.isNotBlank()) {
                            AsyncImage(
                                model = rememberImageRequest(item.cover, crossfade = true),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.title, color = MiuixTheme.colorScheme.onBackground, fontSize = 12.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (item.subtitle.isNotBlank()) {
                        Text(item.subtitle, color = MiuixTheme.colorScheme.onBackgroundVariant,
                            fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}