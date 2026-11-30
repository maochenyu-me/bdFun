package com.aritxonly.bdfun

import com.aritxonly.teak.common.chrome.TeakPageChrome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
internal fun MainShellEffects(shell: MainShellState) {
    val ui = shell.ui
    val tabPagerState = shell.navigation.pager
    val selected = tabPagerState.currentPage
    // 首页根返回由 MainActivity 的 OnBackPressedCallback 统一处理（收到后台而不是 finish）；
    // 这里只保留更靠内的返回逻辑：搜索与底栏搜索。后注册者优先，所以它们会先消费。
    // 系统返回键：结果页 → 带关键词/联想的搜索页 → 热搜首页 → 退出 App。
    androidx.activity.compose.BackHandler(enabled = ui.showSearch) {
        when {
            ui.searchSubmitted != null -> ui.searchSubmitted = null
            ui.searchQuery.isNotEmpty() -> ui.searchQuery = ""
            else -> ui.closeSearch()
        }
    }
    androidx.activity.compose.BackHandler(enabled = shell.bottom.showBottomSearch) {
        when {
            shell.bottom.bottomSubmitted != null -> shell.bottom.bottomSubmitted = null
            shell.bottom.bottomQuery.isNotEmpty() -> shell.bottom.bottomQuery = ""
            else -> shell.bottom.close()
        }
    }
    // 当前页面标识：用于页面过渡动画 + 返回键状态复位
    val pageKey = if (ui.showSearch) "search" else "tab$selected"
    LaunchedEffect(pageKey) { TeakPageChrome.reset() }

}
