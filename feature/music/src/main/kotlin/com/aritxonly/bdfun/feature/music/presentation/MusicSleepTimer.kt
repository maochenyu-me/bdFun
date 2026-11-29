// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.feature.music.application.sleepTimerLabel
import com.aritxonly.bdfun.feature.music.application.sleepTimerOptions
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「更多」面板里的定时关闭分组。
 *
 * 为什么不沿用一排胶囊：6 枚胶囊平分宽度后每枚放不下「15 分钟」，
 * 文字会逐字换行变成竖排；而且档位海报式的「全部点亮」观感很差。
 * 这里改成行式选择：摘要一行，点开后才列出档位，选中项靠左侧圆点 + 主色文字标识，
 * 任何时刻只有一个选中项（关闭 / 15 / 30 / 45 / 60 / 90 互斥）。
 */
@Composable
internal fun MusicSleepTimerGroup(
    remainingMs: Long,
    active: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onPick: (Int) -> Unit,
    activeMinutes: Int = 0,
) {
    MusicMoreSection("定时关闭")
    MusicMoreChoice(
        label = "定时关闭",
        detail = if (active) sleepTimerLabel(remainingMs) else "未开启",
        selected = active,
        onClick = onToggleExpand,
    )
    if (!expanded) return
    Column {
        // 取消项排最前：开过之后想取消时第一眼就能看到。
        MusicSleepTimerOption(
            label = "关闭定时",
            selected = !active,
            onClick = { onPick(0) },
        )
        sleepTimerOptions.forEach { minutes ->
            MusicSleepTimerOption(
                label = "$minutes 分钟",
                selected = active && activeMinutes == minutes,
                onClick = { onPick(minutes) },
            )
        }
    }
}

/** 定时档位的一行：左侧圆点表示选中，不显示副标题。 */
@Composable
private fun MusicSleepTimerOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .musicClickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (selected) MusicColors.primary else Color.Transparent)
                .then(
                    // 未选中画一圈描边，否则「空着」看起来不像可点的选项。
                    if (selected) {
                        Modifier
                    } else {
                        Modifier.border(1.5.dp, MusicColors.tertiary, CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(MusicColors.onPrimary))
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = if (selected) MusicColors.primary else MusicColors.secondary,
            style = MiuixTheme.textStyles.body1,
        )
    }
}