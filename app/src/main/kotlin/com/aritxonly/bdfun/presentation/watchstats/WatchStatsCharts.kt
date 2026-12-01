// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.watchstats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.domain.watchStatsActivityBuckets
import com.aritxonly.bdfun.core.domain.watchStatsBucketCount
import com.aritxonly.bdfun.core.domain.resolveWatchStatsWindowStart
import com.aritxonly.bdfun.core.model.watchstats.WatchArticleStats
import com.aritxonly.bdfun.core.model.watchstats.WatchStatsWindow
import com.aritxonly.bdfun.core.model.watchstats.WatchVideoStats
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * 阅读与观看双系列活动趋势：纯 Canvas 自绘分组柱状图。
 * 图形结构复刻 BiliPai PersonalRecapActivityChart（76dp 高、三条网格线、
 * 每槽两柱各占 30% 宽），配色换成本项目 Miuix 色板：阅读用主题色、观看用 secondary。
 */
@Composable
internal fun WatchStatsActivityChart(
    window: WatchStatsWindow,
    article: WatchArticleStats,
    video: WatchVideoStats?,
    modifier: Modifier = Modifier,
) {
    val nowMs = remember(window, article, video) { System.currentTimeMillis() }
    val startMs = resolveWatchStatsWindowStart(nowMs, window)
    val bucketCount = watchStatsBucketCount(window)
    val reads = remember(article, startMs, bucketCount) {
        watchStatsActivityBuckets(article.readTimestampsMs, startMs, bucketCount)
    }
    val watches = remember(video, startMs, bucketCount) {
        watchStatsActivityBuckets(video?.watchTimestampsMs.orEmpty(), startMs, bucketCount)
    }
    val maxCount = maxOf(reads.maxOrNull() ?: 0, watches.maxOrNull() ?: 0, 1)
    val colors = MiuixTheme.colorScheme
    val readColor = colors.primary
    val watchColor = colors.secondary
    val gridColor = colors.outline.copy(alpha = 0.4f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("阅读与观看趋势", fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("● 专栏 ${article.readCount} 篇", color = readColor, fontSize = 12.sp)
            Text(
                if (video != null) "● 视频 ${video.videoCount} 个" else "观看记录暂不可用",
                color = watchColor, fontSize = 12.sp,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .semantics {
                    contentDescription = "${window.label}活动趋势，专栏 ${article.readCount} 篇，" +
                        if (video != null) "观看 ${video.videoCount} 个视频，最高每时段 $maxCount 条"
                        else "观看记录暂不可用"
                },
        ) {
            val plotHeight = size.height - 2.dp.toPx()
            repeat(3) { line ->
                val y = plotHeight * line / 2f
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            val slot = size.width / bucketCount
            val barWidth = slot * 0.3f
            for (index in 0 until bucketCount) {
                listOf(reads[index] to readColor, watches[index] to watchColor).forEachIndexed { series, (count, color) ->
                    if (count > 0) {
                        val height = plotHeight * count / maxCount
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(slot * index + slot * 0.15f + series * slot * 0.4f, plotHeight - height),
                            size = Size(barWidth, height),
                            cornerRadius = CornerRadius(minOf(2.dp.toPx(), barWidth / 2f, height / 2f)),
                        )
                    }
                }
            }
        }
        val dateFormat = remember { DateTimeFormatter.ofPattern("M/d HH:mm").withZone(ZoneId.systemDefault()) }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                if (window == WatchStatsWindow.TODAY) "0 时" else dateFormat.format(Instant.ofEpochMilli(startMs)),
                fontSize = 11.sp, color = colors.onSurfaceVariantSummary,
            )
            Text(
                if (window == WatchStatsWindow.TODAY) "24 时" else dateFormat.format(Instant.ofEpochMilli(nowMs)),
                fontSize = 11.sp, color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

/** 完播率：6dp 圆角轨道 + 主色填充 + 百分比，与 BiliPai 同结构。 */
@Composable
internal fun WatchStatsProgress(
    label: String,
    detail: String,
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val progress = fraction.coerceIn(0f, 1f)
    val colors = MiuixTheme.colorScheme
    val fillColor = colors.primary
    val trackColor = colors.surfaceContainerHighest
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, modifier = Modifier.weight(1f), fontSize = 13.sp, color = colors.onSurface)
            Text("${(progress * 100).roundToInt()}%", fontSize = 13.sp, color = fillColor)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                },
        ) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(trackColor, cornerRadius = radius)
            if (progress > 0f) {
                drawRoundRect(fillColor, size = Size(size.width * progress, size.height), cornerRadius = radius)
            }
        }
        Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
    }
}
