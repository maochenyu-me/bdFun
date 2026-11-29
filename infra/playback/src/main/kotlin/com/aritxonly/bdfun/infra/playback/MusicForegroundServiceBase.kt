// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.playback

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Music 听视频的前台服务：只负责「进程活着 + 通知常驻」。
 *
 * 为什么不复用 [PlaybackForegroundService]：那一支的抽象方法绑死
 * `BackgroundDiscPlayback`（视频会话语义，`video`/`boost` 之类），
 * 让音乐页去实现会污染上游的类型与行为。这里只有三件事：前台化、转发动作、通知。
 */
abstract class MusicForegroundServiceBase : Service() {

    override fun onCreate() {
        super.onCreate()
        MusicPlaybackCenter.createChannel(this)
        MusicPlaybackCenter.registerService(javaClass)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            MusicPlaybackCenter.ACTION_TOGGLE,
            MusicPlaybackCenter.ACTION_PREV,
            MusicPlaybackCenter.ACTION_NEXT -> MusicPlaybackCenter.handleAction(intent.action, this)
            MusicPlaybackCenter.ACTION_STOP -> {
                // 停止走 Center 的统一收尾：它会清会话、撤通知，
                // 因此这里不能先 startForeground，否则刚挂上去又要撤。
                MusicPlaybackCenter.handleAction(intent.action, this)
                stopSelf()
                return START_NOT_STICKY
            }
            // ACTION_START 只需要前台化，不改播放状态。
            MusicPlaybackCenter.ACTION_START -> Unit
        }
        val notification = MusicPlaybackCenter.notification(this)
        if (notification == null) {
            // 会话已经不在了（用户关掉了音乐）：服务没有存在意义，直接收摊。
            stopSelf()
            return START_NOT_STICKY
        }
        // Android 12+ 要求 startForeground 在有限时间内调用，否则会抛
        // ForegroundServiceDidNotStartInTimeException；这里紧跟着做，不再插别的工作。
        runCatching { startForeground(MusicPlaybackCenter.NOTIFICATION_ID, notification) }
            .onFailure { stopSelf() }
        MusicPlaybackCenter.markForeground()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        MusicPlaybackCenter.markBackground()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}