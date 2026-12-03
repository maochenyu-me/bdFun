package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.common.formatCount

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.teak.common.icons.AppGlyph
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun VideoMetadataAuthor(content: VideoMetadataContent, interaction: com.aritxonly.bdfun.feature.video.application.VideoInteractionState, actions: VideoMetadataActions, appearance: VideoMetadataAppearance, slots: VideoMetadataSlots) {
    val colors = MiuixTheme.colorScheme
    VideoAuthorRow(
        identity = VideoAuthorIdentity(
            content.detail?.ownerName ?: content.video.ownerName,
            content.detail?.ownerFace ?: content.video.ownerFace,
            videoAuthorSummary(content.upFollowers, content.upVideos, content.detail),
            interaction.followed,
        ),
        palette = VideoAuthorPalette(colors.onBackground, colors.onBackgroundVariant,
            colors.surfaceContainerHigh, appearance.accentColor),
        avatar = slots.avatar,
        onOpenSpace = actions.onOpenSpace,
        onFollow = actions.toggleFollow,
    )
}

internal fun videoAuthorSummary(followers: Long, videos: Long, detail: VideoDetail?): String = when {
    followers > 0L || videos > 0L -> "粉丝 ${formatCount(followers)} · 视频 ${formatCount(videos)}"
    else -> detail?.ownerSign.orEmpty().ifBlank { detail?.tname.orEmpty().ifEmpty { "UP 主" } }
}

internal data class VideoAuthorIdentity(val name: String, val face: String, val summary: String, val followed: Boolean)
internal data class VideoAuthorPalette(val text: Color, val secondary: Color, val surface: Color, val accent: Color)

@Composable
internal fun VideoAuthorRow(
    identity: VideoAuthorIdentity,
    palette: VideoAuthorPalette,
    avatar: @Composable (String, Modifier) -> Unit,
    onOpenSpace: () -> Unit,
    onFollow: () -> Unit,
    compact: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // 整块「头像 + 昵称 + 粉丝信息」都是进入 UP 主空间的热区，不再只有头像能点。
        Row(
            modifier = Modifier
                .weight(1f, fill = !compact)
                .clickable(
                    interactionSource = null,
                    indication = null,
                ) {
                    onOpenSpace()
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            avatar(identity.face, Modifier.size(40.dp).clip(CircleShape).background(palette.surface))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f, fill = !compact).offset(y = 1.dp)) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text = identity.name,
                        color = palette.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = if (compact) 1 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = identity.summary,
                    color = palette.secondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.offset(x = 1.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(Capsule())
                .background(if (identity.followed) palette.surface else palette.accent)
                .clickable(interactionSource = null, indication = null) {
                    onFollow()
                }
                .padding(horizontal = 14.dp, vertical = 5.dp),
        ) {
            if (!identity.followed) AppGlyph(MiuixIcons.Add, Color.White, size = 12.dp)
            Text(
                text = if (identity.followed) "已关注" else "关注",
                color = if (identity.followed) palette.secondary else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}
