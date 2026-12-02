// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.domain.articleCommentTarget
import com.aritxonly.bdfun.core.model.article.ArticleDetail
import com.aritxonly.bdfun.ui.CommentInsetPolicy
import com.aritxonly.bdfun.ui.CommentScreen
import com.aritxonly.bdfun.ui.CommentScreenLayout
import com.aritxonly.bdfun.ui.CommentScreenRequest

/**
 * 专栏页的评论区装配：复用视频评论同一套 CommentScreen，
 * 正文经 [header] 挂进评论列表。单独成函数避免正文装配函数超过尺寸门槛。
 */
@Composable
internal fun ArticleCommentSection(
    detail: ArticleDetail,
    outlineEnabled: Boolean,
    outlineListState: LazyListState,
    onBack: () -> Unit,
    header: LazyListScope.() -> Unit,
) {
    val target = articleCommentTarget(detail.articleId, detail.dynamicId)
    CommentScreen(
        request = CommentScreenRequest(
            aid = detail.articleId,
            upMid = detail.author.mid,
            title = detail.title,
            commentOid = target.oid,
            commentType = target.type,
        ),
        onBack = onBack,
        showCommentCount = true,
        // [本地新增] 大纲模式注入外部列表状态，供标题跳转滚动。
        listState = if (outlineEnabled) outlineListState else null,
        layout = CommentScreenLayout(
            bare = true,
            topInset = 4.dp,
            bottomPadding = 96.dp,
            trackBackProgress = true,
            flatList = true,
            insets = CommentInsetPolicy(scrollTop = true, immersiveStatusBar = true),
        ),
        header = header,
    )
}
