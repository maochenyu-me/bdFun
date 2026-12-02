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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import com.aritxonly.bdfun.core.domain.buildArticleOutline
import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem
import com.aritxonly.bdfun.feature.article.application.ArticleDetailStateHolder
import com.aritxonly.bdfun.navigation.finishForMissingRoute
import com.aritxonly.bdfun.navigation.readRouteIntent
import com.aritxonly.bdfun.presentation.article.ArticleBody
import com.aritxonly.bdfun.presentation.article.ArticleError
import com.aritxonly.bdfun.presentation.article.ArticleOutlineState
import com.aritxonly.bdfun.presentation.article.ArticleSkeleton
import com.aritxonly.bdfun.ui.ActivityDiscOptions
import com.aritxonly.bdfun.ui.ActivityPageOptions
import com.aritxonly.bdfun.ui.ActivityPageSlots
import com.aritxonly.bdfun.ui.BackgroundDiscDockLift
import com.aritxonly.bdfun.ui.CommentReplyBar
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
 * 正文/大纲/文集的接线在 presentation/article/ArticlePage.kt，这里只留窗口壳。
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
            ArticleActivityContent(
                initialArticleId = route.articleId,
                initialDynamicId = route.dynamicId,
                activityScope = activityScope,
                onHolderCreated = { holderRef = it },
                onBack = { finish() },
                onOpenLink = { url ->
                    // 正文外链交给系统浏览器；站内链接不特殊处理（保持最简）。
                    runCatching {
                        startActivity(android.content.Intent(
                            android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                    }
                },
            )
        }
    }

    override fun onDestroy() {
        // 页面关闭后迟到结果由 StateHolder 的 closed 标记拒收，同时取消协程。
        holderRef?.close()
        activityScope.cancel()
        super.onDestroy()
    }
}

/** 页面状态：文章 id 切换、holder 生命周期、大纲数据。拆出来避免 onCreate 超尺寸门槛。 */
@Composable
private fun rememberArticlePageState(
    initialArticleId: Long,
    initialDynamicId: String,
    activityScope: CoroutineScope,
    onHolderCreated: (ArticleDetailStateHolder) -> Unit,
): ArticlePageHolderState {
    // [本地修改] 文集上下篇：翻篇在同页内换文章，不叠返回栈（对齐 BiliPai 的 replace 语义）。
    // 上游合并时保留。
    var currentArticleId by rememberSaveable { mutableLongStateOf(initialArticleId) }
    var currentDynamicId by rememberSaveable { mutableStateOf(initialDynamicId) }
    val holder = remember(currentArticleId, currentDynamicId) {
        ArticleDetailStateHolder(
            repository = AppGraph.articleRepository(),
            actions = AppGraph.articleActionsRepository(),
            scope = activityScope,
            articleId = currentArticleId,
            dynamicId = currentDynamicId,
        ).also { onHolderCreated(it) }
    }
    val state by holder.state.collectAsStateWithLifecycle()
    LaunchedEffect(holder) { holder.load() }
    // [本地修改] 换文章时关掉上一个 holder，让它的迟到结果失效。上游合并时保留。
    DisposableEffect(holder) {
        onDispose { holder.close() }
    }
    return ArticlePageHolderState(
        holder = holder,
        state = state,
        switchArticle = { item ->
            currentDynamicId = ""
            currentArticleId = item.id
        },
    )
}

private data class ArticlePageHolderState(
    val holder: ArticleDetailStateHolder,
    val state: com.aritxonly.bdfun.feature.article.application.ArticleUiState,
    val switchArticle: (ArticleCollectionItem) -> Unit,
)

/** 大纲状态：目录数据 + 浮层开关 + 滚动位置，顶栏按钮和浮层共用。 */
@Composable
private fun rememberArticleOutlineState(
    enabled: Boolean,
    blocks: List<com.aritxonly.bdfun.core.model.article.ArticleContentBlock>?,
    articleId: Long,
): ArticleOutlineRuntime {
    val entries = remember(articleId, blocks) {
        blocks?.let { buildArticleOutline(it) }.orEmpty()
    }
    var open by remember(articleId) { mutableStateOf(false) }
    return ArticleOutlineRuntime(
        outline = ArticleOutlineState(
            enabled = enabled,
            entries = entries,
            open = open,
            listState = androidx.compose.foundation.lazy.rememberLazyListState(),
            onDismiss = { open = false },
        ),
        openSheet = { open = true },
    )
}

private class ArticleOutlineRuntime(
    val outline: ArticleOutlineState,
    val openSheet: () -> Unit,
)

@Composable
private fun ArticleActivityContent(
    initialArticleId: Long,
    initialDynamicId: String,
    activityScope: CoroutineScope,
    onHolderCreated: (ArticleDetailStateHolder) -> Unit,
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val pageScope = rememberCoroutineScope()
    val pageState = remember { AppGraph.videoPageState(pageScope) }
    val page = rememberArticlePageState(initialArticleId, initialDynamicId, activityScope, onHolderCreated)
    // [本地新增] 正文大纲：入口在顶栏（对齐 BiliPai 的「更多」位置），浮层在页面层。
    val outlineEnabled = AppGraph.settings.articleOutline
    val outlineRt = rememberArticleOutlineState(
        enabled = outlineEnabled,
        blocks = page.state.detail?.blocks,
        articleId = page.state.detail?.articleId ?: 0L,
    )
    // [本地修改] 互动失败原因可见，而不是静默回滚后用户以为没点上。
    val toastContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(page.holder) {
        page.holder.state.collect { s ->
            s.message?.let {
                toastContext.showToast(it)
                page.holder.consumeMessage()
            }
        }
    }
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
                    slots = ActivityPageSlots(
                        topBarActions = {
                            ArticleOutlineTopBarButton(outlineRt)
                        },
                        overlay = {
                            // [本地修改] 底部保持与视频页一致的常驻评论 composer，不再叠互动胶囊，
                            // 互动改放正文末尾（避免两个栏抢同一位置）。上游合并时保留。
                            CommentReplyBar(modifier = Modifier.align(Alignment.BottomCenter))
                        },
                    ),
                ) {
                    Box(Modifier.fillMaxSize().background(LocalTeakContentColors.current.background)) {
                        ArticleBodyOrStatus(
                            page = page,
                            outline = outlineRt.outline,
                            onBack = onBack,
                            onOpenLink = onOpenLink,
                        )
                    }
                }
            }
        }
    }
}

/** 顶栏的正文目录按钮：无标题或开关关闭时不显示。 */
@Composable
private fun ArticleOutlineTopBarButton(runtime: ArticleOutlineRuntime) {
    if (runtime.outline.enabled && runtime.outline.entries.isNotEmpty()) {
        com.aritxonly.teak.common.chrome.TeakTopGlassButton(
            onClick = runtime.openSheet,
        ) {
            // 目录图标：用多行字幕样式，避免与「更多/设置」的三点混淆。
            com.aritxonly.teak.common.icons.AppGlyph(
                icon = com.aritxonly.teak.common.icons.LucideIcons.Captions,
                tint = com.aritxonly.teak.common.chrome.teakGlassGlyphColor(),
                size = 22.dp,
                contentDescription = "正文目录",
            )
        }
    }
}

/** 正文区：加载中 / 出错 / 正文，换文章时整块重建（含滚动位置）。 */
@Composable
private fun ArticleBodyOrStatus(
    page: ArticlePageHolderState,
    outline: ArticleOutlineState,
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val state = page.state
    when {
        state.loading && state.detail == null -> ArticleSkeleton()
        state.detail == null -> ArticleError(
            message = state.error ?: "加载失败",
            onRetry = { page.holder.load(retry = true) },
            onBack = onBack,
        )
        else -> androidx.compose.runtime.key(state.detail?.articleId ?: 0L) {
            // [本地修改] 换文章时整块重建正文+评论（含滚动位置），
            // 等同于新开一篇的效果。上游合并时保留。
            ArticleBody(
                state = state,
                holder = page.holder,
                onOpenArticle = page.switchArticle,
                onLinkClick = onOpenLink,
                onBack = onBack,
                outline = outline,
            )
        }
    }
}
