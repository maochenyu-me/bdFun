package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.aritxonly.bdfun.feature.home.presentation.NativeRefreshToTopEffect

@Composable
internal fun FeedRefreshEffect(
    state: FeedState, loggedIn: Boolean, refreshTick: Int,
    showRefresh: androidx.compose.runtime.MutableState<Boolean>,
) {
    LaunchedEffect(state, loggedIn) { state.ensureLoaded(loggedIn) }
    NativeRefreshToTopEffect(
        request = refreshTick,
        isBusy = { state.refreshing || state.loading },
        scrollToTop = { state.listState.animateScrollToItem(0) },
        refresh = {
            val show = state.filterMid == null
            if (show) showRefresh.value = true
            try { state.refresh(loggedIn) } finally { if (show) showRefresh.value = false }
        },
    )
}
