// [本地新增] 把全屏可见性设置的状态单元移出播放设置持有器，避免上游设置扩展使宿主超过尺寸门槛。
package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SettingsPreferences

internal class FullscreenVisibilitySettings(
    prefs: SettingsPreferences,
    stateCell: (String, Boolean) -> SettingsCell<Boolean>,
) {
    val time = stateCell("showFullscreenTimeState", prefs.getBoolean("show_fullscreen_time", true))
    val recommendations = stateCell(
        "showFullscreenRecommendationsState", prefs.getBoolean("show_fullscreen_recommendations", true),
    )
}
