package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow

@Composable
internal fun FeedPaginationEffects(state: FeedState, loggedIn: Boolean) {
    LaunchedEffect(state.type, state.filterMid) { state.listState.scrollToItem(0) }
    LaunchedEffect(state, state.type, state.filterMid) {
        snapshotFlow {
            val info = state.listState.layoutInfo
            val count = info.totalItemsCount
            val last = info.visibleItemsInfo.maxOfOrNull { it.index } ?: -1
            if (count > 0 && last >= 0 && last >= count - 2) last to count else null
        }.collect { trigger ->
            if (trigger != null && state.error == null) {
                state.loadMore(loggedIn)
            }
        }
    }

}
