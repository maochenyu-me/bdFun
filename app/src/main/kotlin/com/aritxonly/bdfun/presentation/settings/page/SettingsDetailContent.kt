package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import com.aritxonly.bdfun.feature.settings.application.SettingsBackupStateHolder

internal val settingsEmbeddedDestinations = setOf(SettingsDestination.Update, SettingsDestination.Help, SettingsDestination.Changelog,
    SettingsDestination.Credits, SettingsDestination.Donation, SettingsDestination.Backup)

internal fun settingsDetailTitle(destination: SettingsDestination): String = when (destination) {
    SettingsDestination.Update -> "检查更新"
    SettingsDestination.Help -> "帮助中心"
    SettingsDestination.Changelog -> "更新日志"
    SettingsDestination.Credits -> "引用"
    SettingsDestination.Donation -> "捐赠"
    SettingsDestination.Backup -> "备份与恢复"
    else -> error("不是内嵌设置页面")
}

@Composable
internal fun SettingsDetailContent(destination: SettingsDestination, onBack: () -> Unit, backup: SettingsBackupStateHolder) {
    when (destination) {
        SettingsDestination.Update -> com.aritxonly.bdfun.UpdateScreenRoute()
        SettingsDestination.Help -> HelpScreen()
        SettingsDestination.Changelog -> ChangelogScreen(onBack)
        SettingsDestination.Credits -> CreditsScreen()
        SettingsDestination.Donation -> DonationScreen()
        SettingsDestination.Backup -> SettingsBackupScreen(backup)
        else -> error("不是内嵌设置页面")
    }
}
