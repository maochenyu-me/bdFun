package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.comment.CommentItem
import com.aritxonly.teak.common.icons.AppGlyph
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.*
import top.yukonga.miuix.kmp.icon.extended.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CommentPreviewOpenLink(item: CommentItem, onOpen: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(interactionSource = null, indication = null, onClick = onOpen)
            .padding(top = 5.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "共 ${item.replyCount}条回复",
            color = colors.onBackgroundVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
        )
        Spacer(Modifier.width(2.dp))
        AppGlyph(MiuixIcons.Basic.ArrowRight, size = 11.dp, tint = colors.onBackgroundVariant)
    }
}

/** 折叠态：只留一行「共 N 条回复」，点一下就地展开，不弹楼中楼。 */
@Composable
internal fun CommentPreviewCollapsedRow(item: CommentItem, onExpand: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            // 最内层消费点击：外层整行是「回复」，不能让它把展开吃掉。
            .clickable(interactionSource = null, indication = null, onClick = onExpand)
            .padding(top = 5.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "共 ${item.replyCount} 条回复",
            color = colors.onBackgroundVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
        )
        Spacer(Modifier.width(2.dp))
        AppGlyph(
            MiuixIcons.Basic.ArrowRight,
            size = 11.dp,
            tint = colors.onBackgroundVariant,
            modifier = Modifier.rotate(90f),
        )
    }
}

/** 展开态末尾的「收起」：只收回复预览，不动主评论，也不会误开楼中楼。 */
@Composable
internal fun CommentPreviewCollapseLink(onCollapse: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(interactionSource = null, indication = null, onClick = onCollapse)
            .padding(top = 4.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "收起",
            color = colors.onBackgroundVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal,
        )
        Spacer(Modifier.width(2.dp))
        AppGlyph(
            MiuixIcons.Basic.ArrowRight,
            size = 10.dp,
            tint = colors.onBackgroundVariant,
            modifier = Modifier.rotate(-90f),
        )
    }
}
