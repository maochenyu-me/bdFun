// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.domain.validSubmissionSegment
import com.aritxonly.bdfun.core.model.video.SponsorSubmissionSegment
import com.aritxonly.teak.common.modal.TeakActionSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val categories = listOf("sponsor", "selfpromo", "exclusive_access", "interaction", "poi_highlight", "intro", "outro", "preview", "padding", "filler", "music_offtopic", "jumpscare")
private val categoryLabels = mapOf("sponsor" to "赞助/恰饭", "selfpromo" to "自我推广", "exclusive_access" to "独家/抢先体验", "interaction" to "互动提醒", "poi_highlight" to "精彩时刻", "intro" to "开场", "outro" to "片尾", "preview" to "预告/回顾", "padding" to "填充", "filler" to "离题", "music_offtopic" to "非音乐部分", "jumpscare" to "惊吓")
private val actions = mapOf("sponsor" to listOf("skip", "mute", "full"), "selfpromo" to listOf("skip", "mute", "full"), "exclusive_access" to listOf("full"), "interaction" to listOf("skip", "mute"), "poi_highlight" to listOf("poi"), "intro" to listOf("skip", "mute"), "outro" to listOf("skip", "mute"), "preview" to listOf("skip", "mute"), "padding" to listOf("skip"), "filler" to listOf("skip", "mute"), "music_offtopic" to listOf("skip"), "jumpscare" to listOf("mute"))
private val actionLabels = mapOf("skip" to "跳过", "mute" to "静音", "full" to "整段视频", "poi" to "精彩时刻")

@Composable
fun SponsorSubmitSheet(
    visible: Boolean, durationSeconds: Double, positionMs: Long, submitMessage: String?,
    onDismiss: () -> Unit, onSubmit: (List<SponsorSubmissionSegment>) -> Unit,
) {
    val segments = remember { mutableStateListOf<SponsorSubmissionSegment>() }
    var editing by remember { mutableStateOf<TimeEdit?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    TeakActionSheet(visible = visible, onDismiss = onDismiss, title = "提交片段") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionSheetRow("添加片段") {
                    val end = currentSeconds(positionMs, durationSeconds)
                    segments.add(SponsorSubmissionSegment(0.0, end, "sponsor", "skip"))
                    error = null
                }
                ActionSheetRow("清空") { segments.clear(); error = null }
            }
            submitMessage?.let { Text(it) }
            error?.let { Text(it, color = MiuixTheme.colorScheme.error) }
            if (segments.isEmpty()) Text("添加片段后选择类别、动作和时间点")
            // 不能用 LazyColumn：TeakActionSheet 内容本身已是滚动容器，
            // 嵌套懒列表会拿到无限高约束直接崩（InlinePlayerMoreSheet 已有同款注释）。
            segments.forEachIndexed { index, item ->
                SponsorSubmitSegmentRow(item, durationSeconds, positionMs,
                    onChange = { segments[index] = it; error = null },
                    onEditTime = { start -> editing = TimeEdit(index, start, if (start) item.startSeconds else item.endSeconds) },
                    onRemove = { segments.removeAt(index); error = null })
            }
            ActionSheetRow("提交 ${segments.size} 个片段") {
                val invalid = segments.firstOrNull { !validSubmissionSegment(it, durationSeconds) }
                if (segments.isEmpty()) error = "请先添加至少一个片段"
                else if (invalid != null) error = "请检查片段时间范围、类别及动作是否匹配"
                else onSubmit(segments.toList())
            }
        }
    }
    editing?.let { target ->
        TimeEditorDialog(target, durationSeconds, onDismiss = { editing = null }) { seconds ->
            val current = segments[target.index]
            segments[target.index] = when {
                current.actionType == "full" -> current.copy(startSeconds = 0.0, endSeconds = durationSeconds)
                current.actionType == "poi" -> current.copy(startSeconds = seconds, endSeconds = seconds)
                target.start -> current.copy(startSeconds = seconds)
                else -> current.copy(endSeconds = seconds)
            }
            editing = null
        }
    }
}

private data class TimeEdit(val index: Int, val start: Boolean, val initialSeconds: Double)

@Composable
private fun SponsorSubmitSegmentRow(
    item: SponsorSubmissionSegment, durationSeconds: Double, positionMs: Long,
    onChange: (SponsorSubmissionSegment) -> Unit, onEditTime: (Boolean) -> Unit, onRemove: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("${categoryLabels[item.category]} · ${actionLabels[item.actionType]}")
        // FlowRow：一排放不下时换行，窄屏不会再把「移除/当前点」这类按钮挤出可视区。
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ActionSheetRow("类别") {
                val next = categories[(categories.indexOf(item.category) + 1).mod(categories.size)]
                onChange(item.copy(category = next, actionType = actions.getValue(next).first()))
            }
            ActionSheetRow("动作") {
                val options = actions.getValue(item.category)
                onChange(item.copy(actionType = options[(options.indexOf(item.actionType) + 1).mod(options.size)]).normalized(durationSeconds))
            }
            ActionSheetRow("开始 ${formatTime(item.startSeconds)}") { onEditTime(true) }
            ActionSheetRow("结束 ${formatTime(item.endSeconds)}") { onEditTime(false) }
            ActionSheetRow("当前点") {
                val now = currentSeconds(positionMs, durationSeconds)
                onChange(if (item.actionType == "poi") item.copy(startSeconds = now, endSeconds = now) else item.copy(endSeconds = now))
            }
            ActionSheetRow("移除") { onRemove() }
        }
    }
}

@Composable
private fun TimeEditorDialog(target: TimeEdit, durationSeconds: Double, onDismiss: () -> Unit, onApply: (Double) -> Unit) {
    var text by remember(target) { mutableStateOf(formatTime(target.initialSeconds)) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (target.start) "编辑起点" else "编辑终点") },
        text = {
            Column {
                TextField(value = text, onValueChange = { value -> text = value.filter { it.isDigit() || it == ':' || it == '.' } },
                    singleLine = true, placeholder = { Text("时:分:秒") })
                if (error) Text("时间格式或范围不正确", color = MiuixTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = {
            val seconds = parseTime(text)
            if (seconds == null || seconds !in 0.0..durationSeconds) error = true else onApply(seconds)
        }) { Text("确定") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ActionSheetRow(label: String, onClick: () -> Unit) {
    Surface(Modifier.clickable(onClick = onClick), color = MiuixTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp)) {
        Text(label, Modifier.padding(horizontal = 12.dp, vertical = 10.dp), maxLines = 1)
    }
}

private fun SponsorSubmissionSegment.normalized(duration: Double) = when (actionType) {
    "full" -> copy(startSeconds = 0.0, endSeconds = duration)
    "poi" -> copy(endSeconds = startSeconds)
    else -> this
}
private fun currentSeconds(positionMs: Long, duration: Double) = (positionMs.coerceAtLeast(0L) / 1000.0).coerceAtMost(duration)
private fun parseTime(value: String): Double? = runCatching {
    val parts = value.split(':').map(String::toDouble)
    require(parts.isNotEmpty() && parts.size <= 3)
    parts.reversed().mapIndexed { index, part -> part * when (index) { 0 -> 1.0; 1 -> 60.0; else -> 3600.0 } }.sum()
}.getOrNull()
private fun formatTime(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0L)
    return "%02d:%02d:%02d".format(total / 3600, total / 60 % 60, total % 60)
}
