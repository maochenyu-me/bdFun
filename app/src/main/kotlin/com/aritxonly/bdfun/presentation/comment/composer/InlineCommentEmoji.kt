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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.application.emojiCells
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun InlineCommentEmoji(onPick: (String) -> Unit, modifier: Modifier = Modifier) {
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
    val colors = MiuixTheme.colorScheme
    Column(modifier.fillMaxWidth().background(colors.background)) {
        if (packages.isNotEmpty()) {
            com.aritxonly.teak.common.navigation.TeakSlidingChipRow(
                chips = packages.keys.mapIndexed { index, id ->
                    com.aritxonly.teak.common.navigation.TeakChip(id, packages.getValue(id).first().packageName.ifBlank { "表情 ${index + 1}" })
                },
                selectedKey = selectedId ?: 0,
                onSelect = { selected = it.key as Int },
                modifier = Modifier.padding(start = 10.dp),
                verticalPadding = 4.dp,
            )
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val gap = 6.dp
            val columns = (((maxWidth - 20.dp) + gap) / (34.dp + gap)).toInt().coerceIn(2, 10)
            val cell = ((maxWidth - 20.dp) - gap * (columns - 1)) / columns
            val layout = EmojiGridLayout(10.dp, 8.dp, gap, columns, cell, maxHeight,
                remember(items) { emojiCells(items) }, if (items.firstOrNull()?.size == 2) 48.dp else 40.dp,
                if (items.firstOrNull()?.size == 2) 36.dp else 28.dp)
            EmojiGridContent(layout, onPick)
        }
    }
}
