// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.feature.music.application.MusicPlayMode
import com.aritxonly.bdfun.feature.music.application.MusicQueue
import com.aritxonly.bdfun.feature.music.application.MusicTrack
import com.aritxonly.bdfun.feature.music.application.MusicUiState
import com.aritxonly.bdfun.feature.music.application.sleepTimerLabel
import com.aritxonly.bdfun.feature.music.application.sleepTimerOptions
import com.aritxonly.bdfun.feature.music.application.toUi
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 面板共用的遮罩：点击面板外面关闭。
 *
 * 遮罩只铺在**面板之上**的那块区域，不用整屏 Box 叠一层 45% 黑：
 * 全屏半透明层会让整屏每帧重绘（含封面与背景渐变），打开面板瞬间最容易掉帧。
 */
@Composable
private fun MusicSheetScrim(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    // 用 weight 把上方空白撑开：面板始终贴底，空白区可点关闭，且不覆盖面板本身。
    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black.copy(alpha = 0.45f))
                .musicClickable(onClick = onDismiss),
        )
        content()
    }
}

/**
 * 播放队列面板：底部升起，列出整条队列并标出当前曲。
 *
 * 只接收 [queue]（不接整个 UiState）：
 * 播放位置每 250ms 变一次，若把 `MusicUiState` 整个传进来，面板会跟着每帧重组，
 * 打开动画期间正好和渐变叠加，看起来就是掉帧。
 *
 * 打开时用 `scrollToItem` **跳**到当前曲，不要 `animateScrollToItem`：
 * 从 0 滚到第 150 首的一路动画会连续组合几十屏行，这是 227 首队列卡顿的主因。
 */
@Composable
internal fun MusicQueueSheet(
    queue: MusicQueue,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val listState = rememberLazyListState(
        // 初始位置直接给当前曲，省掉「先排 0 号再滚走」的多余组合。
        initialFirstVisibleItemIndex = queue.index.coerceAtLeast(0),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.62f)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(Color(0xFF15171C))
            .navigationBarsPadding(),
    ) {
        MusicSheetHeader(
            title = queue.title.ifBlank { "播放队列" } + "（${queue.tracks.size}）",
            onClose = onClose,
        )
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            itemsIndexed(
                items = queue.tracks,
                key = { _, track -> track.key },
                contentType = { _, _ -> "music-queue-row" },
            ) { index, track ->
                MusicQueueRow(
                    index = index,
                    track = track,
                    active = index == queue.index,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

/** [本地修改] 队列面板连同遮罩；上游合并时保留。 */
@Composable
internal fun MusicQueueSheetScrim(
    queue: MusicQueue,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
) = MusicSheetScrim(onDismiss = onClose) { MusicQueueSheet(queue, onSelect, onClose) }

@Composable
private fun MusicQueueRow(index: Int, track: MusicTrack, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .musicClickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = (index + 1).toString(),
            color = if (active) MusicColors.primary else MusicColors.tertiary,
            style = MiuixTheme.textStyles.footnote1,
            modifier = Modifier.width(26.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (active) MusicColors.primary else MusicColors.secondary,
                style = MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.author.isNotBlank()) {
                Text(
                    text = track.author,
                    color = MusicColors.tertiary,
                    style = MiuixTheme.textStyles.footnote1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (active) {
            Spacer(Modifier.width(10.dp))
            Text("播放中", color = MusicColors.primary, style = MiuixTheme.textStyles.footnote1)
        }
    }
}

/** 更多面板：播放模式四档直选、定时关闭、列表、歌词来源/搜索/导入/校准。 */
@Composable
internal fun MusicMoreSheet(state: MusicUiState, actions: MusicActions) {
    // 定时关闭的展开态只属于这个面板，跟着面板生命周期存活即可。
    var sleepExpanded by rememberSaveable { mutableStateOf(false) }
    // 面板高度按内容走，最多占九成屏；内容超出时自己滚。
    // 之前的固定 52% 高度把「导入本地 LRC」和校准条裁在屏幕外，且整块不可滚动。
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.9f)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(Color(0xFF15171C))
            .navigationBarsPadding(),
    ) {
        MusicSheetHeader(title = "更多", onClose = actions.navigation.onCloseMore)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            MusicMoreSection("播放模式")
            MusicPlayMode.options.forEach { mode ->
                MusicMoreChoice(
                    label = mode.label,
                    detail = mode.detail,
                    selected = state.playMode == mode,
                    onClick = { actions.preferences.onSetPlayMode(mode) },
                )
            }
            Spacer(Modifier.height(10.dp))
            MusicMoreSection("启动")
            MusicMoreChoice(
                label = "打开时自动播放",
                detail = if (state.autoPlay) "已开启" else "已关闭",
                selected = state.autoPlay,
                onClick = { actions.preferences.onSetAutoPlay(!state.autoPlay) },
            )
            Spacer(Modifier.height(10.dp))
            MusicSleepTimerGroup(
                remainingMs = state.sleepRemainingMs,
                active = state.sleepTimerActive,
                activeMinutes = state.sleepActiveMinutes,
                expanded = sleepExpanded,
                onToggleExpand = { sleepExpanded = !sleepExpanded },
                onPick = actions.preferences.onSetSleepTimer,
            )
            Spacer(Modifier.height(10.dp))
            MusicMoreSection("列表")
            MusicMoreChoice(
                label = "查看播放列表",
                detail = "${state.queue.tracks.size} 首",
                selected = false,
                onClick = {
                    // 从「更多」里打开列表：先收起「更多」，否则两个底部面板会叠在一起。
                    actions.navigation.onCloseMore()
                    actions.navigation.onOpenQueue()
                },
            )
            Spacer(Modifier.height(10.dp))
            MusicLyricsSection(state = state, actions = actions)
        }
    }
}

/** 「更多」里的歌词分组：翻译、来源、搜索、导入、校准。 */
@Composable
private fun MusicLyricsSection(state: MusicUiState, actions: MusicActions) {
    MusicMoreSection("歌词")
    MusicMoreChoice(
        label = "显示翻译",
        detail = if (state.lyrics.showTranslation) "已开启" else "已关闭",
        selected = state.lyrics.showTranslation,
        onClick = { actions.preferences.onToggleTranslation(!state.lyrics.showTranslation) },
    )
    MusicMoreChoice(
        label = "当前歌词来源",
        detail = state.lyrics.source.label,
        selected = false,
        onClick = {},
    )
    MusicMoreChoice(
        label = "在线搜索歌词",
        detail = "按标题与 UP 匹配",
        selected = state.lyrics.loading,
        onClick = actions.preferences.onSearchOnlineLyrics,
    )
    MusicMoreChoice(
        label = "导入本地 LRC",
        detail = "按当前 cid 保存",
        selected = false,
        onClick = actions.preferences.onImportLocalLyrics,
    )
    Spacer(Modifier.height(6.dp))
    // 校准原来常驻歌词页底部，会挤掉歌词可视区；改成面板里的四档 + 重置。
    MusicLyricsOffsetSection(
        offsetMs = state.lyrics.offsetMs,
        onStep = actions.preferences.onLyricsOffsetStep,
    )
}

/** 歌词时间校准：四档微调 + 一键归零。 */
@Composable
private fun MusicLyricsOffsetSection(offsetMs: Long, onStep: (Long) -> Unit) {
    MusicMoreSection("歌词校准")
    Text(
        text = "当前偏移 ${if (offsetMs >= 0) "+" else ""}${offsetMs / 100.0} 秒",
        color = MusicColors.tertiary,
        style = MiuixTheme.textStyles.footnote1,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(-500L to "-0.5", -100L to "-0.1", 100L to "+0.1", 500L to "+0.5").forEach { (step, label) ->
            MusicCapsule(
                label = label,
                selected = false,
                onClick = { onStep(step) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    MusicCapsule(
        label = "重置校准",
        selected = false,
        onClick = { if (offsetMs != 0L) onStep(-offsetMs) },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** [本地修改] 更多面板连同遮罩；上游合并时保留。 */
@Composable
internal fun MusicMoreSheetScrim(state: MusicUiState, actions: MusicActions) =
    MusicSheetScrim(onDismiss = actions.navigation.onCloseMore) { MusicMoreSheet(state, actions) }

@Composable
private fun MusicSheetHeader(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = MusicColors.primary,
            style = MiuixTheme.textStyles.title3,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(34.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .semantics { contentDescription = "关闭" }
                .musicClickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) { MusicCloseGlyph() }
    }
}

@Composable
internal fun MusicMoreSection(title: String) {
    Text(
        text = title,
        color = MusicColors.tertiary,
        style = MiuixTheme.textStyles.footnote1,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

@Composable
internal fun MusicMoreChoice(label: String, detail: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .musicClickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = if (selected) MusicColors.primary else MusicColors.secondary,
            style = MiuixTheme.textStyles.body1,
        )
        Text(
            text = detail,
            color = MusicColors.tertiary,
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}