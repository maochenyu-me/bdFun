// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.article

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.theme.LocalTeakContentColors
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 首屏骨架：纯灰块，无扫光动画；加载完成直接替换。 */
@Composable
internal fun ArticleSkeleton() {
    val placeholder = MiuixTheme.colorScheme.surfaceContainerHigh
    Column(Modifier.fillMaxSize().background(LocalTeakContentColors.current.background).padding(16.dp)) {
        SkeletonBar(28.dp, placeholder)
        Spacer(Modifier.height(16.dp))
        SkeletonBar(16.dp, placeholder)
        Spacer(Modifier.height(8.dp))
        repeat(6) {
            SkeletonBar(14.dp, placeholder)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SkeletonBar(height: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(6.dp)).background(color),
    )
}

@Composable
internal fun ArticleError(message: String, onRetry: () -> Unit, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(LocalTeakContentColors.current.background)) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = MiuixTheme.colorScheme.onBackground, fontSize = 15.sp)
            Spacer(Modifier.height(12.dp))
            Text("重试", color = MiuixTheme.colorScheme.primary, fontSize = 14.sp,
                modifier = Modifier.tapNoRipple(onRetry))
            Spacer(Modifier.height(12.dp))
            Text("返回", color = MiuixTheme.colorScheme.onBackgroundVariant, fontSize = 14.sp,
                modifier = Modifier.tapNoRipple(onBack))
        }
    }
}