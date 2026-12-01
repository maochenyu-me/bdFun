// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.watchstats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.watchstats.WatchMemoryPick
import com.aritxonly.bdfun.core.model.watchstats.WatchUpStats
import com.aritxonly.bdfun.ui.rememberImageRequest
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 统计页统一卡片容器：与更新页同一个 surfaceContainer + 20dp 圆角的配方。 */
@Composable
internal fun WatchStatsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** 概览卡双列之一：图标 + 大字计数 + 一行灰色补充说明。 */
@Composable
internal fun androidx.compose.foundation.layout.RowScope.WatchStatsCountCell(
    icon: Int,
    title: String,
    detail: String,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppGlyph(icon = icon, tint = colors.primary, size = 24.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail.isNotBlank()) {
                Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariantSummary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** 「最近爱看的 UP 主」横向头像行。 */
@Composable
internal fun WatchStatsUpRow(ups: List<WatchUpStats>, onUpClick: (Long) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        ups.take(10).forEach { up ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .width(60.dp)
                    .clickable { onUpClick(up.mid) },
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (up.face.isNotBlank()) {
                        AsyncImage(
                            model = rememberImageRequest(up.face, size = 160),
                            contentDescription = up.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(up.name.take(1), fontSize = 16.sp, color = colors.onSurfaceVariantSummary)
                    }
                }
                Text(
                    text = up.name,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 「往日拾遗」卡片：封面 + 徽章行 + 标题 + UP 名，点击播放。 */
@Composable
internal fun WatchStatsMemoryCard(pick: WatchMemoryPick, onPlay: (WatchMemoryPick) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .clickable { onPlay(pick) }
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (pick.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = rememberImageRequest(pick.coverUrl, size = 320),
                    contentDescription = pick.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 86.dp, height = 54.dp)
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceContainerHigh),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    AppGlyph(icon = LucideIcons.Sparkles, tint = colors.primary, size = 14.dp)
                    Text(
                        text = "${pick.badgeText} · ${pick.subtitle}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = pick.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pick.upName.isNotBlank()) {
                    Text(
                        text = "UP ${pick.upName}",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * 历史页列表顶部的统计入口横幅：图表图标 + 标题 + 副标题 + 右箭头。
 * 布局复刻 BiliPai HistoryRecapEntryBanner，配色与图标换成本项目体系。
 */
@Composable
fun WatchStatsEntryBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppGlyph(icon = LucideIcons.ChartColumn, tint = colors.primary, size = 20.dp, contentDescription = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "观看与阅读统计",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = "查看观看时长、常看 UP 主、趋势图与往日拾遗",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = MiuixIcons.ChevronForward,
            contentDescription = null,
            tint = colors.onSurfaceVariantSummary.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp),
        )
    }
}
