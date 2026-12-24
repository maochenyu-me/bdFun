package com.aritxonly.bdfun.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.BuildConfig
import com.aritxonly.bdfun.core.domain.SettingsBackupMeta
import com.aritxonly.bdfun.feature.settings.application.SettingsBackupPending
import com.aritxonly.bdfun.feature.settings.application.SettingsBackupStateHolder
import com.aritxonly.teakui.modal.AlertDialog
import com.aritxonly.teakui.modal.TextButton
import com.aritxonly.teakui.settings.TeakSettingsActionRow
import com.aritxonly.teakui.settings.TeakSettingsCard
import com.aritxonly.teakui.settings.TeakSettingsPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 二改新增：设置页选项的备份与恢复（JSON 文件，经系统文件选择器读写）。 */
@Composable
internal fun SettingsBackupScreen(backup: SettingsBackupStateHolder) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by backup.state.collectAsState()
    val message = state.message
    LaunchedEffect(message) {
        if (message != null) {
            context.showToast(message)
            backup.clearMessage()
        }
    }
    val export = rememberBackupExportLauncher(backup, scope)
    val import = rememberBackupImportLauncher(backup, scope)
    BackupContent(onExport = export, onImport = import)
    ImportConfirmDialog(state.pending, backup::confirmImport, backup::cancelImport)
}

@Composable
private fun rememberBackupExportLauncher(backup: SettingsBackupStateHolder, scope: CoroutineScope): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val meta = SettingsBackupMeta(
                        BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE,
                        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).format(Date()),
                    )
                    val payload = backup.export(meta)
                    val stream = context.contentResolver.openOutputStream(uri) ?: error("无法写入所选文件")
                    stream.use { it.write(payload.json.toByteArray(Charsets.UTF_8)) }
                    payload.count
                }
            }
            result.onSuccess(backup::reportExported)
                .onFailure { backup.reportError("导出失败：${it.message ?: "无法写入文件"}") }
        }
    }
    return {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.ROOT).format(Date())
        launcher.launch("bdFun-settings-${BuildConfig.VERSION_NAME}-$stamp.json")
    }
}

@Composable
private fun rememberBackupImportLauncher(backup: SettingsBackupStateHolder, scope: CoroutineScope): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("无法读取所选文件")
                    if (bytes.size > 1_048_576) error("备份文件过大")
                    bytes.toString(Charsets.UTF_8)
                }
            }
            result.onSuccess(backup::prepareImport)
                .onFailure { backup.reportError("导入失败：${it.message ?: "无法读取文件"}") }
        }
    }
    return { launcher.launch(arrayOf("application/json", "text/plain", "*/*")) }
}

@Composable
private fun BackupContent(onExport: () -> Unit, onImport: () -> Unit) {
    TeakSettingsPage(title = "备份与恢复") {
        item(key = "settings-backup") {
            TeakSettingsCard(title = "设置备份") {
                TeakSettingsActionRow(title = "导出设置", trailing = "JSON", onClick = onExport)
                TeakSettingsActionRow(title = "导入设置", trailing = "JSON", onClick = onImport)
            }
        }
        item(key = "settings-backup-tip") {
            TeakSettingsCard(title = "说明") {
                Text(
                    "备份包含设置页中可调整的配置选项；不含账号、收藏、播放记录、弹幕面板与首页频道等独立数据。" +
                        "\n导出为 JSON 文件；导入前会校验文件，确认后覆盖当前同名设置并立即生效，未知选项会被忽略。",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}

@Composable
private fun ImportConfirmDialog(pending: SettingsBackupPending?, onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        show = pending != null,
        onDismissRequest = onCancel,
        miuixTitle = "导入设置？",
        miuixSummary = pending?.let {
            buildString {
                append("将覆盖当前 ${it.values.size} 项设置")
                if (it.ignored > 0) append("，忽略 ${it.ignored} 项未知设置")
                append("。")
            }
        }.orEmpty(),
        confirmButton = { TextButton(onClick = onConfirm, miuixText = "导入") { Text("导入") } },
        dismissButton = { TextButton(onClick = onCancel, miuixText = "取消") { Text("取消") } },
    )
}
