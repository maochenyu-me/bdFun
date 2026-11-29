package com.aritxonly.bdfun.infra.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.support.v4.media.session.MediaSessionCompat
import java.lang.ref.WeakReference

/** 主线程上管理通知所有者。页面交给保活服务时，系统继续看到同一条通知和同一个会话。 */
internal object PlaybackNotificationArbiter {
    const val CHANNEL_ID = "teak_playback"
    const val NOTIFICATION_ID = 4201

    private val pages = mutableListOf<WeakReference<MediaPlaybackSession>>()
    val pageSession: MediaPlaybackSession? get() = pages.lastOrNull()?.get()
    private var session: MediaSessionCompat? = null
    private var artwork: Pair<String, android.graphics.Bitmap>? = null
    private var startPending = false
    private var service: PlaybackForegroundService? = null

    /**
     * 另一套播放器（音乐页）正在占用系统媒体面板时为 true。
     *
     * 视频页即使退到后台，`PlayerProgressEffects` 仍会每秒回调 `onPlayerState`，
     * 所以「撤掉一次通知」会被下一秒的状态发布重新挂回来。必须在发布侧拦住，
     * 而不是只在撤通知那一侧处理。
     */
    private var suppressedByMusic = false

    val isSuppressedByMusic: Boolean get() = suppressedByMusic

    fun session(context: Context): MediaSessionCompat =
        session ?: MediaSessionCompat(context.applicationContext, "TeakBili").also { session = it }

    fun artworkFor(url: String?) = artwork?.takeIf { it.first == url }?.second

    fun rememberArtwork(url: String, bitmap: android.graphics.Bitmap) {
        artwork = url to bitmap
    }

    fun notificationManager(context: Context): NotificationManager =
        requireNotNull(context.getSystemService(NotificationManager::class.java))

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "播放控制", NotificationManager.IMPORTANCE_LOW).apply {
            description = "视频播放的媒体控制"
            setShowBadge(false)
        }
        notificationManager(context).createNotificationChannel(channel)
    }

    fun attachPageSession(page: MediaPlaybackSession) {
        pages.removeAll { it.get() == null || it.get() === page }
        pages += WeakReference(page)
        service?.onPageAttached()
        page.takeControl()
    }

    fun releasePageSession(page: MediaPlaybackSession, context: Context) {
        val wasOwner = pageSession === page
        pages.removeAll { it.get() == null || it.get() === page }
        if (!wasOwner) return
        val next = pageSession
        when {
            next != null -> next.takeControl()
            service != null -> service?.onPageReleased()
            else -> {
                session?.setCallback(null)
                releaseIfUnused(context)
            }
        }
    }

    fun reserveServiceStart(): Boolean {
        if (startPending || service != null) return false
        startPending = true
        return true
    }

    fun attachService(owner: PlaybackForegroundService) {
        startPending = false
        service = owner
    }

    /** 返回 true 表示系统仍在排队启动服务，需要撤销这个请求。 */
    fun stopService(context: Context): Boolean {
        val pending = startPending
        startPending = false
        service?.stopPlaybackForeground()
        releaseIfUnused(context)
        return pending
    }

    fun detachService(owner: PlaybackForegroundService) {
        if (service !== owner) return
        service = null
        releaseIfUnused(owner)
    }

    private fun releaseIfUnused(context: Context) {
        if (pageSession != null || service != null || startPending) return
        val current = session ?: return
        session = null
        artwork = null
        current.release()
        notificationManager(context).cancel(NOTIFICATION_ID)
    }

    /**
     * 让位给另一套播放器（音乐页）：会话置为非活动、撤掉通知，并**停止后续发布**。
     *
     * 为什么还要拦发布：视频页退到后台后 `PlayerProgressEffects` 仍每秒调
     * `onPlayerState`，只撤一次通知会在下一秒被重新挂回来。
     */
    fun beginMusicTakeover(context: Context) {
        if (suppressedByMusic) return
        suppressedByMusic = true
        session?.isActive = false
        runCatching { notificationManager(context).cancel(NOTIFICATION_ID) }
    }

    /** 音乐会话结束：解除拦截，之后的视频状态发布会重新建立自己的卡片。 */
    fun endMusicTakeover() {
        suppressedByMusic = false
    }
}
