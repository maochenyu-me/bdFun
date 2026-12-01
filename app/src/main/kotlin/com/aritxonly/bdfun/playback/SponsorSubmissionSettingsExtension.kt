// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.aritxonly.bdfun.core.model.settings.Setting
import com.aritxonly.bdfun.core.model.settings.SettingValue
import com.aritxonly.bdfun.infra.storage.SponsorSubmissionIdentityStore
import com.aritxonly.bdfun.AppGraph
import com.aritxonly.teak.common.settings.TeakSettingsActionRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
fun SponsorSubmissionIdentitySetting(entry: Setting, context: Context, notify: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    val store = remember(context) { SponsorSubmissionIdentityStore(context.applicationContext) }
    var identity by remember { mutableStateOf(store.userId()) }
    var confirmReset by remember { mutableStateOf(false) }
    if (!AppGraph.settings.sponsorSubmitEnabled) return
    when (entry.prefName) {
        "sponsor_submission_identity" -> TeakSettingsActionRow(entry.title, entry.subtitle.orEmpty()) {
            clipboard.setText(AnnotatedString(identity))
            notify("SponsorBlock 身份已复制")
        }
        "sponsor_submission_identity_reset" -> TeakSettingsActionRow(entry.title, entry.subtitle.orEmpty()) { confirmReset = true }
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("重置 SponsorBlock 身份？") },
        text = { Text("重置后将生成新的本机身份，无法恢复旧身份。") },
        confirmButton = { TextButton(onClick = { identity = store.reset(); confirmReset = false; notify("身份已重置") }) { Text("重置") } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("取消") } },
    )
}
