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
import com.aritxonly.bdfun.core.domain.VideoCardBadge
import com.aritxonly.bdfun.core.domain.VideoCardLabel
import com.aritxonly.bdfun.core.domain.videoCardLabels
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.bdfun.presentation.video.card.rememberSponsorFeedBadge
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 视频卡右上角的小胶囊：充电专属（黄）、合作（蓝）与合集（主题色）。 */
// [本地修改] 新增合作角标与设置开关控制，上游合并冲突时保留本段。
@Composable
internal fun BoxScope.FeedVideoBadges(
    isCollection: Boolean, isCharge: Boolean, video: VideoItem? = null,
    archiveBadgeText: String = "",
) {
    val settings = LocalSettingsBindings.current
    // [本地新增] 恰饭角标：动态页在页面根部提供了查询入口，只有开关开启时才查。
    val sponsor = rememberSponsorFeedBadge(video?.bvid.orEmpty(), settings.showVideoSponsorLabel)
    // [本地新增] 动态 archive 角标原文：服务端给「合作视频」时原样显示（对齐 BiliPai）。
    // 过滤空白与默认文案「投稿视频」，避免给普通视频挂一个无意义角标。
    val effectiveBadgeText = archiveBadgeText.trim()
        .takeIf { it.isNotBlank() && it != "投稿视频" }.orEmpty()
    // [本地新增] 充电/合作按各自开关显示，关闭时与未加此功能时一致。
    val semantic = if (video != null) {
        videoCardLabels(
            isCharge = video.isCharge || isCharge,
            isCooperation = video.isCooperation || effectiveBadgeText.contains("合作"),
            showCharge = settings.showVideoChargeLabel,
            showCooperation = settings.showVideoCooperationLabel,
            isSponsor = sponsor == true,
            showSponsor = settings.showVideoSponsorLabel,
            cooperationText = effectiveBadgeText,
        )
    } else {
        videoCardLabels(
            isCharge = isCharge, isCooperation = false,
            showCharge = settings.showVideoChargeLabel, showCooperation = false,
        )
    }
    if (!isCollection && semantic.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 8.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        semantic.forEach { badge ->
            FeedBadge(
                text = badge.text,
                background = when (badge.kind) {
                    VideoCardLabel.Charge -> FeedChargeBadgeYellow
                    VideoCardLabel.Cooperation -> Color(0xFF2196F3).copy(alpha = 0.92f)
                    VideoCardLabel.Sponsor -> Color(0xFFFF7043).copy(alpha = 0.92f)
                },
                content = when (badge.kind) {
                    VideoCardLabel.Charge -> Color(0xFF3D2E00)
                    VideoCardLabel.Cooperation -> Color.White
                    VideoCardLabel.Sponsor -> Color.White
                },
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
