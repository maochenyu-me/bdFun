// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SettingsPreferences
import com.aritxonly.bdfun.core.domain.SearchHistoryCodec
import com.aritxonly.bdfun.core.domain.WatchStatsSettings

/**
 * 「观看与阅读统计」开关的存储。
 *
 * 单独成组而不是塞进既有分组 StateHolder：那些文件已经贴着 400 行门槛，
 * 新字段直接塞进去既超尺寸又在合并上游时变成冲突。默认 false：
 * 关闭时历史页不渲染入口、统计页不拉取云端历史，与未加此功能完全一致。
 */
internal class WatchStatsSettingsStateHolder(
    prefs: SettingsPreferences,
    values: SettingsValuesStateHolder,
    floats: FloatSettingsWriter,
    codec: SearchHistoryCodec,
) : SettingsGroupStateHolder(prefs, values, floats, codec), WatchStatsSettings {

    private val enabledState = stateCell("watchStatsEnabledState", prefs.getBoolean("watch_stats_enabled", false))

    override var watchStatsEnabled: Boolean
        get() = enabledState.value
        set(value) {
            enabledState.value = value
            prefs.edit().putBoolean("watch_stats_enabled", value).apply()
        }
}
