package com.aritxonly.bdfun.core.domain

/** 触控后维持满帧的静止门槛：调用方按同一常量安排延时回调，避免各自复制魔数。 */
const val PLAYBACK_REFRESH_IDLE_GATE_MS = 1500L

/**
 * 播放中触控时的上限帧率。
 *
 * 视频内容本身不超过 60fps，把触摸 boost 放到 120Hz 只是让同一帧多合成一次，
 * 显示与 GPU 功耗近似翻倍而画面没有变化，因此播放中把上限收到 60。
 */
const val PLAYBACK_TOUCH_REFRESH_CAP_HZ = 60f

/**
 * 保留 1500ms 静止门槛和 0/1/60Hz 请求值，窗口能力由 Android 适配层处理。
 *
 * - 未开启或还在触控门槛内：播放中给 [PLAYBACK_TOUCH_REFRESH_CAP_HZ]，
 *   其余情况给 0（交回系统，滑动才有跟手感）；
 * - 稳定态：播放或全屏 60Hz，静止页面 1Hz。
 */
fun targetPlaybackRefreshRate(enabled: Boolean, idleMs: Long, playing: Boolean, fullscreen: Boolean): Float = when {
    !enabled -> 0f
    idleMs < PLAYBACK_REFRESH_IDLE_GATE_MS -> if (playing) PLAYBACK_TOUCH_REFRESH_CAP_HZ else 0f
    playing || fullscreen -> 60f
    else -> 1f
}

/** 全屏操作播放器控件时临时放宽到的帧率：拖进度条、划面板在 120Hz 面板上要跟手。 */
const val INTERACTION_REFRESH_HZ = 120f

/** 松手后继续保留操作帧率的时间，避免刚停手就切刷新率、动画正好卡在切换那一拍。 */
const val INTERACTION_LINGER_MS = 1_200L

/**
 * 播放器窗口刷新率：
 * - 半屏 → 0（一律不请求）：详情页还要刷评论，整页压到 60 会让列表明显变钝；
 *   弹幕本身有独立限帧，不需要靠窗口帧率兜底。
 * - 全屏操作中 → 120：控件/面板/拖动需要跟手；
 * - 全屏播放且静止 → 60：视频本身 ≤60 帧，弹幕按 60 限帧，够用且省电；
 * - 全屏暂停且静止 → 0：交还系统，避免进度条和弹幕被锁在低帧率上像卡住。
 *
 * 0 在 Android 适配层表示「不请求」，不是 0Hz。
 */
fun playerWindowRefreshRateHz(playing: Boolean, interacting: Boolean, fullscreen: Boolean): Float = when {
    !fullscreen -> 0f
    interacting -> INTERACTION_REFRESH_HZ
    playing -> 60f
    else -> 0f
}
