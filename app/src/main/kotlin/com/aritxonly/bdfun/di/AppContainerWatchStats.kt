// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.core.application.identity
import com.aritxonly.bdfun.feature.watchstats.application.WatchStatsStateHolder
import com.aritxonly.bdfun.infra.bili.BiliWatchStatsRepository

/**
 * 观看与阅读统计容器的装配。
 *
 * 单独成文件是因为 AppContainer 本体已经贴着 400 行尺寸门槛：
 * 扩展函数对调用点完全透明（`container.watchStatsStateHolder()` 不需要任何改动），
 * 上游合并时冲突面也只有这一个新文件。
 */
internal fun AppContainer.watchStatsStateHolder(): WatchStatsStateHolder {
    val identity = sessionController.identity
    return WatchStatsStateHolder(
        BiliWatchStatsRepository(api),
        { sessionController.identity == identity },
    )
}
