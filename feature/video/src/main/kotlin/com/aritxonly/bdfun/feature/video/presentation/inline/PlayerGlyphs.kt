package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.*
import top.yukonga.miuix.kmp.icon.extended.*
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.glass.HomeOutline

@Composable
internal fun InlineBackGlyph() {
    AppGlyph(MiuixIcons.ChevronBackward, Color.White, size = 20.dp)
}

/** 半屏「返回首页」用 Miuix 玻璃图标集的空心 HomeOutline，和实心的常规 Home 区分开。 */
@Composable
internal fun InlineHomeGlyph(tint: Color = Color.White) {
    // 玻璃图标带 28dp 画布（图形只占约 24/28），24dp 才和 24dp 画布的返回/耳机等视觉同大。
    AppGlyph(MiuixIcons.Glass.HomeOutline, tint, size = 24.dp)
}

/** 相同耳机语义共用同一 Lucide 资源。 */
@Composable
internal fun InlineHeadphoneGlyph() {
    AppGlyph(LucideIcons.Headphones, Color.White, size = 22.dp)
}

/** 半屏投屏保留预设选中的 ScreenMirroring，与全屏 Cast 区分。 */
@Composable
internal fun InlineCastGlyph() {
    AppGlyph(MiuixIcons.ScreenMirroring, Color.White, size = 23.dp)
}

@Composable
internal fun InlineMoreGlyph(tint: Color = Color.White) {
    AppGlyph(MiuixIcons.More, tint, size = 22.dp)
}
