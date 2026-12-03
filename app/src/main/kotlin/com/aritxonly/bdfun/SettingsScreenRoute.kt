package com.aritxonly.bdfun

import com.aritxonly.bdfun.navigateToOnboarding
import com.aritxonly.bdfun.navigateToLiveRoom
import com.aritxonly.bdfun.navigateToHelp
import com.aritxonly.bdfun.navigateToDonation
import com.aritxonly.bdfun.navigateToCredits
import com.aritxonly.bdfun.navigateToChangelog
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.ui.SettingsDependencies
import com.aritxonly.bdfun.ui.SettingsDestination
import com.aritxonly.bdfun.ui.SettingsNavigation
import com.aritxonly.bdfun.ui.SettingsScreen
import com.aritxonly.bdfun.ui.showToast
import com.aritxonly.bdfun.ui.SponsorSubmissionIdentitySetting

@Composable
internal fun SettingsScreenRoute(activity: ComponentActivity) {
    val dependencies = remember { SettingsDependencies(AppGraph::settingsCdnStateHolder, AppGraph.mineLayout, AppGraph.recommendationOptimizer) }
    val notify = remember(activity) { { message: String -> activity.showToast(message) } }
    val backupController = remember { AppGraph.settingsBackupController() }
    val backup = com.aritxonly.bdfun.presentation.settings.backup.rememberSettingsBackupStateHolder(
        backupController, activity.contentResolver, notify,
    )
    val extensions = remember(dependencies.recommendation, backup, activity) {
        recommendationSettingsExtensions(dependencies.recommendation, notify) +
            com.aritxonly.bdfun.presentation.settings.backup.backupSettingsExtensions(backup) +
            mapOf<String, @Composable (com.aritxonly.bdfun.core.model.settings.Setting) -> Unit>(
                "sponsor_submission_identity" to { entry -> SponsorSubmissionIdentitySetting(entry, activity, notify) },
                "sponsor_submission_identity_reset" to { entry -> SponsorSubmissionIdentitySetting(entry, activity, notify) },
            )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        SettingsScreen(AppGraph.settings,
            SettingsNavigation({ activity.finish() }, { AppGraph.logout(); activity.finish() },
                { destination -> openSettingsDestination(activity, destination) },
                { url -> openSettingsWebLink(activity, url) }, notify),
            dependencies, AppGraph.api.isLoggedIn, AppGraph.settings.indexed,
            extensions = extensions,
        )
        com.aritxonly.bdfun.presentation.settings.backup.SettingsBackupDialogHost(backup)
    }
}

private fun openSettingsDestination(context: ComponentActivity, destination: SettingsDestination) {
    when (destination) {
        SettingsDestination.Update -> context.startActivity(Intent(context, UpdateActivity::class.java))
        SettingsDestination.Discussion -> openSettingsTelegramGroup(context)
        SettingsDestination.QqGroup -> openSettingsQqGroup(context)
        SettingsDestination.Changelog -> navigateToChangelog(context)
        SettingsDestination.Help -> navigateToHelp(context)
        SettingsDestination.Onboarding -> navigateToOnboarding(context)
        SettingsDestination.Donation -> navigateToDonation(context)
        SettingsDestination.Credits -> navigateToCredits(context)
        SettingsDestination.Project -> openSettingsWebLink(context, "https://github.com/QxTeak/bdFun")
        SettingsDestination.Logs -> openLogs(context)
        SettingsDestination.LivePreview -> navigateToLiveRoom(context)
    }
}

private fun openSettingsWebLink(context: ComponentActivity, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { context.showToast("无法打开链接") }
}

/** 与原入口相同：先尝试 Telegram；无客户端再交给系统。 */
private fun openSettingsTelegramGroup(context: ComponentActivity) {
    val uri = Uri.parse("https://t.me/+tQrDYf-hb702ZjM1")
    val telegram = Intent(Intent.ACTION_VIEW, uri).setPackage("org.telegram.messenger")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(telegram) }.isSuccess) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { context.showToast("无法打开链接") }
}

internal const val BdFunQqGroup = "852442572"

/** QQ 群：先走 mqqapi 打开群卡片，没装 QQ 就退回网页。 */
internal fun openSettingsQqGroup(context: android.content.Context) {
    val group = BdFunQqGroup
    val qqScheme = Uri.parse(
        "mqqapi://card/show_pslcard?src_type=internal&version=1&uin=$group&card_type=group&source=qrcode",
    )
    val qqIntent = Intent(Intent.ACTION_VIEW, qqScheme).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(qqIntent) }.isSuccess) return
    val web = Uri.parse("https://qun.qq.com/")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, web).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { context.showToast("无法打开 QQ，请确认已安装 QQ") }
}

/** 推荐保持独立存储，启动层仅向索引渲染器提供三项展示扩展。 */
private fun recommendationSettingsExtensions(
    optimizer: com.aritxonly.bdfun.core.application.RecommendationOptimizer,
    notify: (String) -> Unit,
): Map<String, @Composable (com.aritxonly.bdfun.core.model.settings.Setting) -> Unit> =
    listOf("recommendation_toggle", "recommendation_clear", "recommendation_error").associateWith {
        { entry -> com.aritxonly.bdfun.ui.SettingsRecommendationRow(entry, optimizer, notify) }
    }
