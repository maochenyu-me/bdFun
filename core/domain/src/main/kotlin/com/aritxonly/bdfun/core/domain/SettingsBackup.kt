package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.settings.SettingValue

/** 设置页配置选项的备份编解码端口；JSON 实现在 infra:storage。 */
interface SettingsBackupCodec {
    fun encode(values: Map<String, SettingValue>, meta: SettingsBackupMeta): String

    /** 用当前设置索引校验；未知键忽略，类型或选项不符整份拒绝。 */
    fun decode(json: String, index: SettingsIndex): SettingsBackupImport
}

data class SettingsBackupMeta(val versionName: String, val versionCode: Int, val exportedAt: String)

sealed interface SettingsBackupImport {
    data class Success(val values: Map<String, SettingValue>, val ignored: Int) : SettingsBackupImport
    data class Invalid(val reason: String) : SettingsBackupImport
}
