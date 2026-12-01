// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons

/** 提交片段入口：剪刀对应「切出片段」语义，不再用三点「更多」图标。 */
@Composable
internal fun SponsorSubmitGlyph(tint: Color = Color.White) {
    AppGlyph(LucideIcons.Scissors, tint, size = 22.dp)
}

@Composable
internal fun SponsorSubmitAction(onDismiss: () -> Unit, onOpen: () -> Unit) {
    HalfMoreChoiceRow(label = "提交 SponsorBlock 片段", value = "", glyph = { SponsorSubmitGlyph() }) {
        onDismiss()
        onOpen()
    }
}
