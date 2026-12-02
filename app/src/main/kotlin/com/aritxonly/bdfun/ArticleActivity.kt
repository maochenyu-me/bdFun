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
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.aritxonly.bdfun.ui.showToast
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
            // [本地修改] 文集上下篇：翻篇在同页内换文章，不叠返回栈（对齐 BiliPai 的 replace 语义）。
            // 上游合并时保留。
            var currentArticleId by rememberSaveable { mutableLongStateOf(route.articleId) }
            var currentDynamicId by rememberSaveable { mutableStateOf(route.dynamicId) }
            val holder = remember(currentArticleId, currentDynamicId) {
                ArticleDetailStateHolder(
                    repository = AppGraph.articleRepository(),
                    actions = AppGraph.articleActionsRepository(),
                    scope = activityScope,
                    articleId = currentArticleId,
                    dynamicId = currentDynamicId,
                ).also { holderRef = it }
            }
            val state by holder.state.collectAsStateWithLifecycle()
            LaunchedEffect(holder) { holder.load() }
            // [本地修改] 换文章时关掉上一个 holder，让它的迟到结果失效。上游合并时保留。
            androidx.compose.runtime.DisposableEffect(holder) {
                onDispose { holder.close() }
            }
            // [本地修改] 互动失败原因可见，而不是静默回滚后用户以为没点上。
            val toastContext = androidx.compose.ui.platform.LocalContext.current
            LaunchedEffect(holder) {
                holder.state.collect { s ->
                    s.message?.let {
                        toastContext.showToast(it)
                        holder.consumeMessage()
                    }
                }
            }
            val onBack = { finish() }

            com.aritxonly.teak.common.navigation.TeakMorphMenuProvider {
                com.aritxonly.bdfun.ui.PhotoViewerRoot(animationsEnabled = AppGraph.settings.animationsEnabled) {
                    CompositionLocalProvider(LocalVideoPageState provides pageState) {
                        TeakActivityScaffold(
                            settings = AppGraph.settings,
                            onBack = onBack,
                            options = ActivityPageOptions(
                                title = "专栏",
                                // [本地修改] 小标题常驻在顶栏（与返回键同一行），不再靠正文大标题折叠出现；
                                // 解决拉到顶部时大标题看起来丑、又和正文挤在一起的问题。上游合并时保留。
                                titleAlwaysVisible = true,
                            ),
                            disc = ActivityDiscOptions(
                                discLift = BackgroundDiscDockLift,
                                discEndPadding = 0.dp,
                            ),
                            slots = com.aritxonly.bdfun.ui.ActivityPageSlots(
                                overlay = {
                                    // [本地修改] 底部保持与视频页一致的常驻评论 composer，不再叠互动胶囊，
                                    // 互动改放正文末尾（避免两个栏抢同一位置）。上游合并时保留。
                                    CommentReplyBar(modifier = Modifier.align(Alignment.BottomCenter))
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
                                    else -> androidx.compose.runtime.key(state.detail?.articleId ?: 0L) {
                                        // [本地修改] 换文章时整块重建正文+评论（含滚动位置），
                                        // 等同于新开一篇的效果。上游合并时保留。
                                        ArticleBody(
                                            holder = holder,
                                            state = state,
                                            onBack = onBack,
                                            onOpenArticle = { item ->
                                                currentDynamicId = ""
                                                currentArticleId = item.id
                                            },
                                            onLinkClick = { url ->
                                                // 正文外链交给系统浏览器；站内链接不特殊处理（保持最简）。
                                                runCatching {
                                                    startActivity(android.content.Intent(
                                                        android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                                }
                                            },
                                        )
                                    }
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
    onOpenArticle: (com.aritxonly.bdfun.core.model.article.ArticleCollectionItem) -> Unit,
    onLinkClick: (String) -> Unit,
) {
    val detail = state.detail ?: return
    val target = articleCommentTarget(detail.articleId, detail.dynamicId)
    val photo = com.aritxonly.bdfun.ui.LocalPhotoViewer.current
    // [本地修改] 互动栏的「评论」按钮请求聚焦评论 composer；上游合并时保留。
    val page = com.aritxonly.bdfun.ui.LocalVideoPageState.current
    val context = androidx.compose.ui.platform.LocalContext.current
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
            // [本地修改] 小标题常驻顶栏，正文不再画大标题；这里只补足顶栏高度。
            // CommentListView 的 contentPadding 已含状态栏高度 + 4dp + topInset(4dp)，
            // 不能再重复加状态栏，否则顶部会多出一条空白。上游合并时保留。
            item(key = "article-top-inset") {
                androidx.compose.foundation.layout.Spacer(
                    Modifier.height(com.aritxonly.teak.common.chrome.TeakChromeDefaults.TopBarHeight - 8.dp),
                )
            }
            item(key = "article-content") {
                ArticleContent(
                    detail = detail,
                    onImageClick = { url -> photo.open(articleImages, articleImages.indexOf(url)) },
                    onLinkClick = onLinkClick,
                )
            }
            // [本地修改] 互动栏放在正文末尾、评论之前（BiliPai 同款四项），
            // 底部留给评论 composer，两者不再重叠。上游合并时保留。
            item(key = "article-actions") {
                com.aritxonly.bdfun.presentation.article.ArticleInteractionDock(
                    article = detail,
                    interaction = state.interaction,
                    commentCount = null,
                    onShare = {
                        runCatching { context.startActivity(
                            com.aritxonly.bdfun.presentation.article.articleShareIntent(detail)) }
                    },
                    onFavorite = { holder.toggleFavorite() },
                    onComment = { page.requestReplyFocus++ },
                    onLike = { holder.toggleLike() },
                    embedded = true,
                )
            }
            // [本地修改] 文集上下篇导航：开关关闭、或文章不属于文集时完全不渲染。
            // 上游合并时保留。
            val collectionNavEnabled = com.aritxonly.bdfun.AppGraph.settings.articleCollectionNav
            // 只有文集 id 有效且有文章列表才算「属于文集」。
            val collection = state.collection?.takeIf {
                it.collection.id > 0L && it.articles.isNotEmpty()
            }
            if (collectionNavEnabled && (collection != null || state.collectionLoading || state.collectionError != null)) {
                item(key = "article-collection-nav") {
                    val neighbors: com.aritxonly.bdfun.core.domain.ArticleCollectionNeighbors =
                        if (collection != null) {
                            com.aritxonly.bdfun.core.domain.resolveArticleCollectionNeighbors(
                                collection.articles, detail.articleId,
                            )
                        } else {
                            com.aritxonly.bdfun.core.domain.ArticleCollectionNeighbors(
                                position = null, total = 0, previous = null, next = null,
                            )
                        }
                    com.aritxonly.bdfun.presentation.article.ArticleCollectionNavigation(
                        title = collection?.collection?.name.orEmpty().ifBlank { "文集" },
                        neighbors = neighbors,
                        loading = state.collectionLoading,
                        error = state.collectionError,
                        onRetry = {
                            detail.collection?.id?.takeIf { it > 0L }?.let { holder.loadCollection(it, retry = true) }
                        },
                        onOpenArticle = onOpenArticle,
                    )
                }
            }
        },
    )
}