// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.feature.music.application.LyricsTimeline
import com.aritxonly.bdfun.feature.music.application.MusicPage
import com.aritxonly.bdfun.feature.music.application.MusicUiState
import com.aritxonly.bdfun.feature.music.application.toUi
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Music 听视频整页容器。
 *
 * 结构：背景 → 顶栏（返回 / 标题 / 更多）→ 两页 Pager（封面 / 歌词）→ 底部胶囊。
 * 页面本身不持有播放器：状态来自 [MusicUiState]，动作通过 [MusicActions] 派发。
 */
@Composable
fun MusicScreen(
    state: MusicUiState,
    actions: MusicActions,
    cover: @Composable (String, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    /** 顶栏右侧的常驻状态文案（目前只有定时关闭倒计时）；null 表示不显示。 */
    statusChip: String? = null,
) {
    val configuration = LocalConfiguration.current
    val layout = resolveMusicLayout(
        widthDp = configuration.screenWidthDp.toFloat(),
        heightDp = configuration.screenHeightDp.toFloat(),
    )
    val pagerState = rememberPagerState(initialPage = state.page.ordinal) { musicPages.size }

    // 状态里的 page 与 pager 双向同步：点胶囊要滚过去，滑动手势也要写回状态。
    LaunchedEffect(state.page) {
        val target = state.page.ordinal
        if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
    }
    LaunchedEffect(pagerState.settledPage) {
        val target = musicPages[pagerState.settledPage]
        if (state.page != target) actions.navigation.onPageSelected(target)
    }

    Box(modifier = modifier.fillMaxSize()) {
        MusicBackground(palette = musicPaletteFromSeed(state.palette.takeIf { it != 0 }))

        Column(Modifier.fillMaxSize()) {
            MusicTopBar(
                title = state.queueTitle.ifBlank { "听视频" },
                onBack = actions.navigation.onBack,
                onMore = actions.navigation.onOpenMore,
                statusChip = statusChip,
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) { index ->
                MusicPageContent(
                    page = musicPages[index],
                    state = state,
                    actions = actions,
                    cover = cover,
                    layout = layout,
                )
            }
            MusicBottomCapsule(page = state.page, onSelect = actions.navigation.onPageSelected)
        }

        MusicStatusOverlay(loading = state.loading, error = state.error)

        // 队列面板只吃 queue：播放位置每 250ms 变一次，传整个 state 会让面板跟着重组，
        // 打开动画与位置刷新叠在一起就是掉帧。
        AnimatedVisibility(
            visible = state.showQueue,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            MusicQueueSheetScrim(
                queue = state.queue,
                onSelect = actions.navigation.onSelectTrack,
                onClose = actions.navigation.onCloseQueue,
            )
        }

        AnimatedVisibility(
            visible = state.showMore,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            MusicMoreSheetScrim(state = state, actions = actions)
        }
    }
}

/** 单页内容：封面页与歌词页各取所需，不把两边参数混在一起。 */
@Composable
private fun MusicPageContent(
    page: MusicPage,
    state: MusicUiState,
    actions: MusicActions,
    cover: @Composable (String, Modifier) -> Unit,
    layout: MusicLayoutSpec,
) {
    when (page) {
        MusicPage.Cover -> MusicCoverPage(
            content = MusicCoverContent(
                title = state.title,
                author = state.author,
                lyricPreview = lyricPreview(state.lyrics.timeline, state.playback.positionMs, state.lyrics.emptyHint),
                playing = state.playing,
                positionMs = state.playback.positionMs,
                durationMs = state.playback.durationMs,
                hasPrevious = state.hasPrevious,
                hasNext = state.hasNext,
                playMode = state.playMode.toUi(),
                volume = state.volume,
            ),
            transport = actions.transport,
            preferences = actions.preferences,
            onOpenQueue = actions.navigation.onOpenQueue,
            onOpenMore = actions.navigation.onOpenMore,
            layout = layout,
            cover = { coverModifier -> cover(state.cover, coverModifier) },
        )

        MusicPage.Lyrics -> MusicLyricsPage(
            lyrics = state.lyrics.timeline,
            positionMs = state.playback.positionMs,
            lyricsOffsetMs = state.lyrics.offsetMs,
            showTranslation = state.lyrics.showTranslation,
            sourceLabel = state.lyrics.source.label,
            loading = state.lyrics.loading,
            emptyHint = state.lyrics.emptyHint,
            onSeekTo = actions.transport.onSeek,
            onSearchOnline = actions.preferences.onSearchOnlineLyrics,
            onImportLocal = actions.preferences.onImportLocalLyrics,
        )
    }
}

@Composable
private fun MusicTopBar(title: String, onBack: () -> Unit, onMore: () -> Unit, statusChip: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicCircleIcon("返回", onBack) { MusicArrowGlyph() }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = MusicColors.secondary,
            style = MiuixTheme.textStyles.body2,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (statusChip != null) {
            Text(
                text = statusChip,
                color = MusicColors.tertiary,
                style = MiuixTheme.textStyles.footnote1,
                maxLines = 1,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
        MusicCircleIcon("更多", onMore) { MusicDotsGlyph() }
    }
}

@Composable
private fun MusicCircleIcon(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .semantics { contentDescription = label }
            .musicClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun MusicBottomCapsule(page: MusicPage, onSelect: (MusicPage) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            musicPages.forEach { item ->
                MusicCapsule(
                    label = musicPageLabel(item),
                    selected = item == page,
                    onClick = { onSelect(item) },
                )
            }
        }
    }
}

/** 状态覆盖层：只在加载与错误时出现，不挡住顶栏按钮。 */
@Composable
private fun MusicStatusOverlay(loading: Boolean, error: String) {
    if (!loading && error.isBlank()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 84.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = if (loading) "正在准备音轨…" else error,
                color = MusicColors.secondary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
    }
}

/** 封面页的实时歌词预览：当前行优先，没有就取第一行，再没有就给空态原因。 */
internal fun lyricPreview(lyrics: LyricsTimeline, positionMs: Long, emptyHint: String = ""): String {
    if (lyrics.isEmpty) return emptyHint.ifBlank { "暂无歌词" }
    val index = lyrics.indexAt(positionMs)
    return lyrics.lines.getOrNull(if (index >= 0) index else 0)?.text.orEmpty()
        .ifBlank { emptyHint.ifBlank { "暂无歌词" } }
}