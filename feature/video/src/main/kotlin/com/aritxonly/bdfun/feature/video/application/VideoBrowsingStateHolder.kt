package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.model.video.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VideoVisit(val video: VideoItem, val visitedAtMs: Long, val forceAutoPlay: Boolean) {
    val key get() = video.bvid.ifBlank { "av${video.aid}" }
}

data class VideoBrowsingState(
    val visits: List<VideoVisit> = emptyList(),
    val backStack: List<VideoVisit> = emptyList(),
) {
    val current get() = backStack.lastOrNull()
}

/** 访问记录留到本次浏览结束。返回只移除导航层级，卡片仍可再次选中。 */
class VideoBrowsingStateHolder(private val now: () -> Long = System::currentTimeMillis) {
    private val mutableState = MutableStateFlow(VideoBrowsingState())
    val state = mutableState.asStateFlow()

    fun start(video: VideoItem) {
        if (mutableState.value.current == null) open(video)
    }

    fun open(video: VideoItem, forceAutoPlay: Boolean = false): Boolean {
        mutableState.value = snapshotAfterOpen(video, forceAutoPlay) ?: return false
        return true
    }

    fun snapshotAfterOpen(video: VideoItem, forceAutoPlay: Boolean = false): VideoBrowsingState? {
        val current = mutableState.value
        if (video.bvid.isBlank() && video.aid <= 0L) return null
        val visit = VideoVisit(video, now(), forceAutoPlay)
        if (visit.key == current.current?.key) return null
        return VideoBrowsingState(
            visits = current.visits.filterNot { it.key == visit.key } + visit,
            backStack = current.backStack.filterNot { it.key == visit.key } + visit,
        )
    }

    fun restore(snapshot: VideoBrowsingState) {
        mutableState.value = snapshot
    }

    fun remove(key: String): Boolean {
        val current = mutableState.value
        if (current.current?.key == key || current.visits.none { it.key == key }) return false
        mutableState.value = VideoBrowsingState(
            visits = current.visits.filterNot { it.key == key },
            backStack = current.backStack.filterNot { it.key == key },
        )
        return true
    }

    fun clear() {
        mutableState.value = VideoBrowsingState()
    }

    fun goBack(): Boolean {
        val current = mutableState.value
        if (current.backStack.size < 2) return false
        mutableState.value = current.copy(backStack = current.backStack.dropLast(1))
        return true
    }
}
