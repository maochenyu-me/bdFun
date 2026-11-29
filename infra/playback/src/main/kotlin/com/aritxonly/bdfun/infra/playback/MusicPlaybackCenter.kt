// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.infra.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import com.aritxonly.bdfun.core.domain.playbackIntentIsPlaying
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Music 听视频的系统媒体控制端口。
 *
 * 与视频页的 `ForegroundMediaSession` 刻意分开：那一支绑死 `VideoItem` 与视频会话，
 * 复用会把音乐页的队列语义混进视频通知（还要改动上游实现）。
 * 通知层只通过这个接口拿标题、状态和四个动作，不碰播放器实现。
 */
interface MusicMediaHost {
    val mediaTitle: String
    val mediaArtist: String
    val mediaArtworkUrl: String?
    val mediaSnapshot: PlaybackSnapshot
    val mediaShareUrl: String get() = ""

    fun mediaToggle()
    fun mediaPrevious()
    fun mediaNext()
    fun mediaSeekTo(positionMs: Long)

    /** 通知点击：回到音乐页。 */
    fun mediaOpenIntent(context: Context): PendingIntent?

    /** 用户从通知关闭：整个音乐会话结束。 */
    fun mediaStop()
}

/**
 * 音乐页的媒体会话中心：`MediaSessionCompat` + 前台通知。
 *
 * 为什么是单例：通知栏与锁屏必须看到同一条会话，而 `MediaSessionCompat`
 * 只能有一个活动所有者；页面销毁重建时只换 host，不重建会话。
 *
 * 与视频页的通知各自独立（不同 channel / notification id / session tag），
 * 因为音乐页打开时已经主动暂停了视频播放，两者不需要共用一套双态机。
 */
object MusicPlaybackCenter {
    const val CHANNEL_ID = "teak_music"
    const val NOTIFICATION_ID = 4202

    const val ACTION_TOGGLE = "com.aritxonly.bdfun.MUSIC_TOGGLE"
    /** 只把服务拉起来（不改播放状态）：进页面时用这个，用 TOGGLE 会把刚播的暂停掉。 */
    const val ACTION_START = "com.aritxonly.bdfun.MUSIC_START"
    const val ACTION_PREV = "com.aritxonly.bdfun.MUSIC_PREV"
    const val ACTION_NEXT = "com.aritxonly.bdfun.MUSIC_NEXT"
    const val ACTION_STOP = "com.aritxonly.bdfun.MUSIC_STOP"

    private var session: MediaSessionCompat? = null
    private var host: MusicMediaHost? = null
    /** 由具体服务在 onCreate 里登记：通知按钮的 PendingIntent 必须指向它。 */
    internal var serviceClass: Class<out android.app.Service>? = null
    private var artwork: android.graphics.Bitmap? = null
    private var artworkUrl: String? = null
    private var lastDuration = 0L
    private var lastTitle = ""
    private var lastArtist = ""
    /** 通知只在「内容真的变了」时重建：状态每 250ms 刷新一次，逐帧 notify 会白白耗电。 */
    private var lastNotifyKey: String? = null
    private var foreground = false
    private var loadingArtwork = false
    /** 音乐接管后还没把视频那张卡撤掉：等第一次真正发通知时再让位。 */
    private var pendingVideoDismiss = false

    fun attach(context: Context, newHost: MusicMediaHost) {
        val appContext = context.applicationContext
        host = newHost
        val current = session ?: MediaSessionCompat(appContext, "TeakMusic").also {
            it.setCallback(callback)
            session = it
        }
        current.isActive = true
        // 视频页的媒体卡还留在通知中心里（进音乐页只是暂停了它）。
        // 但不能在这里立刻撤：自动播放关闭时音乐不会进入前台，撤掉后两张卡都没了。
        // 所以只打标记，等真正开始播放（notify 走前台路径）再让位。
        pendingVideoDismiss = true
        publish(appContext)
    }

    /** 服务登记自己，供通知按钮的 PendingIntent 使用；重复登记无害。 */
    fun registerService(service: Class<out android.app.Service>) {
        serviceClass = service
    }

    fun detach() {
        host = null
    }

    /** 状态变化时调用：更新元数据、播放态与通知。 */
    fun publish(context: Context) {
        val appContext = context.applicationContext
        val currentHost = host ?: return
        val currentSession = session ?: return
        val snapshot = currentHost.mediaSnapshot
        if (currentHost.mediaTitle != lastTitle || currentHost.mediaArtist != lastArtist ||
            snapshot.durationMs != lastDuration
        ) {
            lastTitle = currentHost.mediaTitle
            lastArtist = currentHost.mediaArtist
            lastDuration = snapshot.durationMs
            updateMetadata()
        }
        currentSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SEEK_TO or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_STOP,
                )
                .setState(mediaSessionPlaybackState(snapshot), snapshot.positionMs, snapshot.speed)
                .build(),
        )
        currentSession.isActive = true
        ensureArtwork(appContext)
        notify(appContext)
    }

    /** 前台服务启动后由服务回调：只有进入前台才能保证进程不被回收。 */
    internal fun markForeground() { foreground = true; lastNotifyKey = null }

    /** 服务被销毁时调用；会话保留，回到页面还能继续用。 */
    internal fun markBackground() { foreground = false }

    fun isForeground(): Boolean = foreground

    /** 供前台服务取通知；拿不到 host 时返回 null，服务会自行退出。 */
    fun notification(context: Context): Notification? {
        val currentHost = host ?: return null
        val appContext = context.applicationContext
        return buildNotification(appContext, currentHost)
    }

    fun release(context: Context) {
        host = null
        foreground = false
        pendingVideoDismiss = false
        // 音乐会话结束：解除对视频发布的拦截，视频卡片可以重新出现。
        PlaybackNotificationArbiter.endMusicTakeover()
        lastNotifyKey = null
        artwork = null
        artworkUrl = null
        session?.let {
            it.isActive = false
            it.setCallback(null)
            it.release()
        }
        session = null
        runCatching {
            notificationManager(context.applicationContext).cancel(NOTIFICATION_ID)
        }
    }

    /** 音乐会话结束：解除对视频发布的拦截，视频卡片可以重新出现。 */
    fun releaseMusicTakeover() {
        PlaybackNotificationArbiter.endMusicTakeover()
    }

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "音乐播放控制",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "听视频的媒体控制"
            setShowBadge(false)
        }
        notificationManager(context.applicationContext).createNotificationChannel(channel)
    }

    /** 通知按钮与系统媒体键都落到这里。 */
    internal fun handleAction(action: String?, context: Context) {
        val currentHost = host ?: return
        when (action) {
            ACTION_TOGGLE -> currentHost.mediaToggle()
            ACTION_PREV -> currentHost.mediaPrevious()
            ACTION_NEXT -> currentHost.mediaNext()
            ACTION_STOP -> currentHost.mediaStop()
            else -> Unit
        }
        publish(context)
    }

    private val callback = object : MediaSessionCompat.Callback() {
        override fun onPlay() {
            val currentHost = host ?: return
            if (!playbackIntentIsPlaying(currentHost.mediaSnapshot.ended, currentHost.mediaSnapshot.playWhenReady)) {
                currentHost.mediaToggle()
            }
        }

        override fun onPause() {
            val currentHost = host ?: return
            if (playbackIntentIsPlaying(currentHost.mediaSnapshot.ended, currentHost.mediaSnapshot.playWhenReady)) {
                currentHost.mediaToggle()
            }
        }

        override fun onSkipToNext() { host?.mediaNext() }
        override fun onSkipToPrevious() { host?.mediaPrevious() }
        override fun onSeekTo(pos: Long) { host?.mediaSeekTo(pos.coerceAtLeast(0L)) }
        override fun onFastForward() { host?.let { it.mediaSeekTo(it.mediaSnapshot.positionMs + 10_000) } }
        override fun onRewind() { host?.let { it.mediaSeekTo(it.mediaSnapshot.positionMs - 10_000) } }
        override fun onStop() { host?.mediaStop() }
    }

    private fun updateMetadata() {
        val builder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, lastTitle)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, lastArtist)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, lastDuration)
        artwork?.let {
            builder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it)
            builder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, it)
            builder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, it)
        }
        session?.setMetadata(builder.build())
    }

    /**
     * 封面只拉一次：同一 URL 失败或已经在拉时不再重复请求，
     * 否则每次状态刷新（每 250ms）都会打一条 Coil 请求。
     */
    private fun ensureArtwork(context: Context) {
        val url = host?.mediaArtworkUrl ?: return
        if (url == artworkUrl || loadingArtwork) return
        artworkUrl = url
        loadingArtwork = true
        val appContext = context.applicationContext
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO).launch {
            val result = runCatching {
                coil.Coil.imageLoader(appContext).execute(
                    coil.request.ImageRequest.Builder(appContext)
                        .data(url)
                        .size(512)
                        .allowHardware(false)
                        .build(),
                )
            }.getOrNull()
            val bitmap = ((result as? coil.request.SuccessResult)?.drawable
                as? android.graphics.drawable.BitmapDrawable)?.bitmap
            loadingArtwork = false
            if (bitmap != null && artworkUrl == url) {
                artwork = bitmap
                updateMetadata()
                notify(appContext)
            }
        }
    }

    private fun notify(context: Context) {
        val currentHost = host ?: return
        if (!foreground) return
        val snapshot = currentHost.mediaSnapshot
        // 第一次真正发通知时才让视频卡让位：此时音乐已经进入前台，
        // 撤掉视频那张卡不会让用户看到「两张都没了」的空档。
        if (pendingVideoDismiss) {
            pendingVideoDismiss = false
            PlaybackNotificationArbiter.beginMusicTakeover(context)
        }
        // 通知内容只由这几个值决定：进度不走通知（由系统按 PlaybackState 自己走），
        // 所以每 250ms 一次的状态刷新不该重复 notify。
        val key = "${currentHost.mediaTitle}|${currentHost.mediaArtist}|" +
            "${playbackIntentIsPlaying(snapshot.ended, snapshot.playWhenReady)}|" +
            "${artwork != null}|${snapshot.error != null}"
        if (key == lastNotifyKey) return
        lastNotifyKey = key
        runCatching {
            notificationManager(context).notify(NOTIFICATION_ID, buildNotification(context, currentHost))
        }
    }

    private fun buildNotification(context: Context, currentHost: MusicMediaHost): Notification {
        val snapshot = currentHost.mediaSnapshot
        val playing = playbackIntentIsPlaying(snapshot.ended, snapshot.playWhenReady)
        val openIntent = currentHost.mediaOpenIntent(context)
        val service = serviceClass
        val action = { name: String, code: Int ->
            if (service == null) {
                openIntent ?: PendingIntent.getService(
                    context, code, Intent(), PendingIntent.FLAG_IMMUTABLE,
                )
            } else {
                PendingIntent.getService(
                    context,
                    code,
                    Intent(context, service).setAction(name),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
        }
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(currentHost.mediaTitle.ifBlank { "正在播放" })
            .setContentText(currentHost.mediaArtist)
            .setLargeIcon(artwork)
            .setContentIntent(openIntent)
            .setDeleteIntent(action(ACTION_STOP, 23))
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(playing)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "上一首", action(ACTION_PREV, 20))
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "暂停" else "播放",
                action(ACTION_TOGGLE, 21),
            )
            .addAction(android.R.drawable.ic_media_next, "下一首", action(ACTION_NEXT, 22))
            .setStyle(
                MediaStyle()
                    .setMediaSession(session?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2),
            )
            .build()
    }

    private fun notificationManager(context: Context): NotificationManager =
        requireNotNull(context.getSystemService(NotificationManager::class.java))
}