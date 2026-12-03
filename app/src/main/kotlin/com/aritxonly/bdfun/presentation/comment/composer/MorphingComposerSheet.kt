package com.aritxonly.bdfun.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.aritxonly.teak.common.chrome.TeakComposerBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** 评论与私信共用固定父布局，避免切换形态时重建输入框。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MorphingComposerSheet(
    expanded: Boolean, showEmoji: Boolean, bottomRaise: Dp, modifier: Modifier = Modifier,
    field: @Composable (Boolean) -> Unit,
    collapsedAction: @Composable () -> Unit,
    toolbar: @Composable () -> Unit,
    onPickEmoji: (String) -> Unit,
    status: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val ime = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeTarget = with(density) { WindowInsets.imeAnimationTarget.getBottom(density).toDp() }
    var keyboardHeight by remember { mutableStateOf(260.dp) }
    var keepKeyboardSpace by remember { mutableStateOf(false) }
    SideEffect {
        if (!showEmoji && imeTarget > nav + 40.dp) keyboardHeight = imeTarget
    }
    LaunchedEffect(expanded, showEmoji) {
        if (expanded && showEmoji) {
            keepKeyboardSpace = true
        } else {
            if (expanded && keepKeyboardSpace) delay(550)
            keepKeyboardSpace = false
        }
    }
    val bottom = when {
        showEmoji -> nav
        expanded && keepKeyboardSpace -> maxOf(ime, keyboardHeight)
        ime > nav -> ime
        else -> nav + bottomRaise
    }
    val horizontal = animateDpAsState(if (expanded) 6.dp else 12.dp, tween(260), label = "composerInset")
    val vertical = 8.dp
    val progress by animateFloatAsState(if (expanded) 1f else 0f, tween(260), label = "composerBackground")
    val colors = MiuixTheme.colorScheme
    Box(modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().graphicsLayer { alpha = 1f - progress }) { TeakComposerBackground() }
        Box(
            Modifier.matchParentSize().drawBehind {
                // 与 background(color.copy(alpha = progress), shape) 的绘制结果一致，
                // 但 alpha 在 draw 阶段读取，展开动画不再逐帧重组整块面板。
                val shape = TopContinuousCornerShape(22.dp)
                drawOutline(shape.createOutline(size, layoutDirection, this), colors.background.copy(alpha = progress))
            },
        )
        Column(Modifier.fillMaxWidth().then(if (expanded) Modifier.clickable(interactionSource = null, indication = null) {} else Modifier).padding(bottom = bottom)) {
            Column(Modifier.fillMaxWidth().composerHorizontalPadding(horizontal).padding(vertical = vertical)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { field(expanded) }
                    AnimatedVisibility(
                        visible = !expanded,
                        modifier = Modifier.composerSlot(horizontal = true) { 1f - progress },
                        enter = fadeIn(tween(260)),
                        exit = fadeOut(tween(260)),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(8.dp))
                            collapsedAction()
                        }
                    }
                }
                AnimatedVisibility(
                    visible = expanded,
                    modifier = Modifier.composerSlot(horizontal = false) { progress },
                    enter = fadeIn(tween(260)),
                    exit = fadeOut(tween(260)),
                ) {
                    toolbar()
                }
                status()
            }
            if (expanded && showEmoji) {
                InlineCommentEmoji(onPickEmoji, Modifier.height((maxOf(keyboardHeight, ime) - nav).coerceAtLeast(160.dp)))
            }
        }
    }
}

/** 内容照原尺寸测量，只有给它预留的空间变化，展开和收回时都不会切到文字或图标。 */
private fun Modifier.composerSlot(horizontal: Boolean, progress: () -> Float): Modifier = layout { measurable, constraints ->
    val child = measurable.measure(constraints)
    val fraction = progress().coerceIn(0f, 1f)
    val width = if (horizontal) (child.width * fraction).roundToInt() else child.width
    val height = if (horizontal) child.height else (child.height * fraction).roundToInt()
    layout(width, height) { child.placeRelative(width - child.width, 0) }
}

/** 与 padding(horizontal = 动画值) 同语义，只在测量阶段读值，展开时不再逐帧重组。 */
private fun Modifier.composerHorizontalPadding(inset: androidx.compose.runtime.State<Dp>): Modifier = layout { measurable, constraints ->
    val px = inset.value.roundToPx()
    val child = measurable.measure(constraints.offset(-px * 2, 0))
    layout(child.width + px * 2, child.height) { child.placeRelative(px, 0) }
}
