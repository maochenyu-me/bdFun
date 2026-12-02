package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.*
import kotlinx.coroutines.CoroutineScope

internal class SettingsStateHolder private constructor(private val groups: SettingsGroups) : SettingsRepository,
    AppearanceSettings by groups.appearance,
    PlaybackSettings by groups.playback,
    // [本地修改] 听视频界面选择（0 原版 / 1 Music）；上游合并时保留这一行与对应成员。
    ListenPlayerSettings by groups.listenPlayer,
    DanmakuSettings by groups.danmaku,
    MessageSettings by groups.message,
    GeneralSettings by groups.general,
    // [本地修改] 观看与阅读统计开关；上游合并时保留这两行。
    WatchStatsSettings by groups.watchStats,
    // [本地修改] 专栏适配五个入口开关；上游合并时保留这几行。
    ArticleSettings by groups.article {
    val state get() = groups.values.state
    override val appearance: AppearanceSettings get() = groups.appearance
    override val playback: PlaybackSettings get() = groups.playback
    override val listenPlayer: ListenPlayerSettings get() = groups.listenPlayer
    override val danmaku: DanmakuSettings get() = groups.danmaku
    override val message: MessageSettings get() = groups.message
    override val general: GeneralSettings get() = groups.general
    // [本地修改] 观看与阅读统计开关；上游合并时保留。
    override val watchStats: WatchStatsSettings get() = groups.watchStats
    // [本地修改] 专栏适配开关；上游合并时保留。
    override val article: ArticleSettings get() = groups.article
    fun flush() = groups.floats.flush()

    companion object {
        fun create(prefs: SettingsPreferences, codec: SearchHistoryCodec, scope: CoroutineScope): SettingsStateHolder {
            // 历史版本的脏数据不应该让 App 每次冷启动都崩在首帧之前：迁移失败就跳过。
            // 应用层不引用平台日志实现，失败静默忽略即可（设置本身会退回默认值）。
            runCatching {
                migrateSettings0(prefs)
                migrateSettings1(prefs)
                migrateSettings2(prefs)
            }
            val values = SettingsValuesStateHolder()
            val floats = FloatSettingsWriter(prefs, scope)
            return SettingsStateHolder(SettingsGroups(
                values, floats,
                AppearanceSettingsStateHolder(prefs, values, floats, codec),
                PlaybackSettingsStateHolder(prefs, values, floats, codec),
                ListenPlayerSettingsStateHolder(prefs, values, floats, codec),
                DanmakuSettingsStateHolder(prefs, values, floats, codec),
                MessageSettingsStateHolder(prefs, values, floats, codec),
                GeneralSettingsStateHolder(prefs, values, floats, codec),
                // [本地修改] 观看与阅读统计开关；上游合并时保留。
                WatchStatsSettingsStateHolder(prefs, values, floats, codec),
                // [本地修改] 专栏适配开关；上游合并时保留。
                ArticleSettingsStateHolder(prefs, values, floats, codec),
            ))
        }
    }
}

private class SettingsGroups(
    val values: SettingsValuesStateHolder,
    val floats: FloatSettingsWriter,
    val appearance: AppearanceSettingsStateHolder,
    val playback: PlaybackSettingsStateHolder,
    val listenPlayer: ListenPlayerSettingsStateHolder,
    val danmaku: DanmakuSettingsStateHolder,
    val message: MessageSettingsStateHolder,
    val general: GeneralSettingsStateHolder,
    val watchStats: WatchStatsSettingsStateHolder,
    // [本地修改] 专栏适配开关；上游合并时保留。
    val article: ArticleSettingsStateHolder,
)
