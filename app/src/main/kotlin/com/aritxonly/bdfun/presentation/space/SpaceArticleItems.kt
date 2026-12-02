package com.aritxonly.bdfun

import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.bdfun.navigation.createRouteIntent
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.ui.showToast

internal fun androidx.compose.foundation.lazy.LazyListScope.spaceArticleItems(
    content: SpaceScreenContent, actions: SpaceScreenActions,
) {
    val context = actions.context
    val articles = content.snapshot.articles.items
    val articleLoading = content.snapshot.articles.loading
    val tabEnterModifier = Modifier
    items(articles, key = { "article-${it.id}" }) { article ->
        val useNative = LocalSettingsBindings.current.articleInSpace
        SpaceArticleRow(
            article = article,
            modifier = tabEnterModifier,
            onClick = {
                if (useNative) {
                    // [本地修改] 专栏适配开启时进应用内阅读页；关闭时保持原来的浏览器外跳。
                    runCatching {
                        context.startActivity(createRouteIntent(context, Route.Article(article.id, title = article.title)))
                    }.onFailure { context.showToast("无法打开专栏") }
                } else {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://www.bilibili.com/read/cv${article.id}"),
                            ),
                        )
                    }.onFailure { context.showToast("无法打开图文") }
                }
            },
        )
    }
    if (articleLoading) {
        item(key = "article-loading") { SpaceLoadingRow() }
    }
}