// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.home.presentation

import androidx.compose.ui.unit.Dp

/**
 * 首页网格的窗口几何。
 *
 * 单独打包的原因：合并上游「大卡自动播放」后，`HomeVideoGrid` /
 * `HomeGridWithLocals` 的入参同时带轮播与大卡两套开关，逐个平铺会超过
 * 12 参数的审计门槛。这两个值永远一起出现（都来自同一次 BoxWithConstraints 测量），
 * 打包不改变任何调用时机。
 */
internal data class HomeGridGeometry(
    val width: Dp,
    val height: Dp,
    val statusBarTop: Dp,
)