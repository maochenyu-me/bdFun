// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

import com.aritxonly.bdfun.feature.music.application.MusicPage
import com.aritxonly.bdfun.feature.music.application.MusicPlayMode

/** 播放传输动作：播放/暂停、切歌、进度、音量。 */
class MusicTransportActions(
    val onPlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onSeekFinished: () -> Unit = {},
    val onVolumeChange: (Float) -> Unit = {},
)

/** 页面导航动作：退出、切页、开合面板。 */
class MusicNavigationActions(
    val onBack: () -> Unit = {},
    val onPageSelected: (MusicPage) -> Unit = {},
    val onOpenQueue: () -> Unit = {},
    val onCloseQueue: () -> Unit = {},
    val onSelectTrack: (Int) -> Unit = {},
    val onOpenMore: () -> Unit = {},
    val onCloseMore: () -> Unit = {},
)

/** 播放模式与歌词动作。 */
class MusicPreferenceActions(
    val onCyclePlayMode: () -> Unit = {},
    val onSetPlayMode: (MusicPlayMode) -> Unit = {},
    val onLyricsOffsetStep: (Long) -> Unit = {},
    val onSearchOnlineLyrics: () -> Unit = {},
    val onImportLocalLyrics: () -> Unit = {},
    val onToggleTranslation: (Boolean) -> Unit = {},
    /** 定时关闭：分钟数，0 = 取消。 */
    val onSetSleepTimer: (Int) -> Unit = {},
    /** 打开听视频时是否自动播放（与设置页同一个存储项）。 */
    val onSetAutoPlay: (Boolean) -> Unit = {},
)

/**
 * 音乐页的动作集合。
 *
 * 按传输/导航/偏好三组拆分而不是平铺十几个参数：
 * 一是满足单构造器参数上限，二是让调用方（Activity）与方法语义对得上。
 */
class MusicActions(
    val transport: MusicTransportActions = MusicTransportActions(),
    val navigation: MusicNavigationActions = MusicNavigationActions(),
    val preferences: MusicPreferenceActions = MusicPreferenceActions(),
)