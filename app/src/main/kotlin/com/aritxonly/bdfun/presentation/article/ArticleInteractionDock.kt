// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.article.ArticleDetail
import com.aritxonly.bdfun.core.model.article.ArticleInteraction
import com.aritxonly.bdfun.ui.TeakIcon
import com.aritxonly.bdfun.ui.formatCount
import com.aritxonly.teak.common.icons.AppGlyph
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 专栏阅读页底部互动栏：BiliPai 同款四项胶囊（分享 / 收藏 / 评论 / 点赞）。
 *
 * [本地修改] 对齐 BiliPai `ArticleInteractionBarContent` 的四槽顺序与选中态：
 * 收藏/点赞选中用 primary，计数来自 viewinfo，评论数由评论页回填。
 * 图标复用项目既有 B 站语义 drawable（TeakIcon），不新造图标。上游合并时保留。
 */
@Composable
internal fun ArticleInteractionDock(
    article: ArticleDetail,
    interaction: ArticleInteraction,
    commentCount: Long?,
    onShare: () -> Unit,
    onFavorite: () -> Unit,
    onComment: () -> Unit,
    onLike: () -> Unit,
    modifier: Modifier = Modifier,
    /** 嵌在正文/列表里时不要底部导航栏留白，也不要整屏宽胶囊；默认是页面底部浮层。 */
    embedded: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val counts = interaction.stats ?: article.stats
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (embedded) Modifier else Modifier.navigationBarsPadding())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.surfaceContainer),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockAction("分享", counts?.share, TeakIcon.Share, false, onShare)
            DockAction("收藏", counts?.favorite, TeakIcon.Star, interaction.favorited, onFavorite)
            DockAction("评论", commentCount ?: counts?.reply, TeakIcon.CommentBubble, false, onComment)
            DockAction("点赞", counts?.like, TeakIcon.like(interaction.liked), interaction.liked, onLike)
        }
    }
}

/** 分享链接：专栏用 /read/cv 形式。 */
internal fun articleShareIntent(article: ArticleDetail): android.content.Intent {
    val link = "https://www.bilibili.com/read/cv${article.articleId}"
    return android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, link)
    }
}

@Composable
private fun RowScope.DockAction(
    label: String,
    count: Long?,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val tint = if (selected) colors.primary else colors.onBackgroundVariant
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppGlyph(icon, tint, size = 20.dp, contentDescription = label)
        Spacer(Modifier.height(1.dp))
        Text(
            text = if (count != null && count > 0) formatCount(count) else label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
        )
    }
}