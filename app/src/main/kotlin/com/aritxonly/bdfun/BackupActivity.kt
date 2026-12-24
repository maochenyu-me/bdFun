package com.aritxonly.bdfun

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import com.aritxonly.bdfun.input.setContent
import com.aritxonly.bdfun.ui.ActivityPageOptions
import com.aritxonly.bdfun.ui.SettingsBackupScreen
import com.aritxonly.bdfun.ui.TeakActivityScaffold

/** 二改新增：窄屏/独立入口的设置备份与恢复页。 */
class BackupActivity : BdFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        val settings = AppGraph.settings
        setContent {
            TeakActivityScaffold(
                settings = settings,
                onBack = { finish() },
                options = ActivityPageOptions(title = "备份与恢复"),
            ) {
                SettingsBackupScreen(settings.backup)
            }
        }
    }
}
