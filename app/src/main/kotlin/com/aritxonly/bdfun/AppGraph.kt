package com.aritxonly.bdfun

import android.content.Context
import com.aritxonly.bdfun.data.BiliApi
import com.aritxonly.bdfun.data.SentHistoryStore
import com.aritxonly.bdfun.di.articleActionsRepository
import com.aritxonly.bdfun.di.articleRepository
import com.aritxonly.bdfun.di.createQrLogin
import com.aritxonly.bdfun.di.watchStatsStateHolder
import com.aritxonly.bdfun.data.SettingsStore
import com.aritxonly.bdfun.data.UserProfile
import com.aritxonly.bdfun.data.VideoItem

/**
 * 进程级单例：多 Activity 共用同一套 api / settings / 登录态 / 待打开的视频。
 */
object AppGraph {
    private var container: com.aritxonly.bdfun.di.AppContainer? = null

    internal val themePalette get() = container?.themePalette

    internal val liveReads get() = checkNotNull(container) { "AppGraph 尚未初始化" }.liveReads
    internal fun liveDanmakuConnection(scope: kotlinx.coroutines.CoroutineScope) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.liveDanmakuConnection(scope)
    internal fun createLivePlayback(context: android.content.Context) = checkNotNull(container).createLivePlayback(context)
    internal fun liveRoomState(id: Long, scope: kotlinx.coroutines.CoroutineScope,
        connection: com.aritxonly.bdfun.core.domain.LiveDanmakuConnection, playback: com.aritxonly.bdfun.core.domain.LivePlayback) =
        checkNotNull(container).liveRoomState(id, scope, connection, playback)
    val api: BiliApi get() = checkNotNull(container) { "AppGraph 尚未初始化" }.api
    // [本地新增] 视频卡片「恰饭」角标的进程级查询入口（复用空降助手仓储）；上游合并时保留。
    internal val sponsorFeedBadgeStore by lazy {
        com.aritxonly.bdfun.presentation.video.card.SponsorFeedBadgeStore(
            checkNotNull(container) { "AppGraph 尚未初始化" }.playbackTrackingRepository,
        )
    }
    val settings: SettingsStore get() = checkNotNull(container) { "AppGraph 尚未初始化" }.settings
    val sentHistory: com.aritxonly.bdfun.core.domain.SentHistoryRepository
        get() = checkNotNull(container?.sentHistory) { "AppGraph 尚未使用 Context 初始化" }

    val dynamicFeedState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.dynamicFeedState
    internal fun dynamicFeedStateFor(type: String) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.dynamicFeedStateFor(type)
    internal val bangumiRankState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.bangumiRankState
    internal fun bangumiRankBoardState(rankId: Long, oid: String, title: String) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.bangumiRankBoardState(rankId, oid, title)
    internal fun onboardingStateHolder(scope: kotlinx.coroutines.CoroutineScope, step: Int) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.onboardingStateHolder(scope, step)
    internal fun inlineVideoStateHolder(bvid: String, quality: Int) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.inlineVideoStateHolder(bvid, quality)
    internal fun inlinePlayback(context: Context, bvid: String, muted: Boolean) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.createInlinePlayback(context, bvid, muted)
    internal fun dynamicDetailStateHolder(initial: com.aritxonly.bdfun.data.FeedItem) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.dynamicDetailStateHolder(initial)
    internal fun privateChatStateHolder(session: com.aritxonly.bdfun.data.MessageSession) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.privateChatStateHolder(session)
    internal fun searchStateHolder() = checkNotNull(container) { "AppGraph 尚未初始化" }.searchStateHolder()
    internal fun messageSessionsStateHolder(pageType: Int = 1) = checkNotNull(container) { "AppGraph 尚未初始化" }.messageSessionsStateHolder(pageType)
    internal fun messageBadgeStateHolder(owner: Long?) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.messageBadgeStateHolder(owner)
    internal fun messageToolsStateHolder(tool: com.aritxonly.bdfun.feature.message.application.MessageTool) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.messageToolsStateHolder(tool)
    internal fun messageFeedStateHolder(kind: com.aritxonly.bdfun.feature.message.application.MessageFeedKind) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.messageFeedStateHolder(kind)
    internal fun settingsCdnStateHolder() = checkNotNull(container) { "AppGraph 尚未初始化" }.settingsCdnStateHolder()
    internal val recommendationOptimizer get() = checkNotNull(container).recommendationOptimizer
    internal val mineLayout get() = checkNotNull(container) { "AppGraph 尚未初始化" }.mineLayout
    internal val mineDependencies get() = checkNotNull(container) { "AppGraph 尚未初始化" }.mineDependencies
    internal val libraryDependencies get() = checkNotNull(container) { "AppGraph 尚未初始化" }.libraryDependencies
    // [本地修改] 观看与阅读统计容器转发；上游合并时保留。
    internal fun watchStatsStateHolder() = checkNotNull(container) { "AppGraph 尚未初始化" }.watchStatsStateHolder()
    // [本地修改] 专栏仓储转发；上游合并时保留。
    internal fun articleRepository() = checkNotNull(container) { "AppGraph 尚未初始化" }.articleRepository
    internal fun articleActionsRepository() = checkNotNull(container) { "AppGraph 尚未初始化" }.articleActionsRepository
    internal fun spacePageResources(mid: Long) = checkNotNull(container) { "AppGraph 尚未初始化" }.spacePageResources(mid)
    internal fun currentAutomaticCdn() = checkNotNull(container) { "AppGraph 尚未初始化" }.automaticCdn.currentService()
    internal val networkSource get() = checkNotNull(container) { "AppGraph 尚未初始化" }.networkBandwidthSource
    internal suspend fun refreshAutomaticCdn() = checkNotNull(container) { "AppGraph 尚未初始化" }.automaticCdn.refreshSelection()
    internal fun relationFeedStateHolder(mid: Long, fans: Boolean, frequent: Boolean) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.relationFeedStateHolder(mid, fans, frequent)
    internal val videoCache get() = checkNotNull(container?.videoCache) { "AppGraph 尚未使用 Context 初始化" }
    internal val loginStatus get() = checkNotNull(container) { "AppGraph 尚未初始化" }.loginStatus
    internal fun incomingVideoLinks() = com.aritxonly.bdfun.core.application.IncomingVideoLinkStateHolder(
        checkNotNull(container) { "AppGraph 尚未初始化" }.videoLinkResolver)
    internal fun createQrLogin() = checkNotNull(container) { "AppGraph 尚未初始化" }.createQrLogin()
    internal val richTextDependencies get() = checkNotNull(container) { "AppGraph 尚未初始化" }.richTextDependencies
    internal val mediaControls get() = checkNotNull(container) { "AppGraph 尚未初始化" }.mediaControls
    internal val videoActions get() = checkNotNull(container) { "AppGraph 尚未初始化" }.videoActionsRepository
    internal val recommendationActions
        get() = checkNotNull(container) { "AppGraph 尚未初始化" }.recommendationActions
    internal suspend fun blockUser(mid: Long) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.commentContentRepository.block(mid)
    internal val discDependencies get() = checkNotNull(container) { "AppGraph 尚未初始化" }.discDependencies
    internal val backgroundPlayback get() = checkNotNull(container) { "AppGraph 尚未初始化" }.backgroundPlayback
    internal val pictureInPicturePages get() = checkNotNull(container) { "AppGraph 尚未初始化" }.pictureInPicturePages
    internal fun videoPageState(scope: kotlinx.coroutines.CoroutineScope) =
        checkNotNull(container) { "AppGraph 尚未初始化" }.let {
            com.aritxonly.bdfun.ui.VideoPagePresentationState(scope, it.playbackPauses,
                it.videoReadCache.scope(), it.automaticVideoQuality, it.settings, it.videoPageDependencies)
        }
    val homeFeedState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.homeFeedState
    internal val livePageState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.livePageState
    internal val bangumiPageState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.bangumiPageState
    internal val popularPageState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.popularPageState
    internal val cinemaPageState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.cinemaPageState
    internal val cinemaRankState get() = checkNotNull(container) { "AppGraph 尚未初始化" }.cinemaRankState

    // [本地修改] Music 听视频需要读现有仓储；只加转发，不改既有成员与行为。
    internal val videoRepository get() = checkNotNull(container) { "AppGraph 尚未初始化" }.videoRepository
    internal val videoPlaybackRepository get() = checkNotNull(container) { "AppGraph 尚未初始化" }.videoPlaybackRepository
    internal val videoMetadataRepository get() = checkNotNull(container) { "AppGraph 尚未初始化" }.videoMetadataRepository
    /** Music 听视频按需拿一个独立的图书馆仓储（整夹/稍后再看队列）。 */
    internal val libraryRepository: com.aritxonly.bdfun.core.domain.LibraryRepository
        get() = com.aritxonly.bdfun.infra.bili.BiliLibraryRepository(api)
    internal val playbackPauses get() = checkNotNull(container) { "AppGraph 尚未初始化" }.playbackPauses

    /**
     * [本地修改] Music 听视频专用的缓冲会话存储。
     *
     * 与视频页共用同一份 `BufferHistoryStore` 会让音乐的「听了几秒」污染视频的
     * 缓冲学习模型（统计口径不同）。这里给一个永远读空的桩，等于固定缓冲策略。
     */
    internal val musicBufferHistory: com.aritxonly.bdfun.core.domain.buffering.BufferHistoryStore
        get() = com.aritxonly.bdfun.core.domain.buffering.EmptyBufferHistory

    /** 登录态：MainActivity 与 LoginActivity 共享，登录成功直接写这里。 */
    internal val mainTabRequests get() = checkNotNull(container) { "AppGraph 尚未初始化" }.mainTabRequests
    val session get() = checkNotNull(container) { "AppGraph 尚未初始化" }.session
    internal suspend fun refreshSession() = checkNotNull(container) { "AppGraph 尚未初始化" }.sessionController.refresh()
    internal fun logout() = checkNotNull(container) { "AppGraph 尚未初始化" }.sessionController.logout()

    /** 设置备份：字段注册表来自设置索引，登录态走 cookie jar，写回统一 flush 浮点设置。 */
    internal fun settingsBackupController(): com.aritxonly.bdfun.feature.settings.application.SettingsBackupController {
        val settings = checkNotNull(container) { "AppGraph 尚未初始化" }.settings
        return com.aritxonly.bdfun.feature.settings.application.SettingsBackupController(
            index = settings.settingsIndex,
            repository = settings,
            mineLayout = mineLayout,
            codec = com.aritxonly.bdfun.infra.storage.JsonSettingsBackupCodec(),
            session = api.sessionBackup(),
            appVersion = BuildConfig.VERSION_NAME,
            now = System::currentTimeMillis,
            flush = settings::flushSettings,
            refreshSession = { refreshSession() },
        )
    }

    @Synchronized
    fun ensure(context: Context) {
        com.aritxonly.bdfun.di.installAppImageLoader(context)
        OneTakeExit.install(context)
        if (container == null) container = com.aritxonly.bdfun.di.AppContainer.create(context)
    }
}
