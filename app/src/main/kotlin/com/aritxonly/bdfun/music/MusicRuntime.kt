// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.music

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import com.aritxonly.bdfun.feature.music.application.MusicPlayMode
import com.aritxonly.bdfun.feature.music.application.MusicPlayerStateHolder
import com.aritxonly.bdfun.feature.music.application.MusicQueue
import com.aritxonly.bdfun.feature.music.application.MusicTrack
import com.aritxonly.bdfun.infra.playback.MusicMediaHost
import com.aritxonly.bdfun.infra.playback.MusicPlaybackCenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow

/**
 * Music 听视频的进程级运行时。
 *
 * 为什么不能留在 Activity 的 `remember` 里：需求是「退出页面继续播」。
 * Activity 退到后台甚至被回收后，播放器与队列必须仍然由进程持有，
 * 否则一次配置变更就会把音轨断掉。
 *
 * 与视频页会话的边界：这里只有自己的播放器与队列，
 * 完全不碰 `PlaybackSessionStateHolder` / `AndroidBackgroundPlayback`。
 */
internal object MusicRuntime : MusicMediaHost {

    private var holder: MusicPlayerStateHolder? = null
    private var scope: CoroutineScope? = null
    private var dependencies: AndroidMusicDependencies? = null
    private var attachedContext: Context? = null
    private var foregroundStarted = false

    /** 当前是否已经有一个活着的播放会话。 */
    val active: MusicPlayerStateHolder? get() = holder

    fun state(context: Context): StateFlow<com.aritxonly.bdfun.feature.music.application.MusicUiState> =
        obtain(context).state

    /**
     * 取得运行时。重复调用返回同一个实例，页面重建不会重开音轨。
     *
     * 返回的 holder 还需要由页面调用 [MusicPlayerStateHolder.attachController] 才会建播放器。
     */
    fun obtain(context: Context): MusicPlayerStateHolder {
        attachedContext = context.applicationContext
        holder?.let { return it }
        val app = context.applicationContext
        val createdScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val createdDependencies = AndroidMusicDependencies(app)
        val created = MusicPlayerStateHolder(createdDependencies, createdScope)
        dependencies = createdDependencies
        scope = createdScope
        holder = created
        MusicPlaybackCenter.attach(app, this)
        return created
    }

    /** 通知栏与页面共用的依赖实例（歌词落盘、播放器工厂）。 */
    fun dependencies(context: Context): AndroidMusicDependencies {
        obtain(context)
        return checkNotNull(dependencies)
    }

    /** 启动前台服务，让进程在退到后台后还能继续播。 */
    fun startForegroundService(context: Context) {
        if (foregroundStarted) {
            MusicPlaybackCenter.publish(context.applicationContext)
            return
        }
        foregroundStarted = true
        MusicPlaybackCenter.createChannel(context.applicationContext)
        runCatching {
            ContextCompat.startForegroundService(
                context.applicationContext,
                Intent(context.applicationContext, MusicPlaybackService::class.java)
                    .setAction(MusicPlaybackCenter.ACTION_START),
            )
        }.onFailure {
            foregroundStarted = false
            com.aritxonly.bdfun.data.LogCollector.record("MUSIC", "启动后台播放服务失败: ${it.message}")
        }
    }

    /** 播放状态有变化时同步到通知与锁屏。 */
    fun publish(context: Context) {
        MusicPlaybackCenter.publish(context.applicationContext)
    }

    /**
     * 用户明确停止（通知栏关闭 / 页面无队列可播）时释放。
     *
     * 注意不要让 Activity 的普通销毁走到这里：那会把「退到后台继续听」一起干掉。
     */
    fun stop(context: Context) {
        val app = context.applicationContext
        val current = holder
        holder = null
        foregroundStarted = false
        MusicPlaybackCenter.detach()
        MusicPlaybackCenter.release(app)
        runCatching { current?.release() }
        scope?.cancel()
        scope = null
        dependencies = null
        attachedContext = null
        runCatching {
            app.stopService(Intent(app, MusicPlaybackService::class.java))
        }
    }

    /** 进程内是否有可播队列；通知服务据此决定常驻还是退出。 */
    fun hasQueue(context: Context): Boolean =
        holder?.state?.value?.queue?.tracks?.isNotEmpty() == true

    /** 当前曲目（通知用），拿不到返回 null。 */
    fun currentTrack(): MusicTrack? = holder?.state?.value?.current

    fun queue(context: Context): MusicQueue = holder?.state?.value?.queue ?: MusicQueue()

    /** 给 Activity 首次进入装队列用：已有队列时不要覆盖，避免重复进来把进度冲掉。 */
    fun hasLoadedQueue(): Boolean {
        val current = holder?.state?.value ?: return false
        return current.queue.tracks.isNotEmpty() && current.queue.index >= 0
    }

    /**
     * 当前会话是否已经在播这首歌。
     *
     * 为什么不能只看 [hasLoadedQueue]：用户从 A 退出后再从 B 点「听视频」，
     * 进程里的队列还是 A 的，于是 B 的请求被当成「重复进入」直接跳过，
     * 界面上就一直是 A。判断必须落到「同一个 bvid」上。
     */
    fun isPlaying(bvid: String): Boolean {
        if (bvid.isBlank()) return false
        val current = holder?.state?.value ?: return false
        return current.queue.tracks.isNotEmpty() && current.current?.bvid == bvid
    }

    fun savedPlayMode(context: Context): MusicPlayMode =
        MusicPlayMode.fromId(dependencies(context).readPlayMode())

    // ---------------------------------------------------------- MusicMediaHost

    override val mediaTitle: String get() = holder?.state?.value?.title.orEmpty()
    override val mediaArtist: String get() = holder?.state?.value?.author.orEmpty()
    override val mediaArtworkUrl: String? get() = holder?.state?.value?.cover?.takeIf { it.isNotBlank() }
    override val mediaSnapshot: PlaybackSnapshot
        get() = holder?.state?.value?.playback ?: PlaybackSnapshot()

    override fun mediaToggle() { holder?.toggle() }
    override fun mediaPrevious() { holder?.previous() }
    override fun mediaNext() { holder?.next() }
    override fun mediaSeekTo(positionMs: Long) { holder?.seekTo(positionMs) }

    override fun mediaOpenIntent(context: Context): android.app.PendingIntent? =
        android.app.PendingIntent.getActivity(
            context,
            0,
            Intent(context, com.aritxonly.bdfun.presentation.music.MusicActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )

    override fun mediaStop() {
        val app = attachedContext ?: return
        stop(app)
    }
}