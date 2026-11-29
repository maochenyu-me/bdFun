// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.feature.music.application.LyricsTimeline
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 歌词页。
 *
 * 高亮行跟随播放位置自动居中；用户手动滑动后 3 秒内不再抢回滚动位置，
 * 否则一边看歌词一边往回翻会被强行拽回。
 */
@Composable
internal fun MusicLyricsPage(
    lyrics: LyricsTimeline,
    positionMs: Long,
    lyricsOffsetMs: Long,
    showTranslation: Boolean,
    sourceLabel: String,
    loading: Boolean,
    emptyHint: String,
    onSeekTo: (Long) -> Unit,
    onSearchOnline: () -> Unit,
    onImportLocal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val activeIndex = remember(lyrics, positionMs, lyricsOffsetMs) { lyrics.indexAt(positionMs) }

    // 自动居中：只在「行变了」时滚一次，不逐帧跟随。
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && listState.isScrollInProgress.not()) {
            listState.animateScrollToItem(activeIndex.coerceAtLeast(0))
        }
    }

    if (lyrics.isEmpty) {
        MusicLyricsEmpty(
            loading = loading,
            sourceLabel = sourceLabel,
            emptyHint = emptyHint,
            onSearchOnline = onSearchOnline,
            onImportLocal = onImportLocal,
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            itemsIndexed(lyrics.lines) { index, line ->
                MusicLyricLine(
                    line = line,
                    active = index == activeIndex,
                    showTranslation = showTranslation,
                    onClick = { onSeekTo((line.fromMs - lyricsOffsetMs).coerceAtLeast(0L)) },
                )
            }
        }
    }
}

/** 歌词空态：给出两个能立刻做事的入口，而不是一句「暂无歌词」。 */
@Composable
private fun MusicLyricsEmpty(
    loading: Boolean,
    sourceLabel: String,
    emptyHint: String,
    onSearchOnline: () -> Unit,
    onImportLocal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (loading) "正在查找歌词…" else "这首歌还没有歌词",
            color = MusicColors.secondary,
            style = MiuixTheme.textStyles.body1,
        )
        // 没搜到、没有字幕轨、字幕请求失败在原来都只显示「暂无歌词」，
        // 用户分不出该重试还是该手动搜，所以补一行原因。
        if (!loading && emptyHint.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = emptyHint,
                color = MusicColors.tertiary,
                style = MiuixTheme.textStyles.footnote1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        MusicCapsule(label = "在线搜索", selected = true, onClick = onSearchOnline)
        Spacer(Modifier.height(10.dp))
        MusicCapsule(label = "导入 LRC", selected = false, onClick = onImportLocal)
        Spacer(Modifier.height(14.dp))
        Text(
            text = "当前来源：$sourceLabel",
            color = MusicColors.tertiary,
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}