// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

/**
 * 音乐页背景：封面主色的三段渐变。
 *
 * 不用「封面模糊大图」：模糊需要对整张图每帧采样，和项目里浮层玻璃的坑同源，
 * 这里只要一个稳定、低成本的底。
 */
@Composable
fun MusicBackground(palette: MusicPalette, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(palette.bottom)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(palette.top),
                        0.55f to Color(palette.middle),
                        1f to Color(palette.bottom),
                    ),
                ),
        )
    }
}