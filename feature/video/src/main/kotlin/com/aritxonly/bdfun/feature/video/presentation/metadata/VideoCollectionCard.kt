package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoEpisode
import com.aritxonly.bdfun.core.model.video.VideoPage
import com.aritxonly.teak.common.theme.LocalTeakContentColors

@Composable
internal fun VideoCollectionCard(
    title: String,
    episodes: List<VideoEpisode>,
    currentCid: Long,
    currentBvid: String,
    maxSheetHeight: Dp,
    slots: VideoDetailTailSlots,
    onSelect: (VideoEpisode) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val currentIndex = episodes.indexOfFirst { it.cid == currentCid }.let { byCid ->
        if (byCid >= 0) byCid else episodes.indexOfFirst { it.bvid == currentBvid }.coerceAtLeast(0)
    }
    val pages = remember(episodes) {
        episodes.mapIndexed { index, episode ->
            VideoPage(episode.cid, index + 1, episode.title, episode.duration, episode.cover)
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(LocalTeakContentColors.current.groupedBackground)) {
        VideoCollectionHeader(title, episodes.size, currentIndex) { open = true }
    }
    VideoPagesSheet(
        show = open,
        title = title,
        pages = pages,
        currentIndex = currentIndex,
        fallbackCover = "",
        publishDate = 0L,
        collectionRow = { index, active, onClick ->
            slots.collectionRow(episodes[index], active, onClick)
        },
        onDismiss = { open = false },
        onPage = { page ->
            open = false
            episodes.getOrNull(page.page - 1)?.let(onSelect)
        },
        cover = slots.cover,
        maxBodyHeight = maxSheetHeight,
    )
}
