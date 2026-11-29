package com.aritxonly.bdfun.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.feature.library.application.*

internal class LibraryPresentationStateHolder(chrome: PageChromePresentationState) {
    var consumedScrollTop by mutableIntStateOf(chrome.scrollTopRequest)
    var consumedBatch by mutableIntStateOf(chrome.batchRequest)
    var consumedSearch by mutableIntStateOf(chrome.searchRequest)
    var consumedBatchAction by mutableIntStateOf(chrome.batchActionRequest)
    var scrollTopTick by mutableIntStateOf(0)
    /** 长按/省略号打开的操作菜单目标；null 表示不显示。 */
    var sheetVideo by mutableStateOf<VideoItem?>(null)
    /** 菜单锚点（卡片窗口坐标）。 */
    var sheetAnchor by mutableStateOf(Rect.Zero)
}

/** 单个分类页的「回到顶部」消费进度。 */
internal class LibraryGridPresentationStateHolder(tick: Int) { var seenScrollTop by mutableIntStateOf(tick) }

/**
 * [本地修改] 「整页听视频」目标快照；上游合并时保留。
 *
 * 省略号菜单画在页面壳里，拿不到分类页内部的列表，所以由分类页在组合期
 * 把「当前分类 + 第一条 bvid + 收藏夹 id」写进来，菜单只读这一份。
 */
internal class LibraryListenTarget {
    var mode by mutableIntStateOf(-1)
    var firstBvid by mutableStateOf("")
    var title by mutableStateOf("")
    var folderId by mutableLongStateOf(0L)
}

/** [本地修改] 把目标交给菜单读的 CompositionLocal；未提供时菜单不显示该入口。 */
internal val LocalLibraryListenTarget =
    androidx.compose.runtime.compositionLocalOf<LibraryListenTarget?> { null }
