// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.feature.music.application.LyricLine
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 一行歌词。
 *
 * 只做**整行高亮**，不做逐字扫亮：逐字需要字级时间戳，
 * 只有部分在线源提供，字幕轨和本地 LRC 都没有，先统一成整行更一致。
 */
@Composable
internal fun MusicLyricLine(
    line: LyricLine,
    active: Boolean,
    showTranslation: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 高亮切换用动画而不是硬切：歌词页滚动时硬切会有闪烁感。
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0.42f,
        label = "lyricAlpha",
    )
    val weight = if (active) FontWeight.SemiBold else FontWeight.Normal
    Column(
        modifier = modifier
            .fillMaxWidth()
            .musicClickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 24.dp)
            .graphicsLayer { this.alpha = alpha },
    ) {
        Text(
            text = line.text,
            color = MusicColors.primary,
            style = MiuixTheme.textStyles.title3,
            fontWeight = weight,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (showTranslation && line.translation.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = line.translation,
                color = MusicColors.secondary,
                style = MiuixTheme.textStyles.body2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}