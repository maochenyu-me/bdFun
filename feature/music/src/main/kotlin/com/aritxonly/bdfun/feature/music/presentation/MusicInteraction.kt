// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 音乐页统一点击行为：无涟漪。
 *
 * 深色渐变背景上，Material 默认涟漪（亮色圆形扩散）会显得很脏；
 * 点击反馈靠内容自身变化（如高亮切行）承担。
 */
internal fun Modifier.musicClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    clickable(
        interactionSource = interaction,
        indication = null,
        enabled = enabled,
        onClick = onClick,
    )
}

/** 深色底上的胶囊（底部「封面 / 歌词」切换、面板入口用）。 */
@Composable
internal fun MusicCapsule(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .musicClickable(onClick = onClick)
            .background(
                color = if (selected) MusicColors.primary.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.10f),
                shape = CircleShape,
            )
            .padding(horizontal = 22.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) MusicColors.onPrimary else MusicColors.secondary,
            style = MiuixTheme.textStyles.body2,
        )
    }
}