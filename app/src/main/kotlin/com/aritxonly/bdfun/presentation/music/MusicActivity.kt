// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.music

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.BdFunActivity
import com.aritxonly.bdfun.music.MusicQueueLoader
import com.aritxonly.bdfun.music.MusicRuntime
import com.aritxonly.bdfun.feature.music.presentation.MusicActions
import com.aritxonly.bdfun.feature.music.presentation.MusicNavigationActions
import com.aritxonly.bdfun.feature.music.presentation.MusicPreferenceActions
import com.aritxonly.bdfun.feature.music.presentation.MusicScreen
import com.aritxonly.bdfun.feature.music.presentation.MusicTransportActions
import com.aritxonly.bdfun.ui.TeakBareTheme
import com.aritxonly.bdfun.ui.rememberImageRequest
import com.aritxonly.teak.common.navigation.TeakMorphMenuProvider

/**
 * Music 听视频的独立页面。
 *
 * 与视频页的隔离点（这是本功能的核心约束）：
 * - **不碰播放器会话**：自己在 `MusicPlayerStateHolder` 里建纯音频播放器；
 * - **不展开视频页**：不需要 `VideoActivity`、不需要全屏、不解码视频；
 * - 进入时只调用一次公共的 `playbackPauses.pauseAll(false)` 停住旧的视频播放，
 *   不改暂停注册表本身的实现。
 */
class MusicActivity : BdFunActivity() {

    /**
     * 音乐页跟随设备方向（竖屏上图下文、横屏左右分栏），
     * 所以不套用基类的「手机锁竖屏」。
     */
    override fun applyIdleOrientation() = Unit

    /**
     * 当前页面要播放的曲目。
     *
     * 为什么不是本地 val：Activity 是 `singleTop`，从 B 视频再点「听视频」时
     * 系统不会重建页面、`onCreate` 也不会再跑，只会走 [onNewIntent]。
     * 入参必须是「可被新 Intent 替换」的状态，否则界面会一直停在 A。
     */
    private var musicRequest by mutableStateOf(MusicRequest())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 跟随设备方向：竖屏上图下文、横屏左右分栏，并自行处理配置变更。
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        // 进音乐页时停掉别的页面的播放：用户主动切过来听音乐，旧视频不该继续响。
        AppGraph.playbackPauses.pauseAll(false)
        installBackHandler()

        musicRequest = readRequest(intent)
        // 从通知栏回来时没有 bvid：只要进程里还有队列，就接着上次的会话。
        if (musicRequest.bvid.isBlank() && !MusicRuntime.hasLoadedQueue()) {
            finish()
            return
        }

        setContent {
            TeakBareTheme(settings = AppGraph.settings) { _, _ ->
                TeakMorphMenuProvider {
                    MusicActivityContent(
                        request = musicRequest,
                        onBack = { if (!dismissPanelIfAny()) finish() },
                    )
                }
            }
        }
    }

    /**
     * 页面已存在时再次点「听视频」（例如从 A 换成 B）。
     *
     * `singleTop` 下系统只投递新 Intent，不重建页面：这里必须更新 [musicRequest]，
     * 让 Compose 侧按新的 bvid 重新装队列，否则显示的仍是上一首。
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val next = readRequest(intent)
        // 通知栏点回来（没有 bvid）不改变正在播放的内容，避免把当前曲目清掉。
        if (next.bvid.isBlank()) return
        if (next == musicRequest) return
        musicRequest = next
    }

    /** 从 Intent 读出这次要播什么；字段缺失时给出空值，由调用方决定是否退出。 */
    private fun readRequest(intent: Intent?): MusicRequest = MusicRequest(
        bvid = intent?.getStringExtra(EXTRA_BVID).orEmpty(),
        cid = intent?.getLongExtra(EXTRA_CID, 0L) ?: 0L,
        title = intent?.getStringExtra(EXTRA_QUEUE_TITLE).orEmpty(),
        queueKind = intent?.getStringExtra(EXTRA_QUEUE_KIND).orEmpty(),
        folderId = intent?.getLongExtra(EXTRA_FOLDER_ID, 0L) ?: 0L,
    )

    override fun onDestroy() {
        super.onDestroy()
        // 页面销毁不释放播放器：后台播放由前台服务承接。
        // 只有用户从通知栏「关闭」或没有可播队列时才走 MusicRuntime.stop()。
    }

    /**
     * 返回键 / 侧滑手势：有二级面板时先收面板，没收的才退出页面。
     *
     * 用 OnBackPressedDispatcher 而不是 `onBackPressed()`：后者是旧 API，
     * 且预测性返回（手势跟手预览）只走 dispatcher。
     */
    private fun installBackHandler() {
        onBackPressedDispatcher.addCallback(this) {
            if (!dismissPanelIfAny()) finish()
        }
    }

    /** 有二级面板就收起并返回 true；没有返回 false，由调用方决定退出。 */
    private fun dismissPanelIfAny(): Boolean {
        val holder = MusicRuntime.active ?: return false
        if (!holder.hasOpenPanel()) return false
        holder.dismissPanel()
        return true
    }

    companion object {
        private const val EXTRA_BVID = "music_bvid"
        private const val EXTRA_CID = "music_cid"
        private const val EXTRA_QUEUE_TITLE = "music_queue_title"
        private const val EXTRA_QUEUE_KIND = "music_queue_kind"
        private const val EXTRA_FOLDER_ID = "music_folder_id"

        /** 队列来源：单曲 / 合集 / 收藏夹 / 稍后再看。 */
        const val KIND_SINGLE = "single"
        const val KIND_UGAME = "ugc_season"
        const val KIND_FOLDER = "folder"
        const val KIND_WATCH_LATER = "watch_later"

        /**
         * 从视频页「更多 / 听视频」直接进入：只带当前这一首。
         *
         * 合集场景下队列会在页面里由详情补全，所以这里不需要把整季传进来。
         */
        fun openFromVideo(context: Context, bvid: String, cid: Long = 0L) {
            context.startActivity(
                Intent(context, MusicActivity::class.java)
                    .putExtra(EXTRA_BVID, bvid)
                    .putExtra(EXTRA_CID, cid)
                    .putExtra(EXTRA_QUEUE_KIND, KIND_SINGLE),
            )
        }

        /** 从收藏夹 / 稍后再看整页进入。 */
        fun openQueue(
            context: Context,
            bvid: String,
            title: String,
            kind: String,
            cid: Long = 0L,
            folderId: Long = 0L,
        ) {
            context.startActivity(
                Intent(context, MusicActivity::class.java)
                    .putExtra(EXTRA_BVID, bvid)
                    .putExtra(EXTRA_CID, cid)
                    .putExtra(EXTRA_QUEUE_TITLE, title)
                    .putExtra(EXTRA_QUEUE_KIND, kind)
                    .putExtra(EXTRA_FOLDER_ID, folderId),
            )
        }
    }
}

@Composable
private fun MusicActivityContent(
    request: MusicRequest,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val appContext = context.applicationContext
    val holder = remember { MusicRuntime.obtain(appContext).also { it.attachController() } }
    val dependencies = remember { MusicRuntime.dependencies(appContext) }
    val state by holder.state.collectAsState()

    // 首次进入装队列：单曲先只放这一首，合集/收藏夹要等详情/列表回来再补。
    // 从通知栏回来（bvid 为空）或「已经在播同一个视频」时不重装，避免把进度冲掉。
    // 关键：判断依据是 bvid 而不是「有没有队列」——否则从 A 换成 B 时会直接跳过。
    LaunchedEffect(request.bvid, request.cid, request.queueKind, request.folderId) {
        if (request.bvid.isNotBlank() && !MusicRuntime.isPlaying(request.bvid)) {
            MusicQueueLoader.load(
                holder, dependencies, request.bvid, request.cid,
                request.title, request.queueKind, request.folderId,
            )
        }
    }

    // 播放状态变化同步到通知与锁屏；真正开始播放时才拉起前台服务。
    LaunchedEffect(holder) {
        holder.state.collect { snapshot ->
            MusicRuntime.publish(context)
            if (snapshot.playing) MusicRuntime.startForegroundService(context)
        }
    }

    // 本地 LRC 导入：系统文件选择器 -> 读文本 -> 按当前 cid 落盘。
    // 用 OpenDocument 并同时声明两类 MIME：`.lrc` 在各机型上被识别成 text/plain 或
    // application/octet-stream 的都有，只给 text/* 会让一半设备的文件灰掉选不到。
    // 内容立刻复制到自己的目录，所以不申请持久化 uri 权限。
    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (raw.isNullOrBlank()) {
            holder.showError("这个文件读不出来")
        } else {
            holder.importLocalLyrics(raw)
        }
    }

    MusicScreen(
        state = state,
        actions = remember(holder, onBack, lrcPicker) {
            musicActions(holder, onBack) { lrcPicker.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) }
        },
        cover = { url, modifier ->
            AsyncImage(
                model = rememberImageRequest(url),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier.background(Color(0xFF1B1D24)),
            )
        },
        statusChip = if (state.sleepRemainingMs > 0L) {
            com.aritxonly.bdfun.feature.music.application.sleepTimerLabel(state.sleepRemainingMs)
        } else {
            null
        },
    )
}

/**
 * 一次「打开听视频」的入参快照。
 *
 * 单独成类是为了让 [MusicActivity.onNewIntent] 能做整体比较：
 * 同一个视频重复进入时不重装队列（保留进度），换成别的视频时必须重装。
 */
private data class MusicRequest(
    val bvid: String = "",
    val cid: Long = 0L,
    val title: String = "",
    val queueKind: String = "",
    val folderId: Long = 0L,
)

/** 页面动作装配：从 Composable 里抽出来，一是守住函数行数门槛，二是动作本身与组合无关。 */
private fun musicActions(
    holder: com.aritxonly.bdfun.feature.music.application.MusicPlayerStateHolder,
    onBack: () -> Unit,
    onImportLyrics: () -> Unit,
): MusicActions = MusicActions(
    transport = MusicTransportActions(
        onPlayPause = holder::toggle,
        onPrevious = holder::previous,
        onNext = holder::next,
        onSeek = holder::seekTo,
        onVolumeChange = holder::setVolume,
    ),
    navigation = MusicNavigationActions(
        onBack = onBack,
        onPageSelected = holder::setPage,
        onOpenQueue = { holder.showQueue(true) },
        onCloseQueue = { holder.showQueue(false) },
        onSelectTrack = holder::playAt,
        onOpenMore = { holder.showMore(true) },
        onCloseMore = { holder.showMore(false) },
    ),
    preferences = MusicPreferenceActions(
        onCyclePlayMode = holder::cyclePlayMode,
        onSetPlayMode = holder::setPlayMode,
        onLyricsOffsetStep = holder::shiftLyricsOffset,
        onSearchOnlineLyrics = { holder.searchOnlineLyrics() },
        onImportLocalLyrics = onImportLyrics,
        onToggleTranslation = holder::setLyricsTranslation,
        onSetSleepTimer = holder::setSleepTimer,
        onSetAutoPlay = holder::setAutoPlay,
    ),
)