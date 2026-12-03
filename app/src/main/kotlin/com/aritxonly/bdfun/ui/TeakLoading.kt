package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 普通页面的加载占位。
 *
 * 按需求，小电视动图只保留在首页/动态页的下拉刷新里（见 TeakUI 的 `TeakTvLoading`）；
 * 其他页面不再显示任何加载图标，所以这里保持空实现。
 * 调用点不用删，布局会自然收起。
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun TeakLoading(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = 0.dp,
    trackColor: Color = Color.Unspecified,
    strokeCap: StrokeCap = StrokeCap.Round,
    size: Dp = 88.dp,
    animated: Boolean = true,
    tint: Color? = null,
) {
}