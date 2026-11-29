// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.ListenPlayerSettings
import com.aritxonly.bdfun.core.domain.SearchHistoryCodec
import com.aritxonly.bdfun.core.domain.SettingsPreferences

/**
 * 「听视频界面」选择（0 项目原版 / 1 Music）。
 *
 * 单独成类而不是塞回 `PlaybackSettingsStateHolder`：
 * 一是那支文件已经贴着 400 行门槛，加字段会直接把体量顶爆；
 * 二是这是本仓库二改新增的开关，独立文件在上游合并时零冲突。
 */
internal class ListenPlayerSettingsStateHolder(
    prefs: SettingsPreferences,
    values: SettingsValuesStateHolder,
    floats: FloatSettingsWriter,
    codec: SearchHistoryCodec,
) : SettingsGroupStateHolder(prefs, values, floats, codec), ListenPlayerSettings {

    private val styleState = stateCell("listenPlayerStyleState", prefs.getInt("listen_player_style", 0))

    override var listenPlayerStyle: Int
        get() = styleState.value
        set(value) {
            styleState.value = value
            prefs.edit().putInt("listen_player_style", value).apply()
        }

    /** [本地修改] 进入 Music 页是否自动播放；默认 true 保持上一版行为。 */
    private val autoPlayState = stateCell("listenAutoPlayState", prefs.getBoolean("listen_auto_play", true))

    override var listenAutoPlay: Boolean
        get() = autoPlayState.value
        set(value) {
            autoPlayState.value = value
            prefs.edit().putBoolean("listen_auto_play", value).apply()
        }
}