// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.bdfun.core.domain.articleCommentTarget
import com.aritxonly.bdfun.feature.article.application.ArticleDetailStateHolder
import com.aritxonly.bdfun.navigation.finishForMissingRoute
import com.aritxonly.bdfun.navigation.readRouteIntent
import com.aritxonly.bdfun.presentation.article.ArticleContent
import com.aritxonly.bdfun.presentation.article.ArticleError
import com.aritxonly.bdfun.presentation.article.ArticleSkeleton
import com.aritxonly.bdfun.ui.ActivityDiscOptions
import com.aritxonly.bdfun.ui.ActivityPageOptions
import com.aritxonly.bdfun.ui.BackgroundDiscDockLift
import com.aritxonly.bdfun.ui.CommentInsetPolicy
import com.aritxonly.bdfun.ui.CommentReplyBar
import com.aritxonly.bdfun.ui.CommentScreen
import com.aritxonly.bdfun.ui.CommentScreenLayout
import com.aritxonly.bdfun.ui.CommentScreenRequest
import com.aritxonly.bdfun.ui.LocalVideoPageState
import com.aritxonly.bdfun.ui.TeakActivityScaffold
import com.aritxonly.bdfun.ui.syncSystemBarIcons
import com.aritxonly.teak.common.theme.LocalTeakContentColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * 专栏阅读页：与动态详情同款外壳（大标题 / 玻璃返回键 / 唱片位置），
 * 正文作为评论列表的 header，下方是同一套评论；底部复用视频评论回复栏。
 */
class ArticleActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var holderRef: ArticleDetailStateHolder? = null

    private fun syncStatusBarIcons() {
        val systemDark = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val appDark = when (AppGraph.settings.darkMode) {
            1 -> false
            2 -> true
            else -> systemDark
        }
        syncSystemBarIcons(appDark)
    }

    override fun onResume() {
        super.onResume()
        syncStatusBarIcons()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.ensure(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        syncStatusBarIcons()
        val route = readRouteIntent(intent) as? com.aritxonly.bdfun.core.navigation.Route.Article
            ?: run { finishForMissingRoute("专栏文章数据"); return }
        if (route.articleId <= 0L) {
            finishForMissingRoute("专栏文章数据")
            return
        }

        setContent {
            val pageScope = rememberCoroutineScope()
            val pageState = remember { AppGraph.videoPageState(pageScope) }
            val holder = remember(route.articleId, route.dynamicId) {
                ArticleDetailStateHolder(
                    repository = AppGraph.articleRepository(),
                    actions = AppGraph.articleActionsRepository(),
                    scope = activityScope,
                    articleId = route.articleId,
                    dynamicId = route.dynamicId,
                ).also { holderRef = it }
            }
            val state by holder.state.collectAsStateWithLifecycle()
            LaunchedEffect(holder) { holder.load() }
            val onBack = { finish() }

            com.aritxonly.teak.common.navigation.TeakMorphMenuProvider {
                com.aritxonly.bdfun.ui.PhotoViewerRoot(animationsEnabled = AppGraph.settings.animationsEnabled) {
                    CompositionLocalProvider(LocalVideoPageState provides pageState) {
                        TeakActivityScaffold(
                            settings = AppGraph.settings,
                            onBack = onBack,
                            options = ActivityPageOptions(title = "专栏"),
                            disc = ActivityDiscOptions(
                                discLift = BackgroundDiscDockLift,
                                discEndPadding = 0.dp,
                            ),
                            slots = com.aritxonly.bdfun.ui.ActivityPageSlots(
                                overlay = {
                                    // [本地修改] 底部只保留一个栏：未编辑时是互动胶囊，编辑评论时换成输入条，
                                    // 避免两者重叠（BiliPai 也是同一位置切换）。上游合并时保留。
                                    val replyEditing = pageState.replyEditing || pageState.replyTarget.name != null
                                    val detail = state.detail
                                    if (detail != null && !replyEditing) {
                                        com.aritxonly.bdfun.presentation.article.ArticleInteractionDock(
                                            article = detail,
                                            interaction = state.interaction,
                                            commentCount = null,
                                            onShare = {
                                                runCatching {
                                                    startActivity(
                                                        com.aritxonly.bdfun.presentation.article
                                                            .articleShareIntent(detail),
                                                    )
                                                }
                                            },
                                            onFavorite = { holder.toggleFavorite() },
                                            onComment = { pageState.replyEditing = true },
                                            onLike = { holder.toggleLike() },
                                            modifier = Modifier.align(Alignment.BottomCenter),
                                        )
                                    }
                                    if (replyEditing) {
                                        CommentReplyBar(modifier = Modifier.align(Alignment.BottomCenter))
                                    }
                                },
                            ),
                        ) {
                            Box(Modifier.fillMaxSize().background(LocalTeakContentColors.current.background)) {
                                when {
                                    state.loading && state.detail == null -> ArticleSkeleton()
                                    state.detail == null -> ArticleError(
                                        message = state.error ?: "加载失败",
                                        onRetry = { holder.load(retry = true) },
                                        onBack = onBack,
                                    )
                                    else -> ArticleBody(holder, state, onBack, onLinkClick = { url ->
                                        // 正文外链交给系统浏览器；站内链接不特殊处理（保持最简）。
                                        runCatching {
                                            startActivity(android.content.Intent(
                                                android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                        }
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        // 页面关闭后迟到结果由 StateHolder 的 closed 标记拒收，同时取消协程。
        holderRef?.close()
        activityScope.cancel()
        super.onDestroy()
    }
}

/** 正文 + 评论：正文作为评论列表 header，评论复用同一套 CommentScreen。 */
@androidx.compose.runtime.Composable
private fun ArticleBody(
    holder: ArticleDetailStateHolder,
    state: com.aritxonly.bdfun.feature.article.application.ArticleUiState,
    onBack: () -> Unit,
    onLinkClick: (String) -> Unit,
) {
    val detail = state.detail ?: return
    val target = articleCommentTarget(detail.articleId, detail.dynamicId)
    val photo = com.aritxonly.bdfun.ui.LocalPhotoViewer.current
    val articleImages = remember(detail.articleId) {
        detail.blocks.filterIsInstance<com.aritxonly.bdfun.core.model.article.ArticleContentBlock.Image>().map { it.url }
    }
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
        layout = CommentScreenLayout(
            bare = true,
            topInset = 4.dp,
            bottomPadding = 96.dp,
            trackBackProgress = true,
            flatList = true,
            insets = CommentInsetPolicy(scrollTop = true, immersiveStatusBar = true),
        ),
        header = {
            item(key = "article-content") {
                ArticleContent(
                    detail = detail,
                    onImageClick = { url -> photo.open(articleImages, articleImages.indexOf(url)) },
                    onLinkClick = onLinkClick,
                )
            }
        },
    )
}