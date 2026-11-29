// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 音乐页所有前景色：背景已经压暗，这里固定高对比浅色，不随主题反转。 */
internal object MusicColors {
    val primary = Color(0xFFF2F3F5)
    val secondary = Color(0x99F2F3F5)
    val tertiary = Color(0x66F2F3F5)
    val onPrimary = Color(0xFF101216)
}

/**
 * 细滑条：进度条与音量条共用。
 *
 * 自己用 `pointerInput` 处理而不是 Material Slider：Music 页要「点哪跳哪 + 拖动跟手」，
 * Material 滑块的轨道高度和触摸区跟这套深色底不搭。
 */
@Composable
internal fun MusicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = MusicColors.primary,
) {
    Box(modifier = modifier.fillMaxWidth().height(28.dp)) {
        // 轨道画在中心；触摸层铺满整个 28dp 行高，细线才点得准。
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(MusicColors.tertiary),
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(value.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    fun report(x: Float) = onValueChange((x / width).coerceIn(0f, 1f))
                    // 先处理「单击」：只绑 drag 手势时点一下没任何反应，必须拖才算，
                    // 这和进度条的实际预期不符。点按时按位置直接跳，同时当作一次结束。
                    detectTapGestures(
                        onTap = { offset ->
                            report(offset.x)
                            onValueChangeFinished()
                        },
                    )
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    fun report(x: Float) = onValueChange((x / width).coerceIn(0f, 1f))
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> report(offset.x) },
                        onDragEnd = { onValueChangeFinished() },
                        onDragCancel = { onValueChangeFinished() },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            report(change.position.x)
                        },
                    )
                },
        )
    }
}

/** 时间文案：mm:ss，超过一小时补小时位。 */
internal fun formatMusicTime(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000L
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)
}

/** 传输三键：上一首 / 播放暂停 / 下一首。 */
@Composable
internal fun MusicTransportRow(
    playing: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    transport: MusicTransportActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicRoundButton("上一首", 56.dp, hasPrevious, transport.onPrevious) { MusicSkipGlyph(previous = true) }
        Spacer(Modifier.width(28.dp))
        MusicRoundButton("${if (playing) "暂停" else "播放"}", 76.dp, true, transport.onPlayPause, filled = true) {
            MusicPlayGlyph(playing = playing, tint = MusicColors.onPrimary)
        }
        Spacer(Modifier.width(28.dp))
        MusicRoundButton("下一首", 56.dp, hasNext, transport.onNext) { MusicSkipGlyph(previous = false) }
    }
}

@Composable
private fun MusicRoundButton(
    label: String,
    diameter: androidx.compose.ui.unit.Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    filled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val background =
        if (filled) MusicColors.primary.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.10f)
    Box(
        modifier = Modifier
            .width(diameter)
            .height(diameter)
            .clip(CircleShape)
            .background(background)
            .semantics { contentDescription = label }
            .musicClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** 标题 + UP 名；标题固定两行，不挤压下方控件。 */
@Composable
internal fun MusicTitleBlock(title: String, author: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = MusicColors.primary,
            style = MiuixTheme.textStyles.title3,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (author.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = author,
                color = MusicColors.secondary,
                style = MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}