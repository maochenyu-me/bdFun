package com.aritxonly.bdfun

import com.aritxonly.bdfun.navigateToVideo
import com.aritxonly.bdfun.navigateToLogin
import android.content.Context
import androidx.compose.runtime.Composable
import com.aritxonly.bdfun.ui.LibraryScreen
import com.aritxonly.bdfun.ui.LibraryScreenRequest
import com.aritxonly.bdfun.ui.LibraryNavigation

@Composable
internal fun LibraryScreenRoute(
    context: Context, fixedMode: Int = 0, title: String = "收藏",
    searchOverlayHost: com.aritxonly.bdfun.ui.LibrarySearchOverlayHost? = null,
) {
    val owner = AppGraph.session.value?.mid
    LibraryScreen(
        LibraryScreenRequest(owner != null, owner, fixedMode, title, AppGraph.session.identity.revision),
        LibraryNavigation({ navigateToLogin(context) }, { (context as? android.app.Activity)?.finish() },
            { video ->
                // [本地修改] 专栏历史条目（articleId 非 0）进应用内阅读页；上游合并时保留这段分流。
                if (video.articleId > 0L) {
                    context.startActivity(com.aritxonly.bdfun.navigation.createRouteIntent(
                        context, com.aritxonly.bdfun.core.navigation.Route.Article(video.articleId, title = video.title),
                    ))
                } else {
                    navigateToVideo(context, video)
                }
            }),
        AppGraph.libraryDependencies,
        searchOverlayHost = searchOverlayHost,
    )
}
