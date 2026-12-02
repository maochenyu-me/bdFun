// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.article.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.ArticleActionsRepository
import com.aritxonly.bdfun.core.domain.ArticleRepository
import com.aritxonly.bdfun.core.model.article.ArticleDetail
import com.aritxonly.bdfun.core.model.article.ArticleInteraction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 阅读页状态：加载 / 错误 / 互动。只暴露不可变快照。 */
data class ArticleUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val detail: ArticleDetail? = null,
    val interaction: ArticleInteraction = ArticleInteraction(),
    /** 写操作进行中：按钮转圈、防重复提交。 */
    val likePending: Boolean = false,
    val favoritePending: Boolean = false,
    val message: String? = null,
    // [本地修改] 文集上下篇：当前文章属于某个文集时才有内容；上游合并时保留。
    val collectionLoading: Boolean = false,
    val collectionError: String? = null,
    val collection: com.aritxonly.bdfun.core.model.article.ArticleCollectionDetail? = null,
)

/**
 * 阅读页业务状态。
 *
 * 每次请求前后核对「页面是否已关闭」，关闭或换文章后拒收迟到结果；
 * 协程取消要传播给调用方，不吞成错误态。
 */
class ArticleDetailStateHolder(
    private val repository: ArticleRepository,
    private val actions: ArticleActionsRepository,
    private val scope: CoroutineScope,
    private val articleId: Long,
    private val dynamicId: String,
) {
    private val mutable = MutableStateFlow(ArticleUiState())
    val state = mutable.asStateFlow()
    @Volatile private var closed = false

    fun load(retry: Boolean = false) {
        if (closed) return
        if (!retry && mutable.value.detail != null) return
        mutable.value = mutable.value.copy(loading = true, error = null)
        scope.launch {
            when (val result = repository.detail(articleId)) {
                is Outcome.Success -> {
                    if (closed) return@launch
                    mutable.value = mutable.value.copy(loading = false, detail = result.value)
                    loadInteraction()
                    // [本地修改] 当前文章属于某个文集时顺带拉文集目录，供上下篇导航使用；
                    // 不属于文集就不发请求。上游合并时保留。
                    result.value.collection?.id?.takeIf { it > 0L }?.let(::loadCollection)
                }
                is Outcome.Failure -> {
                    if (closed) return@launch
                    mutable.value = mutable.value.copy(loading = false, error = result.error.humanText())
                }
            }
        }
    }

    private fun loadInteraction() {
        scope.launch {
            val result = repository.interaction(articleId)
            // [本地修改] 用户已操作过互动后，迟到的初始状态不能覆盖乐观结果。
            if (closed || result !is Outcome.Success || interactionTouched) return@launch
            mutable.value = mutable.value.copy(interaction = result.value)
        }
    }
    @Volatile private var interactionTouched = false

    /**
     * [本地修改] 拉取所属文集的完整目录（上下篇导航的数据源）。
     *
     * 失败只记录文案供界面重试，不影响正文与评论；
     * 迟到结果同样按 closed 标记拒收。上游合并时保留。
     */
    fun loadCollection(collectionId: Long, retry: Boolean = false) {
        if (closed) return
        if (!retry && mutable.value.collection?.collection?.id == collectionId) return
        mutable.value = mutable.value.copy(collectionLoading = true, collectionError = null)
        scope.launch {
            when (val result = repository.collection(collectionId)) {
                is Outcome.Success -> {
                    if (closed) return@launch
                    mutable.value = mutable.value.copy(collectionLoading = false, collection = result.value)
                }
                is Outcome.Failure -> {
                    if (closed) return@launch
                    mutable.value = mutable.value.copy(
                        collectionLoading = false,
                        collectionError = result.error.humanText(),
                    )
                }
            }
        }
    }

    fun toggleLike() {
        val current = mutable.value
        if (closed || current.likePending || current.detail == null) return
        interactionTouched = true
        val next = !current.interaction.liked
        // 乐观更新：先改 UI，失败再回滚。
        // [本地修改] 计数以 detail.stats 为底再叠 interaction，避免 stats 为空时数字不更新。
        mutable.value = current.copy(
            likePending = true,
            interaction = current.interaction.copy(
                liked = next,
                stats = (current.interaction.stats ?: current.detail.stats)?.let {
                    it.copy(like = ((it.like ?: 0) + if (next) 1 else -1).coerceAtLeast(0))
                },
            ),
        )
        scope.launch {
            val result = actions.like(articleId, dynamicId, next)
            if (closed) return@launch
            if (result is Outcome.Success) {
                // [本地修改] 成功后以服务端返回的新值固化，不再依赖一次可能有竞态的 reload。
                mutable.value = mutable.value.copy(
                    likePending = false,
                    interaction = mutable.value.interaction.copy(
                        liked = next,
                        stats = (mutable.value.interaction.stats ?: mutable.value.detail?.stats),
                    ),
                )
            } else if (result is Outcome.Failure) {
                mutable.value = mutable.value.copy(
                    likePending = false,
                    interaction = current.interaction,
                    message = result.error.humanText(),
                )
            }
        }
    }

    fun toggleFavorite() {
        val current = mutable.value
        if (closed || current.favoritePending || current.detail == null) return
        interactionTouched = true
        val next = !current.interaction.favorited
        mutable.value = current.copy(
            favoritePending = true,
            interaction = current.interaction.copy(favorited = next),
        )
        scope.launch {
            val result = actions.favorite(articleId, next)
            if (closed) return@launch
            mutable.value = mutable.value.copy(
                favoritePending = false,
                interaction = if (result is Outcome.Success) mutable.value.interaction else current.interaction,
                message = (result as? Outcome.Failure)?.error?.humanText()
                    ?: if (next) "已收藏" else "已取消收藏",
            )
        }
    }

    fun consumeMessage() {
        if (mutable.value.message != null) mutable.value = mutable.value.copy(message = null)
    }

    fun close() {
        closed = true
    }
}

internal fun com.aritxonly.bdfun.core.common.AppError.humanText(): String = when (this) {
    is com.aritxonly.bdfun.core.common.AppError.Network -> message
    com.aritxonly.bdfun.core.common.AppError.LoginExpired -> "登录已失效，请重新登录"
    is com.aritxonly.bdfun.core.common.AppError.RiskControl -> message
    is com.aritxonly.bdfun.core.common.AppError.Parsing -> "内容解析失败"
    is com.aritxonly.bdfun.core.common.AppError.Unknown -> message
}