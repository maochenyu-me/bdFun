package com.aritxonly.bdfun.ui

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.blur.Backdrop

/** 跨 Popup 的采样层不会随主窗口内容自动失效，在绘制时订阅滚动和显隐动画。 */
internal class SearchLiveBackdrop(
    private val source: Backdrop,
    private val tabsAway: State<Float>,
    private val pager: PagerState,
    private val lists: List<LazyGridState>,
) : Backdrop by source {
    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float,
    ) {
        tabsAway.value
        pager.currentPageOffsetFraction
        lists.forEach { it.firstVisibleItemIndex; it.firstVisibleItemScrollOffset }
        with(source) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
    }
}
