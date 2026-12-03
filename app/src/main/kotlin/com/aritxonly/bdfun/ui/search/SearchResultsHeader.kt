package com.aritxonly.bdfun.ui

import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.domain.SearchFilterState
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.material.LocalTeakBackdrop
import com.aritxonly.teak.common.material.TeakGlassIconButton
import com.aritxonly.teak.common.navigation.TeakMorphMenuAnchor
import com.aritxonly.teak.common.navigation.TeakPagerTabs
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.*
import top.yukonga.miuix.kmp.icon.extended.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ResultsTabHeader(
    tab: Int,
    onTabChange: (Int) -> Unit,
    position: androidx.compose.runtime.State<Float>,
    filterMenu: SearchFilterMenuController,
    filters: SearchFilterState,
    onFiltersChange: (SearchFilterState) -> Unit,
    onApplyFilters: (SearchFilterState) -> Unit,
    modifier: Modifier = Modifier,
    // [本地修改] 是否追加「专栏」页；默认 false 保持原四页。上游合并时保留。
    includeArticles: Boolean = false,
) {
    val options = if (includeArticles) {
        listOf("视频", "番剧", "影视", "用户", "专栏")
    } else {
        listOf("视频", "番剧", "影视", "用户")
    }
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier.height(42.dp),
    ) {
        // [本地修改] 5 个 tab 时按可用宽度收窄 itemWidth，并给右侧筛选按钮留出 52dp，
        // 避免「专栏」被漏斗按钮盖住；4 个 tab 时保持原 58dp。上游合并时保留。
        val itemWidth = if (includeArticles) {
            val reserved = 52.dp
            val perItem = (maxWidth - reserved) / options.size
            perItem.coerceIn(46.dp, 58.dp)
        } else {
            58.dp
        }
        TeakPagerTabs(
            options = options,
            selected = tab,
            onSelect = onTabChange,
            itemWidth = itemWidth,
            position = position,
            modifier = Modifier.align(if (wide) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(start = if (wide) 0.dp else 12.dp)
                .padding(end = if (wide) 64.dp else 52.dp),
        )
        // 漏斗：和收藏页同款的玻璃形变菜单，从按钮自身矩形长成筛选面板。
        TeakMorphMenuAnchor(
            state = filterMenu.state,
            // 顶栏清空按钮的右边距也是 12dp，这里正好对齐。
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            onClick = filterMenu::requestOpen,
            // 打开交给外部状态 effect：宿主窗口要先组合好，形变起点才有效。
            autoOpen = false,
        ) { onClick ->
            TeakGlassIconButton(
                onClick = onClick,
                size = TeakChromeDefaults.TopBarButtonSize,
                backdrop = LocalTeakBackdrop.current,
            ) {
                FunnelGlyph()
            }
        }
    }
}

@Composable
internal fun FunnelGlyph() {
    AppGlyph(MiuixIcons.Filter, MiuixTheme.colorScheme.onBackgroundVariant, size = TeakChromeDefaults.TopBarIconSize)
}
