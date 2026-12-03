package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.application.emojiCells
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun InlineCommentEmoji(onPick: (String) -> Unit, modifier: Modifier = Modifier,
    backgroundColor: androidx.compose.ui.graphics.Color = MiuixTheme.colorScheme.background, topFade: Boolean = false) {
    val dependencies = LocalRichTextDependencies.current
    val scope = rememberCoroutineScope()
    val controller = remember(dependencies, scope) { dependencies.createEmojiPanel(scope) }
    val emotes by controller.state.collectAsState()
    DisposableEffect(controller) { onDispose { controller.close() } }
    LaunchedEffect(controller) { controller.load() }
    val packages = remember(emotes) { emotes.groupBy { it.packageId } }
    var selected by remember { mutableIntStateOf(0) }
    val selectedId = selected.takeIf { it in packages } ?: packages.keys.firstOrNull()
    val items = packages[selectedId].orEmpty()
    Column(modifier.fillMaxWidth().background(backgroundColor)) {
        if (packages.isNotEmpty()) {
            if (topFade) {
                MiuixTheme(colors = com.aritxonly.bdfun.hyperLightColors()) {
                    EmojiPackageTabs(packages, selectedId, chipBackground = Color(0xFFF0F0F0)) { selected = it }
                }
            } else {
                EmojiPackageTabs(packages, selectedId) { selected = it }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val gap = 6.dp
            val columns = (((maxWidth - 20.dp) + gap) / (34.dp + gap)).toInt().coerceIn(2, 10)
            val cell = ((maxWidth - 20.dp) - gap * (columns - 1)) / columns
            val layout = EmojiGridLayout(10.dp, 8.dp, gap, columns, cell, maxHeight,
                remember(items) { emojiCells(items) }, if (items.firstOrNull()?.size == 2) 48.dp else 40.dp,
                if (items.firstOrNull()?.size == 2) 36.dp else 28.dp)
            EmojiGridContent(layout, onPick)
            if (topFade) EmojiGridTopFade(backgroundColor)
        }
    }
}
