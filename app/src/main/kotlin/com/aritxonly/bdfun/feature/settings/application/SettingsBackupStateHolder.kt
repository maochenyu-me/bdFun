package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SettingsBackupCodec
import com.aritxonly.bdfun.core.domain.SettingsBackupImport
import com.aritxonly.bdfun.core.domain.SettingsBackupMeta
import com.aritxonly.bdfun.core.model.settings.SettingValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class SettingsBackupPending(val values: Map<String, SettingValue>, val ignored: Int)
internal data class SettingsBackupUiState(val pending: SettingsBackupPending? = null, val message: String? = null)
internal data class SettingsBackupExport(val json: String, val count: Int)

/** 二改新增：设置页选项的导出/导入状态机；文件读写的平台部分留在页面。 */
internal class SettingsBackupStateHolder(
    private val settings: IndexedSettingsStateHolder,
    private val codec: SettingsBackupCodec,
) {
    private val mutable = MutableStateFlow(SettingsBackupUiState())
    val state = mutable.asStateFlow()

    fun export(meta: SettingsBackupMeta): SettingsBackupExport {
        val values = settings.exportSettings()
        return SettingsBackupExport(codec.encode(values, meta), values.size)
    }

    fun prepareImport(json: String) {
        when (val result = codec.decode(json, settings.index)) {
            is SettingsBackupImport.Success ->
                mutable.value = SettingsBackupUiState(pending = SettingsBackupPending(result.values, result.ignored))
            is SettingsBackupImport.Invalid ->
                mutable.value = SettingsBackupUiState(message = "导入失败：${result.reason}")
        }
    }

    fun confirmImport() {
        val pending = mutable.value.pending ?: return
        val applied = settings.importSettings(pending.values)
        val suffix = if (pending.ignored > 0) "，忽略 ${pending.ignored} 项未知设置" else ""
        mutable.value = SettingsBackupUiState(message = "已导入 $applied 项设置$suffix")
    }

    fun cancelImport() { mutable.value = mutable.value.copy(pending = null) }
    fun reportExported(count: Int) { mutable.value = SettingsBackupUiState(message = "已导出 $count 项设置") }
    fun reportError(message: String) { mutable.value = SettingsBackupUiState(message = message) }
    fun clearMessage() { mutable.value = mutable.value.copy(message = null) }
}
