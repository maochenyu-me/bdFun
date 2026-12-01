// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

/**
 * 观看与阅读统计的设置。
 *
 * 单独成接口而不是塞进既有分组：承载它们的 StateHolder 都已贴着行数门槛，
 * 且这块是完整的二改功能领域，上游合并时只碰 SettingsRepository 的一行继承与一行访问器。
 */
interface WatchStatsSettings {
    /** 历史页是否显示统计入口并允许统计页拉取云端历史聚合；默认关闭。 */
    var watchStatsEnabled: Boolean
}
