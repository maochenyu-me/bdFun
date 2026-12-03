package com.aritxonly.bdfun

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb

internal fun VideoActivity.videoUsesDarkTheme() = when (AppGraph.settings.darkMode) {
    1 -> false
    2 -> true
    else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
}

internal fun VideoActivity.syncVideoWindowBackground() {
    // 小米缩回卡片时会露出 Activity 窗口底色，资源主题此时可能仍是浅色。
    val background = appMaterialColors(videoUsesDarkTheme()).background.toArgb()
    if ((window.decorView.background as? ColorDrawable)?.color != background) {
        window.setBackgroundDrawable(ColorDrawable(background))
    }
}

internal fun VideoActivity.applyVideoEdgeToEdge() {
    // 分栏的底色铺到窗口边缘，系统栏不能另外盖上一条实色。
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { videoUsesDarkTheme() },
    )
    window.isNavigationBarContrastEnforced = false
}
