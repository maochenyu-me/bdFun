// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.watchstats

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.BdFunActivity
import com.aritxonly.bdfun.navigateToSpace
import com.aritxonly.bdfun.navigateToVideoByBvid
import com.aritxonly.bdfun.ui.ActivityPageOptions
import com.aritxonly.bdfun.ui.ActivityPageSlots
import com.aritxonly.bdfun.ui.TeakActivityScaffold
import com.aritxonly.teak.common.chrome.TeakTopGlassButton
import com.aritxonly.teak.common.chrome.teakGlassGlyphColor
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Refresh

/**
 * 「观看与阅读统计」页面：统计完全来自云端历史实时聚合，
 * 本机不落地任何观看数据，所以页面本身不持有跨进程运行时。
 */
class WatchStatsActivity : BdFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        setContent {
            // 刷新按钮与页面内容是外壳下的兄弟槽位：tick 只做「请重拉」的信号，
            // 具体拉取由页面内的 effect 消费，和「回到顶部」同一套传令方式。
            var refreshTick by remember { mutableIntStateOf(0) }
            var upsOpen by remember { mutableStateOf(false) }
            TeakActivityScaffold(
                settings = AppGraph.settings,
                onBack = { onBackPressedDispatcher.onBackPressed() },
                options = ActivityPageOptions(title = if (upsOpen) "最近爱看" else "观看与阅读统计"),
                slots = ActivityPageSlots(
                    topBarActions = {
                        TeakTopGlassButton(onClick = { refreshTick++ }) {
                            Icon(
                                imageVector = MiuixIcons.Refresh,
                                contentDescription = "刷新统计",
                                tint = teakGlassGlyphColor(),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                ),
            ) {
                WatchStatsRoute(
                    stateHolder = remember { AppGraph.watchStatsStateHolder() },
                    refreshTick = refreshTick,
                    onUpClick = { mid -> navigateToSpace(this@WatchStatsActivity, mid) },
                    onMemoryPlay = { bvid -> navigateToVideoByBvid(this@WatchStatsActivity, bvid) },
                    onUpsOpenChange = { upsOpen = it },
                )
            }
        }
    }
}
