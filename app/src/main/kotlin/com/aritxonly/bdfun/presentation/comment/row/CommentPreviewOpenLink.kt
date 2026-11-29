package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.icons.AppGlyph
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CommentPreviewLinks(replyCount: Int, actions: CommentPreviewActions, expandedProgress: () -> Float) {
    val tint = MiuixTheme.colorScheme.onBackgroundVariant
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.commentPreviewLink(actions.onOpen), verticalAlignment = Alignment.CenterVertically) {
            Text("共 $replyCount 条回复", color = tint, fontSize = 12.sp)
            Spacer(Modifier.width(2.dp))
            AppGlyph(MiuixIcons.Basic.ArrowRight, size = 11.dp, tint = tint)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.commentPreviewLink(actions.onToggleReplies), verticalAlignment = Alignment.CenterVertically) {
            Text(if (actions.repliesCollapsed) "展开" else "收起", color = tint, fontSize = 11.sp)
            Spacer(Modifier.width(2.dp))
            AppGlyph(
                MiuixIcons.Basic.ArrowRight,
                size = 10.dp,
                tint = tint,
                modifier = Modifier.graphicsLayer { rotationZ = 90f + 180f * expandedProgress() },
            )
        }
    }
}

private fun Modifier.commentPreviewLink(onClick: () -> Unit): Modifier =
    clip(RoundedCornerShape(8.dp))
        .clickable(interactionSource = null, indication = null, onClick = onClick)
        .padding(vertical = 3.dp)
