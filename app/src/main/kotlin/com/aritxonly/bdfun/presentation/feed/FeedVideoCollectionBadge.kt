package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.domain.VideoCardLabel
import com.aritxonly.bdfun.core.domain.archiveCardBadge
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.bdfun.presentation.video.card.rememberSponsorFeedBadge
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 视频卡右上角的小胶囊：服务端角标（合作视频/直播回放/充电专属…）、恰饭与合集。 */
// [本地修改] 动态卡角标改为全量透传服务端 badge.text（对齐 BiliPai）；上游合并冲突时保留本段。
@Composable
internal fun BoxScope.FeedVideoBadges(
    isCollection: Boolean, isCharge: Boolean, video: VideoItem? = null,
    archiveBadgeText: String = "",
) {
    val settings = LocalSettingsBindings.current
    // [本地新增] 恰饭角标：动态页在页面根部提供了查询入口，只有开关开启时才查。
    val sponsor = rememberSponsorFeedBadge(video?.bvid.orEmpty(), settings.showVideoSponsorLabel)
    // [本地新增] 动态 archive 角标：服务端 badge.text 全量透传（合作视频/直播回放/付费…），
    // 缺失时充电兜底为「充电专属」，完全对齐 BiliPai resolveDynamicArchiveBadgeLabel。
    val archive = archiveCardBadge(
        badgeText = archiveBadgeText,
        isCharge = video?.isCharge ?: isCharge,
        showServerBadge = settings.showVideoCooperationLabel,
        showCharge = settings.showVideoChargeLabel,
    )
    if (!isCollection && archive == null && sponsor != true) return
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 8.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        archive?.let { badge ->
            FeedBadge(
                text = badge.text,
                background = if (badge.isCharge) FeedChargeBadgeYellow else Color(0xFF2196F3).copy(alpha = 0.92f),
                content = if (badge.isCharge) Color(0xFF3D2E00) else Color.White,
            )
        }
        if (sponsor == true && settings.showVideoSponsorLabel) {
            FeedBadge(
                text = VideoCardLabel.Sponsor.text,
                background = Color(0xFFFF7043).copy(alpha = 0.92f),
                content = Color.White,
            )
        }
        if (isCollection) {
            FeedBadge(
                text = "合集",
                background = colors.primary.copy(alpha = 0.92f),
                content = Color.White,
            )
        }
    }
}

@Composable
private fun FeedBadge(text: String, background: Color, content: Color) {
    Box(
        modifier = Modifier
            .clip(Capsule())
            .background(background)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = content,
            fontSize = 9.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

/** 充电专属的黄色底：和合集一样带一点透明，压在封面上不突兀。 */
private val FeedChargeBadgeYellow = Color(0xFFFFC107).copy(alpha = 0.92f)
