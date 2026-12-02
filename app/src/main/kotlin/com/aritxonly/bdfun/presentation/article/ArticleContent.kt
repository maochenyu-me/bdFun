// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.article.ArticleDetail
import com.aritxonly.bdfun.feature.article.application.ArticleDetailStateHolder
import com.aritxonly.bdfun.feature.article.application.ArticleUiState
import com.aritxonly.bdfun.ui.rememberImageRequest
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 阅读页主体：头图 + 正文 + 互动条 + 评论区（评论由 Activity 通过 header 槽装配）。 */
@Composable
internal fun ArticleContent(
    detail: ArticleDetail,
    onImageClick: (String) -> Unit,
    onLinkClick: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        ArticleHeader(detail)
        if (detail.bannerUrl != null) {
            AsyncImage(
                model = rememberImageRequest(detail.bannerUrl, crossfade = true),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            ArticleBlocks(detail.blocks, onImageClick, onLinkClick)
        }
        // [本地修改] 互动移到页面底部胶囊（ArticleInteractionDock），正文末尾不再画文字操作条；
        // 留出 80dp 避免最后一行被底部胶囊/输入条遮住。上游合并时保留。
        Spacer(Modifier.height(80.dp))
    }
}

/**
 * [本地新增] 大纲模式的正文「头部」：只有作者信息 + 头图，不含正文块。
 *
 * 正文块改由调用方在 LazyList 里逐块组合，才能按块下标精确跳转；
 * 这部分的排版与 [ArticleContent] 完全一致（同一组组件、同样的 padding）。
 */
@Composable
internal fun ArticleContentHead(detail: ArticleDetail) {
    Column(Modifier.fillMaxWidth()) {
        ArticleHeader(detail)
        if (detail.bannerUrl != null) {
            AsyncImage(
                model = rememberImageRequest(detail.bannerUrl, crossfade = true),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun ArticleHeader(detail: ArticleDetail) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = detail.title,
            color = MiuixTheme.colorScheme.onBackground,
            fontSize = 22.sp,
            lineHeight = 30.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (detail.author.face.isNotBlank()) {
                AsyncImage(
                    model = rememberImageRequest(detail.author.face, crossfade = true),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(32.dp).clip(CircleShape),
                )
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(detail.author.name, color = MiuixTheme.colorScheme.onBackground, fontSize = 13.sp)
                if (detail.publishTimeText.isNotBlank()) {
                    Text(detail.publishTimeText, color = MiuixTheme.colorScheme.onBackgroundVariant, fontSize = 11.sp)
                }
            }
        }
        val stats = detail.stats
        if (stats != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = buildString {
                    stats.view?.let { append("$it 阅读") }
                    stats.reply?.let { if (isNotEmpty()) append(" · "); append("$it 评论") }
                },
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                fontSize = 11.sp,
            )
        }
    }
}

/** 无涟漪点击：与项目其它纯文本操作保持一致。 */
internal fun Modifier.tapNoRipple(onClick: () -> Unit): Modifier =
    this.then(
        this.clickable(interactionSource = null, indication = null, onClick = onClick),
    )