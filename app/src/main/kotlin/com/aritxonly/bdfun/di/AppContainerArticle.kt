// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.core.domain.ArticleActionsRepository
import com.aritxonly.bdfun.core.domain.ArticleRepository
import com.aritxonly.bdfun.infra.bili.BiliArticleActionsRepository
import com.aritxonly.bdfun.infra.bili.BiliArticleRepository

/**
 * 专栏仓储的装配。
 *
 * 与 AppContainerWatchStats 同理：AppContainer 本体贴着 400 行尺寸门槛，
 * 扩展属性对调用点透明（`container.articleRepository` 不需要任何改动），
 * 上游合并时冲突面也只有这一个新文件。
 */
internal val AppContainer.articleRepository: ArticleRepository
    get() = BiliArticleRepository(api)

internal val AppContainer.articleActionsRepository: ArticleActionsRepository
    get() = BiliArticleActionsRepository(api)
