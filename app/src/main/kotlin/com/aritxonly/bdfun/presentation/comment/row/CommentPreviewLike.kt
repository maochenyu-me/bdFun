package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.icons.AppGlyph
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CommentPreviewLike(liked: Boolean, likeCount: Int, onLike: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val tint = if (liked) colors.primary else colors.onBackgroundVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = null,
                indication = null,
            ) { onLike() },
    ) {
        Spacer(Modifier.width(2.dp))
        AppGlyph(
            MiuixReactionIcons.like(liked),
            tint = tint,
            size = 12.dp,
            contentDescription = if (liked) "取消点赞" else "点赞",
        )
        if (likeCount > 0) {
            Spacer(Modifier.width(2.dp))
            Text(
                text = formatCount(likeCount.toLong()),
                color = tint,
                fontSize = 10.sp,
                maxLines = 1,
                modifier = Modifier.offset(y = (-2).dp),
            )
        }
    }
}
