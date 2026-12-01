// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.domain.VideoCardBadge
import com.aritxonly.bdfun.core.domain.VideoCardLabel
import com.aritxonly.bdfun.core.domain.videoCardLabels
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.bdfun.presentation.video.card.rememberSponsorFeedBadge
import com.kyant.shapes.Capsule

/**
 * 视频封面右上角的多标签角标（充电专属 / 合作 / 恰饭）。
 *
 * [本地新增] 二次开发新增，替代单标签的 [VideoChargeBadge]；
 * 三个开关关闭时对应标签不出现，与未加这个功能时的路径一致。
 * 恰饭只在首页/动态/搜索页查询（见 rememberSponsorFeedBadge 的页面白名单）。
 */
@Composable
internal fun BoxScope.VideoCoverBadges(video: VideoItem) {
    val settings = LocalSettingsBindings.current
    val sponsor = rememberSponsorFeedBadge(video.bvid, settings.showVideoSponsorLabel)
    val labels = videoCardLabels(
        isCharge = video.isCharge,
        isCooperation = video.isCooperation,
        showCharge = settings.showVideoChargeLabel,
        showCooperation = settings.showVideoCooperationLabel,
        isSponsor = sponsor == true,
        showSponsor = settings.showVideoSponsorLabel,
        isPaid = video.isPaid,
        isInteractive = video.isInteractive,
        isVertical = video.isVertical,
        showExtraStatus = settings.showVideoExtraStatus,
    )
    if (labels.isEmpty()) return
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 6.dp, end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEach { Badge(it) }
    }
}

@Composable
private fun Badge(badge: VideoCardBadge) {
    val (background, content) = when (badge.kind) {
        VideoCardLabel.Charge -> ChargeBadgeYellow to Color(0xFF3D2E00)
        VideoCardLabel.Paid -> Color(0xFFE91E63).copy(alpha = 0.92f) to Color.White
        VideoCardLabel.Cooperation -> Color(0xFF2196F3).copy(alpha = 0.92f) to Color.White
        VideoCardLabel.Interactive -> Color(0xFF9C27B0).copy(alpha = 0.92f) to Color.White
        VideoCardLabel.Vertical -> Color(0xFF607D8B).copy(alpha = 0.92f) to Color.White
        VideoCardLabel.Sponsor -> Color(0xFFFF7043).copy(alpha = 0.92f) to Color.White
    }
    Box(
        modifier = Modifier
            .clip(Capsule())
            .background(background)
            .padding(horizontal = 6.dp, vertical = 1.5.dp),
    ) {
        Text(text = badge.text, color = content, fontSize = 9.sp, lineHeight = 10.sp)
    }
}