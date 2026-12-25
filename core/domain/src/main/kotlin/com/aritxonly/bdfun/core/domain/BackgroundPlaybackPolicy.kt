package com.aritxonly.bdfun.core.domain

/** 缓冲时 isPlaying=false，但用户仍希望续播，必须按播放意图保活。 */
fun shouldKeepPlaybackAlive(backgroundEnabled: Boolean, active: Boolean, playWhenReady: Boolean): Boolean =
    backgroundEnabled && active && playWhenReady

/** 返回上一条视频时，上一页要恢复播放，当前页必须让出声音。 */
fun shouldContinueOnVideoExit(enabled: Boolean, returningToVideo: Boolean): Boolean =
    enabled && !returningToVideo

/** 页面退出偏好只约束真正关闭页面，不能把失去可见性当作退出。 */
fun shouldPauseForVideoPageExit(stopOnExit: Boolean, finishing: Boolean, changingConfiguration: Boolean): Boolean =
    stopOnExit && finishing && !changingConfiguration

/** 二改新增：后台仍在播的是同一个视频时，点回视频页应延续播放，不看「进入视频自动播放」开关。 */
fun shouldResumeFromBackgroundPlayback(
    backgroundPlaying: Boolean, backgroundBvid: String?, backgroundAid: Long,
    requestedBvid: String?, requestedAid: Long,
): Boolean = backgroundPlaying && (
    (!requestedBvid.isNullOrBlank() && backgroundBvid == requestedBvid) ||
        (requestedAid > 0L && backgroundAid == requestedAid))
