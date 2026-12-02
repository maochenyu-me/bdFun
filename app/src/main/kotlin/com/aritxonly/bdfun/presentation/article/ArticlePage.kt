// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.domain.ArticleCollectionNeighbors
import com.aritxonly.bdfun.core.domain.ArticleOutlineEntry
import com.aritxonly.bdfun.core.domain.articleCommentTarget
import com.aritxonly.bdfun.core.domain.resolveArticleCollectionNeighbors
import com.aritxonly.bdfun.core.domain.resolveArticleOutlineCurrentBlock
import com.aritxonly.bdfun.core.domain.resolveArticleReadLineBlock
import com.aritxonly.bdfun.core.model.article.ArticleCollectionItem
import com.aritxonly.bdfun.core.model.article.ArticleDetail
import com.aritxonly.bdfun.feature.article.application.ArticleDetailStateHolder
import com.aritxonly.bdfun.feature.article.application.ArticleUiState
import com.aritxonly.bdfun.ui.CommentInsetPolicy
import com.aritxonly.bdfun.ui.CommentScreen
import com.aritxonly.bdfun.ui.CommentScreenLayout
import com.aritxonly.bdfun.ui.CommentScreenRequest
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import kotlinx.coroutines.launch

/** [本地新增] 正文块 item key 前缀；大纲高亮与跳转都靠它解析块下标。 */
internal const val ARTICLE_BLOCK_KEY_PREFIX = "article-block-"

/**
 * [本地新增] 正文大纲的页面态。
 *
 * 大纲入口在顶栏、浮层在页面层、跳转要操作评论列表状态，
 * 三者跨了 Activity 与正文两个组合层级，打包传入避免长串参数。
 * 开关关闭时 [enabled] 为 false，正文按原来的整块方式渲染。
 */
internal data class ArticleOutlineState(
    val enabled: Boolean,
    val entries: List<ArticleOutlineEntry>,
    val open: Boolean,
    val listState: LazyListState,
    val onDismiss: () -> Unit,
)

/**
 * 大纲高亮的可见块追踪：判读线取顶栏底缘之下一小段（offset 相对内容区起点，
 * 内容区起点即视口顶部）。判读线贴视口上沿会偏一格——标题滚进顶栏毛玻璃时
 * 高亮还停在上一章；取顶栏底缘之下，与读者实际阅读位置一致。
 * 高亮与跳转共用同一条线：跳转把目标标题精确停在线上，高亮自然跟随。
 * 跳转动画期间 [locked] 锁定目标标题，滚完再交还给滚动位置。
 */
internal class ArticleVisibleBlockState(
    val readLinePx: Int,
    lockedState: androidx.compose.runtime.MutableState<Int?>,
    visibleState: androidx.compose.runtime.State<Int?>,
) {
    var locked: Int? by lockedState
    val visible: Int? by visibleState
}

@Composable
private fun rememberArticleVisibleBlock(outline: ArticleOutlineState): ArticleVisibleBlockState {
    val density = LocalDensity.current
    val readLinePx = with(density) {
        WindowInsets.statusBars.getTop(density) + TeakChromeDefaults.TopBarHeight.roundToPx() + 8.dp.roundToPx()
    }
    val lockedState = remember { mutableStateOf<Int?>(null) }
    val visibleState = remember(outline.listState, readLinePx, outline.enabled) {
        derivedStateOf {
            if (!outline.enabled) return@derivedStateOf null
            lockedState.value ?: resolveArticleReadLineBlock(
                blocks = outline.listState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                    val block = (item.key as? String)
                        ?.takeIf { it.startsWith(ARTICLE_BLOCK_KEY_PREFIX) }
                        ?.removePrefix(ARTICLE_BLOCK_KEY_PREFIX)
                        ?.toIntOrNull() ?: return@mapNotNull null
                    block to item.offset
                },
                readLinePx = readLinePx,
            )
        }
    }
    return ArticleVisibleBlockState(readLinePx, lockedState, visibleState)
}

/** [本地新增] header 三个区段共用的输入，避免把一长串参数摊进每个 item 构建函数。 */
internal data class ArticleBodyInputs(
    val detail: ArticleDetail,
    val state: ArticleUiState,
    val holder: ArticleDetailStateHolder,
    val outline: ArticleOutlineState,
    val catalogEnabled: Boolean,
    val navEnabled: Boolean,
    val articleImages: List<String>,
    val onOpenArticle: (ArticleCollectionItem) -> Unit,
    val onOpenCatalog: () -> Unit,
)

/**
 * 正文 + 评论：正文作为评论列表 header，评论复用同一套 CommentScreen。
 * 从 ArticleActivity 拆出：Activity 只留窗口壳，正文/大纲/文集的接线都在这里。
 */
@Composable
internal fun ArticleBody(
    state: ArticleUiState,
    holder: ArticleDetailStateHolder,
    onOpenArticle: (ArticleCollectionItem) -> Unit,
    onLinkClick: (String) -> Unit,
    onBack: () -> Unit,
    outline: ArticleOutlineState,
) {
    val detail = state.detail ?: return
    // [本地新增] 文集目录 / 上下篇共用同一份数据：任一开关打开时才请求文集。
    val settings = com.aritxonly.bdfun.AppGraph.settings
    val catalogEnabled = settings.articleCollectionCatalog
    val navEnabled = settings.articleCollectionNav
    val catalogCollectionId = detail.collection?.id ?: 0L
    LaunchedEffect(holder, catalogCollectionId, catalogEnabled, navEnabled) {
        if (catalogCollectionId > 0L && (catalogEnabled || navEnabled)) {
            holder.loadCollection(catalogCollectionId)
        }
    }
    var catalogOpen by remember(detail.articleId) { mutableStateOf(false) }
    val articleImages = remember(detail.articleId) {
        detail.blocks.filterIsInstance<com.aritxonly.bdfun.core.model.article.ArticleContentBlock.Image>().map { it.url }
    }
    val visibleBlock = rememberArticleVisibleBlock(outline)
    val inputs = ArticleBodyInputs(
        detail = detail,
        state = state,
        holder = holder,
        outline = outline,
        catalogEnabled = catalogEnabled,
        navEnabled = navEnabled,
        articleImages = articleImages,
        onOpenArticle = onOpenArticle,
        onOpenCatalog = { catalogOpen = true },
    )
    val outlineScope = rememberCoroutineScope()
    ArticleCommentSection(
        detail = detail,
        outlineEnabled = outline.enabled,
        outlineListState = outline.listState,
        onBack = onBack,
    ) {
        articleBodyHeader(inputs)
        articleBodyBlocks(inputs, onLinkClick)
        articleBodyTail(inputs)
    }
    if (catalogEnabled) {
        ArticleCollectionSheet(
            show = catalogOpen,
            detail = state.collection,
            currentArticleId = detail.articleId,
            loading = state.collectionLoading,
            error = state.collectionError,
            onDismiss = { catalogOpen = false },
            onRetry = { detail.collection?.id?.takeIf { it > 0L }?.let { holder.loadCollection(it, retry = true) } },
            onOpenArticle = { item ->
                catalogOpen = false
                onOpenArticle(item)
            },
        )
    }
    if (outline.enabled) {
        ArticleOutlineSheet(
            show = outline.open,
            entries = outline.entries,
            currentBlock = visibleBlock.visible?.let { resolveArticleOutlineCurrentBlock(outline.entries, it) },
            onDismiss = outline.onDismiss,
            onSelect = { entry ->
                outline.onDismiss()
                jumpToOutlineEntry(
                    entry = entry,
                    inputs = inputs,
                    readLinePx = visibleBlock.readLinePx,
                    scope = outlineScope,
                    onLock = { visibleBlock.locked = it },
                )
            },
        )
    }
}

/**
 * 点大纲条目跳转到对应标题。
 *
 * animateScrollToItem 的落点不精确（实测停在目标前一项的中间），
 * 所以只用它做快速定位，落地后再按判读线做一步精确校正；
 * 动画期间锁定高亮在目标标题上，滚完再交还给滚动位置。
 */
private fun jumpToOutlineEntry(
    entry: ArticleOutlineEntry,
    inputs: ArticleBodyInputs,
    readLinePx: Int,
    scope: kotlinx.coroutines.CoroutineScope,
    onLock: (Int?) -> Unit,
) {
    // 正文首块下标：顶部占位(1) + 文集入口(0/1)。header 里两者合成一个 item、
    // 文集入口紧随其后，所以这个偏移是确定的。
    val bodyStart = 1 + if (
        inputs.catalogEnabled && (inputs.state.collection?.collection?.id ?: 0L) > 0L
    ) 1 else 0
    entry.blockIndex.takeIf { it in 0 until inputs.detail.blocks.size }?.let { block ->
        onLock(block)
        scope.launch {
            try {
                val listState = inputs.outline.listState
                listState.animateScrollToItem(bodyStart + block)
                val info = listState.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.key == ARTICLE_BLOCK_KEY_PREFIX + block }
                if (info != null && info.offset != readLinePx) {
                    val delta = (info.offset - readLinePx).toFloat()
                    listState.scroll { scrollBy(delta) }
                }
            } finally {
                onLock(null)
            }
        }
    }
}

/** header 第一段：顶栏占位 + （大纲模式下的）作者/头图头部 + 文集入口。 */
private fun LazyListScope.articleBodyHeader(inputs: ArticleBodyInputs) {
    // [本地修改] 小标题常驻顶栏，正文不再画大标题；这里只补足顶栏高度 +
    // （大纲模式下）作者/头图头部，两者合成一个 item，让正文首块下标可预测。
    // CommentListView 的 contentPadding 已含状态栏高度 + 4dp + topInset(4dp)，
    // 不能再重复加状态栏，否则顶部会多出一条空白。上游合并时保留。
    item(key = "article-top-inset") {
        Column {
            Spacer(Modifier.height(TeakChromeDefaults.TopBarHeight - 8.dp))
            if (inputs.outline.enabled) {
                ArticleContentHead(inputs.detail)
            }
        }
    }
    // [本地新增] 文集入口放在「标题/作者之后、正文之前」（对齐 BiliPai ArticleDetailScreen
    // 的 article-collection item 位置），不再挂到正文末尾。
    val catalogCollection = inputs.state.collection?.takeIf {
        inputs.catalogEnabled && it.collection.id > 0L
    }
    if (catalogCollection != null) {
        item(key = "article-collection-entry") {
            ArticleCollectionEntry(
                name = catalogCollection.collection.name,
                onClick = inputs.onOpenCatalog,
            )
        }
    }
}

/** header 第二段：正文块。大纲模式逐块输出（高亮/跳转按块定位），否则整块渲染。 */
private fun LazyListScope.articleBodyBlocks(
    inputs: ArticleBodyInputs,
    onLinkClick: (String) -> Unit,
) {
    val detail = inputs.detail
    val articleImages = inputs.articleImages
    if (inputs.outline.enabled) {
        itemsIndexed(
            detail.blocks,
            key = { index, _ -> ARTICLE_BLOCK_KEY_PREFIX + index },
        ) { _, block ->
            val photo = com.aritxonly.bdfun.ui.LocalPhotoViewer.current
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                ArticleBlock(
                    block = block,
                    onImageClick = { url -> photo.open(articleImages, articleImages.indexOf(url)) },
                    onLinkClick = onLinkClick,
                )
            }
        }
    } else {
        // 非大纲模式：正文整块渲染，保持原样（与本次改动前完全一致）。
        item(key = "article-content-blocks") {
            val photo = com.aritxonly.bdfun.ui.LocalPhotoViewer.current
            ArticleContent(
                detail = detail,
                onImageClick = { url -> photo.open(articleImages, articleImages.indexOf(url)) },
                onLinkClick = onLinkClick,
            )
        }
    }
}

/** header 第三段：互动栏 + 文集上下篇导航，放在正文末尾、评论之前。 */
private fun LazyListScope.articleBodyTail(inputs: ArticleBodyInputs) {
    val detail = inputs.detail
    val state = inputs.state
    val holder = inputs.holder
    // [本地修改] 互动栏放在正文末尾、评论之前（BiliPai 同款四项），
    // 底部留给评论 composer，两者不再重叠。上游合并时保留。
    item(key = "article-actions") {
        val page = com.aritxonly.bdfun.ui.LocalVideoPageState.current
        val context = LocalContext.current
        ArticleInteractionDock(
            article = detail,
            interaction = state.interaction,
            commentCount = null,
            onShare = {
                runCatching { context.startActivity(articleShareIntent(detail)) }
            },
            onFavorite = { holder.toggleFavorite() },
            onComment = { page.requestReplyFocus++ },
            onLike = { holder.toggleLike() },
            embedded = true,
        )
    }
    // [本地修改] 文集上下篇导航：开关关闭、或文章不属于文集时完全不渲染。
    // 只有文集 id 有效且有文章列表才算「属于文集」。
    val collection = state.collection?.takeIf {
        it.collection.id > 0L && it.articles.isNotEmpty()
    }
    if (inputs.navEnabled && (collection != null || state.collectionLoading || state.collectionError != null)) {
        item(key = "article-collection-nav") {
            val neighbors: ArticleCollectionNeighbors = if (collection != null) {
                resolveArticleCollectionNeighbors(collection.articles, detail.articleId)
            } else {
                ArticleCollectionNeighbors(position = null, total = 0, previous = null, next = null)
            }
            ArticleCollectionNavigation(
                title = collection?.collection?.name.orEmpty().ifBlank { "文集" },
                neighbors = neighbors,
                loading = state.collectionLoading,
                error = state.collectionError,
                onRetry = {
                    detail.collection?.id?.takeIf { it > 0L }?.let { holder.loadCollection(it, retry = true) }
                },
                onOpenArticle = inputs.onOpenArticle,
            )
        }
    }
}
