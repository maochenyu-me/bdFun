package com.aritxonly.bdfun.feature.settings.presentation

import com.aritxonly.bdfun.core.domain.SettingsRepository
import com.aritxonly.bdfun.feature.settings.application.SettingsStateHolder
import com.aritxonly.teak.common.chrome.TeakMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel

/** 逐字段 Compose 投影，只持有应用层控制器；Android 存储在启动层创建。
 * 每个契约字段显式投影，新增字段漏接时让编译器报错，不能回退成不参与观察的直接委托。
 */
open class SettingsBindings internal constructor(
    private val scope: CoroutineScope, private val controller: SettingsStateHolder,
) : SettingsRepository, AutoCloseable {
    val repository: SettingsRepository get() = controller
    override val appearance: com.aritxonly.bdfun.core.domain.AppearanceSettings get() = this
    override val playback: com.aritxonly.bdfun.core.domain.PlaybackSettings get() = this
    // [本地修改] 听视频界面选择的独立分组投影；上游合并时保留。
    override val listenPlayer: com.aritxonly.bdfun.core.domain.ListenPlayerSettings get() = this
    override val danmaku: com.aritxonly.bdfun.core.domain.DanmakuSettings get() = this
    override val message: com.aritxonly.bdfun.core.domain.MessageSettings get() = this
    override val general: com.aritxonly.bdfun.core.domain.GeneralSettings get() = this
    // [本地修改] 观看与阅读统计开关的分组访问器；上游合并时保留。
    override val watchStats: com.aritxonly.bdfun.core.domain.WatchStatsSettings get() = this
    // [本地修改] 专栏适配开关的分组访问器；上游合并时保留。
    override val article: com.aritxonly.bdfun.core.domain.ArticleSettings get() = this
    val state get() = controller.state
    private val projection = SettingsPresentationStateHolder(scope, state) { TeakMotion.enabled = controller.animationsEnabled }
    override var dynamicColor: Boolean by projection.property("dynamicColorState", { controller.dynamicColor }, { controller.dynamicColor = it })
    override var previewNoticeAcked: Boolean by projection.property("previewAckState", { controller.previewNoticeAcked }, { controller.previewNoticeAcked = it })
    override var refractionEnabled: Boolean by projection.property("refractionState", { controller.refractionEnabled }, { controller.refractionEnabled = it })
    override var smartRefresh: Boolean by projection.property("smartRefreshState", { controller.smartRefresh }, { controller.smartRefresh = it })
    override var tabClickRefresh: Boolean by projection.property("tabClickRefreshState", { controller.tabClickRefresh }, { controller.tabClickRefresh = it })
    override var bottomBarRaise: Boolean by projection.property("bottomBarRaiseState", { controller.bottomBarRaise }, { controller.bottomBarRaise = it })
    override var animationsEnabled: Boolean by projection.property("animationsEnabledState", { controller.animationsEnabled }, { controller.animationsEnabled = it })
    override var predictiveBackEnabled: Boolean by projection.property("predictiveBackEnabledState", { controller.predictiveBackEnabled }, { controller.predictiveBackEnabled = it })
    override var danmakuEnabled: Boolean by projection.property("danmakuState", { controller.danmakuEnabled }, { controller.danmakuEnabled = it })
    override var qualityPreference: Int by projection.property("qualityState", { controller.qualityPreference }, { controller.qualityPreference = it })
    override var wifiQualityPreference: Int by projection.property("wifiQualityState", { controller.wifiQualityPreference }, { controller.wifiQualityPreference = it })
    override var cellularQualityPreference: Int by projection.property("cellularQualityState", { controller.cellularQualityPreference }, { controller.cellularQualityPreference = it })
    override var lowPower: Boolean by projection.property("lowPowerState", { controller.lowPower }, { controller.lowPower = it })
    override var darkMode: Int by projection.property("darkModeState", { controller.darkMode }, { controller.darkMode = it })
    override var colorStyle: Int by projection.property("colorStyleState", { controller.colorStyle }, { controller.colorStyle = it })
    override var interfaceStyle: Int by projection.property("interfaceStyleState", { controller.interfaceStyle }, { controller.interfaceStyle = it })
    override var homeChannels: Set<String> by projection.property("homeChannelsState", { controller.homeChannels }, { controller.homeChannels = it })
    override var homeChannelOrder: List<String> by projection.property(
        "homeChannelOrderState",
        { controller.homeChannelOrder },
        { controller.homeChannelOrder = it },
    )
    override var dynamicFeedTabs: Set<String> by projection.property(
        "dynamicFeedTabsState",
        { controller.dynamicFeedTabs },
        { controller.dynamicFeedTabs = it },
    )
    override var dynamicFeedTabOrder: List<String> by projection.property(
        "dynamicFeedTabOrderState",
        { controller.dynamicFeedTabOrder },
        { controller.dynamicFeedTabOrder = it },
    )
    override var homeCardStyle: Int by projection.property("homeCardStyleState", { controller.homeCardStyle }, { controller.homeCardStyle = it })
    override var shadowsEnabled: Boolean by projection.property("shadowsState", { controller.shadowsEnabled }, { controller.shadowsEnabled = it })
    override var scrollTopEnabled: Boolean by projection.property("scrollTopEnabledState", { controller.scrollTopEnabled }, { controller.scrollTopEnabled = it })
    override var scrollTopSide: Int by projection.property("scrollTopSideState", { controller.scrollTopSide }, { controller.scrollTopSide = it })
    override var scrollTopPages: Set<String> by projection.property("scrollTopPagesState", { controller.scrollTopPages }, { controller.scrollTopPages = it })
    override var blurEnabled: Boolean by projection.property("blurState", { controller.blurEnabled }, { controller.blurEnabled = it })
    override var vibrationEnabled: Boolean by projection.property("vibrationState", { controller.vibrationEnabled }, { controller.vibrationEnabled = it })
    override var danmakuScale: Float by projection.property("danmakuScaleState", { controller.danmakuScale }, { controller.danmakuScale = it })
    override var danmakuSpeed: Float by projection.property("danmakuSpeedState", { controller.danmakuSpeed }, { controller.danmakuSpeed = it })
    override var autoRotate: Boolean by projection.property("autoRotateState", { controller.autoRotate }, { controller.autoRotate = it })
    override var videoImmersiveStatusBar: Boolean by projection.property("immersiveStatusState", { controller.videoImmersiveStatusBar }, { controller.videoImmersiveStatusBar = it })
    override var commentFontScale: Float by projection.property("commentFontScaleState", { controller.commentFontScale }, { controller.commentFontScale = it })
    override var notifAsked: Boolean by projection.property("notifAskedState", { controller.notifAsked }, { controller.notifAsked = it })
    override var danmakuOn: Boolean by projection.property("dmOnState", { controller.danmakuOn }, { controller.danmakuOn = it })
    override var danmakuScaleInline: Float by projection.property("dmScaleInlineState", { controller.danmakuScaleInline }, { controller.danmakuScaleInline = it })
    override var danmakuScaleFullscreen: Float by projection.property("dmScaleFullscreenState", { controller.danmakuScaleFullscreen }, { controller.danmakuScaleFullscreen = it })
    override var danmakuArea: Float by projection.property("dmAreaState", { controller.danmakuArea }, { controller.danmakuArea = it })
    override var danmakuSpeedPref: Float by projection.property("dmSpeedState", { controller.danmakuSpeedPref }, { controller.danmakuSpeedPref = it })
    override var danmakuOpacity: Float by projection.property("dmAlphaState", { controller.danmakuOpacity }, { controller.danmakuOpacity = it })
    override var danmakuStroke: Float by projection.property("dmStrokeState", { controller.danmakuStroke }, { controller.danmakuStroke = it })
    override var danmakuLowRefresh: Boolean by projection.property("dmLowRefreshState", { controller.danmakuLowRefresh }, { controller.danmakuLowRefresh = it })
    override var danmakuPortraitGuard: Boolean by projection.property("dmPortraitGuardState", { controller.danmakuPortraitGuard }, { controller.danmakuPortraitGuard = it })
    override var danmakuDedupe: Boolean by projection.property("dmDedupeState", { controller.danmakuDedupe }, { controller.danmakuDedupe = it })
    override var danmakuSubtitleGuard: Boolean by projection.property("dmSubtitleGuardState", { controller.danmakuSubtitleGuard }, { controller.danmakuSubtitleGuard = it })
    override var danmakuBlockScroll: Boolean by projection.property("dmBlockScrollState", { controller.danmakuBlockScroll }, { controller.danmakuBlockScroll = it })
    override var danmakuBlockFixed: Boolean by projection.property("dmBlockFixedState", { controller.danmakuBlockFixed }, { controller.danmakuBlockFixed = it })
    override var danmakuBlockColor: Boolean by projection.property("dmBlockColorState", { controller.danmakuBlockColor }, { controller.danmakuBlockColor = it })
    override var danmakuBlockAdvanced: Boolean by projection.property("dmBlockAdvancedState", { controller.danmakuBlockAdvanced }, { controller.danmakuBlockAdvanced = it })
    override var danmakuBlockCount: Boolean by projection.property("dmBlockCountState", { controller.danmakuBlockCount }, { controller.danmakuBlockCount = it })
    override var danmakuKeywordFilter: Boolean by projection.property("dmKeywordFilterState", { controller.danmakuKeywordFilter }, { controller.danmakuKeywordFilter = it })
    override var danmakuKeywords: Set<String> by projection.property("dmKeywordsState", { controller.danmakuKeywords }, { controller.danmakuKeywords = it })
    override var videoInteraction: Boolean by projection.property("videoInteractionState", { controller.videoInteraction }, { controller.videoInteraction = it })
    override var backgroundPlay: Boolean by projection.property("backgroundPlayState", { controller.backgroundPlay }, { controller.backgroundPlay = it })
    override var stopOnVideoPageExit: Boolean by projection.property("showDiscAfterVideoState", { !controller.showDiscAfterVideo }, { controller.showDiscAfterVideo = !it })
    override var showDiscAfterVideo: Boolean by projection.property("showDiscAfterVideoState", { controller.showDiscAfterVideo }, { controller.showDiscAfterVideo = it })
    override var exitVideoControl: Int by projection.property("exitVideoControlState", { controller.exitVideoControl }, { controller.exitVideoControl = it })
    override var discBreathEnabled: Boolean by projection.property("discBreathEnabledState", { controller.discBreathEnabled }, { controller.discBreathEnabled = it })
    override var discBreathCoverColor: Boolean by projection.property("discBreathCoverColorState", { controller.discBreathCoverColor }, { controller.discBreathCoverColor = it })
    override var autoPlay: Boolean by projection.property("autoPlayState", { controller.autoPlay }, { controller.autoPlay = it })
    override var autoPlayNext: Boolean by projection.property("autoPlayNextState", { controller.autoPlayNext }, { controller.autoPlayNext = it })
    override var loopMode: Int by projection.property("loopModeState", { controller.loopMode }, { controller.loopMode = it })
    override var dynamicAutoPlay: Boolean by projection.property("dynamicAutoPlayState", { controller.dynamicAutoPlay }, { controller.dynamicAutoPlay = it })
    override var dynamicAutoPlayMuted: Boolean by projection.property("dynamicAutoPlayMutedState", { controller.dynamicAutoPlayMuted }, { controller.dynamicAutoPlayMuted = it })
    override var dynamicAutoPlayQuality: Int by projection.property("dynamicAutoPlayQualityState", { controller.dynamicAutoPlayQuality }, { controller.dynamicAutoPlayQuality = it })
    override var homeLargeAutoPlay: Boolean by projection.property("homeLargeAutoPlayState", { controller.homeLargeAutoPlay }, { controller.homeLargeAutoPlay = it })
    override var homeLargeAutoPlayMuted: Boolean by projection.property("homeLargeAutoPlayMutedState", { controller.homeLargeAutoPlayMuted }, { controller.homeLargeAutoPlayMuted = it })
    override var homeLargeAutoPlayQuality: Int by projection.property("homeLargeAutoPlayQualityState", { controller.homeLargeAutoPlayQuality }, { controller.homeLargeAutoPlayQuality = it })
    override var bluetoothLatencyEnabled: Boolean by projection.property("btLatencyEnabledState", { controller.bluetoothLatencyEnabled }, { controller.bluetoothLatencyEnabled = it })
    override var recommendWeb: Boolean by projection.property("recommendWebState", { controller.recommendWeb }, { controller.recommendWeb = it })
    override var homeHeroCarousel: Boolean by projection.property("homeHeroCarouselState", { controller.homeHeroCarousel }, { controller.homeHeroCarousel = it })
    override var homeHeroCarouselAutoplay: Boolean by projection.property("homeHeroCarouselAutoplayState", { controller.homeHeroCarouselAutoplay }, { controller.homeHeroCarouselAutoplay = it })
    override var keepRecommendOldContent: Boolean by projection.property("keepRecommendOldContentState", { controller.keepRecommendOldContent }, { controller.keepRecommendOldContent = it })
    override var homeRefreshLocator: Boolean by projection.property("homeRefreshLocatorState", { controller.homeRefreshLocator }, { controller.homeRefreshLocator = it })
    override var refreshLocatorDurationSeconds: Int by projection.property("refreshLocatorDurationState", { controller.refreshLocatorDurationSeconds }, { controller.refreshLocatorDurationSeconds = it })
    override var homeRefreshUndo: Boolean by projection.property("homeRefreshUndoState", { controller.homeRefreshUndo }, { controller.homeRefreshUndo = it })
    override var refreshLocatorX: Float by projection.property("refreshLocatorXState", { controller.refreshLocatorX }, { controller.refreshLocatorX = it })
    override var refreshLocatorY: Float by projection.property("refreshLocatorYState", { controller.refreshLocatorY }, { controller.refreshLocatorY = it })
    override fun setRefreshLocatorPosition(x: Float, y: Float) { controller.setRefreshLocatorPosition(x, y); projection.refresh() }
    override var showIpLocation: Boolean by projection.property("showIpLocationState", { controller.showIpLocation }, { controller.showIpLocation = it })
    override var showViewerCount: Boolean by projection.property("showViewerCountState", { controller.showViewerCount }, { controller.showViewerCount = it })
    override var showHotSearch: Boolean by projection.property("showHotSearchState", { controller.showHotSearch }, { controller.showHotSearch = it })
override var searchHotFirst: Boolean by projection.property("searchHotFirstState", { controller.searchHotFirst }, { controller.searchHotFirst = it })
    override var showSearchHistory: Boolean by projection.property("showSearchHistoryState", { controller.showSearchHistory }, { controller.showSearchHistory = it })
    override var showSearchDiscovery: Boolean by projection.property("showSearchDiscoveryState", { controller.showSearchDiscovery }, { controller.showSearchDiscovery = it })
    // [本地新增] 隐藏充电专属视频；上游合并时保留。
    override var hideChargeOnlyVideo: Boolean by projection.property("hideChargeOnlyVideoState", { controller.hideChargeOnlyVideo }, { controller.hideChargeOnlyVideo = it })
    // [本地新增] 视频卡片封面角标开关；上游合并时保留。
    override var showVideoChargeLabel: Boolean by projection.property("showVideoChargeLabelState", { controller.showVideoChargeLabel }, { controller.showVideoChargeLabel = it })
    override var showVideoCooperationLabel: Boolean by projection.property("showVideoCooperationLabelState", { controller.showVideoCooperationLabel }, { controller.showVideoCooperationLabel = it })
    override var showVideoSponsorLabel: Boolean by projection.property("showVideoSponsorLabelState", { controller.showVideoSponsorLabel }, { controller.showVideoSponsorLabel = it })
    override var showVideoExtraStatus: Boolean by projection.property("showVideoExtraStatusState", { controller.showVideoExtraStatus }, { controller.showVideoExtraStatus = it })
    override var autoCheckUpdate: Boolean by projection.property("autoCheckUpdateState", { controller.autoCheckUpdate }, { controller.autoCheckUpdate = it })
    override var onboardingAcked: Boolean by projection.property("onboardingAcked", { controller.onboardingAcked }, { controller.onboardingAcked = it })
    override var termsAckedVersion: String by projection.property("termsAckedVersionState", { controller.termsAckedVersion }, { controller.termsAckedVersion = it })
    override var lastSeenVersion: String by projection.property("lastSeenVersionState", { controller.lastSeenVersion }, { controller.lastSeenVersion = it })
    override var splashWallpaper: String by projection.property("splashWallpaperState", { controller.splashWallpaper }, { controller.splashWallpaper = it })
    override var loudnessEq: Boolean by projection.property("loudnessEqState", { controller.loudnessEq }, { controller.loudnessEq = it })
    override var resumePlayback: Boolean by projection.property("resumePlaybackState", { controller.resumePlayback }, { controller.resumePlayback = it })
    override var backgroundPip: Boolean by projection.property("backgroundPipState", { controller.backgroundPip }, { controller.backgroundPip = it })
    override var continueAfterVideoExit: Boolean by projection.property("showDiscAfterVideoState", { controller.showDiscAfterVideo }, { controller.showDiscAfterVideo = it })
    override var gestureBrightnessVolume: Boolean by projection.property("gestureBrightnessVolumeState", { controller.gestureBrightnessVolume }, { controller.gestureBrightnessVolume = it })
    override var gestureCenterFullscreen: Boolean by projection.property("gestureCenterFullscreenState", { controller.gestureCenterFullscreen }, { controller.gestureCenterFullscreen = it })
    override var gestureBoostSwipe: Boolean by projection.property("gestureBoostSwipeState", { controller.gestureBoostSwipe }, { controller.gestureBoostSwipe = it })
    override var defaultPlaybackSpeed: Float by projection.property("defaultPlaybackSpeedState", { controller.defaultPlaybackSpeed }, { controller.defaultPlaybackSpeed = it })
    override var boostDefaultSpeed: Float by projection.property("boostDefaultSpeedState", { controller.boostDefaultSpeed }, { controller.boostDefaultSpeed = it })
    override var showFullscreenTime: Boolean by projection.property("showFullscreenTimeState", { controller.showFullscreenTime }, { controller.showFullscreenTime = it })
    override var showFullscreenRecommendations: Boolean by projection.property("showFullscreenRecommendationsState", { controller.showFullscreenRecommendations }, { controller.showFullscreenRecommendations = it })
    override var showFullscreenActions: Boolean by projection.property("showFullscreenActionsState", { controller.showFullscreenActions }, { controller.showFullscreenActions = it })
    override var showCommentCount: Boolean by projection.property("showCommentCountState", { controller.showCommentCount }, { controller.showCommentCount = it })
    override var commentTimestampJump: Boolean by projection.property("commentTimestampJumpState", { controller.commentTimestampJump }, { controller.commentTimestampJump = it })
    override var progressBarMode: Int by projection.property("progressBarModeState", { controller.progressBarMode }, { controller.progressBarMode = it })
    // [本地修改] 空降助手提交开关只投影设置状态，不影响片段查询/跳过。
    override var sponsorSubmitEnabled: Boolean by projection.property("sponsorSubmitEnabledState", { controller.sponsorSubmitEnabled }, { controller.sponsorSubmitEnabled = it })
    override var sponsorSkipMode: Int by projection.property("sponsorSkipModeState", { controller.sponsorSkipMode }, { controller.sponsorSkipMode = it })
    override var sponsorMinimumDuration: Int by projection.property("sponsorMinimumDurationState", { controller.sponsorMinimumDuration }, { controller.sponsorMinimumDuration = it })
    override var sponsorSkipNotice: Boolean by projection.property("sponsorSkipNoticeState", { controller.sponsorSkipNotice }, { controller.sponsorSkipNotice = it })
    override var sponsorCategories: Set<String> by projection.property("sponsorCategoriesState", { controller.sponsorCategories }, { controller.sponsorCategories = it })
    override var hotDanmakuEnabled: Boolean by projection.property("hotDanmakuState", { controller.hotDanmakuEnabled }, { controller.hotDanmakuEnabled = it })
    override var bluetoothLatencyMs: Int by projection.property("btLatencyMsState", { controller.bluetoothLatencyMs }, { controller.bluetoothLatencyMs = it })
    override var sentHistoryEntry: Boolean by projection.property("sentHistoryEntryState", { controller.sentHistoryEntry }, { controller.sentHistoryEntry = it })
    override var commentAiBlockEnabled: Boolean by projection.property("commentAiBlockEnabledState", { controller.commentAiBlockEnabled }, { controller.commentAiBlockEnabled = it })
    override var commentAiBlockStrength: Int by projection.property("commentAiBlockStrengthState", { controller.commentAiBlockStrength }, { controller.commentAiBlockStrength = it })
    override var commentAiBlockReplyMode: Int by projection.property("commentAiBlockReplyModeState", { controller.commentAiBlockReplyMode }, { controller.commentAiBlockReplyMode = it })
    override var liveDanmakuScaleInline: Float by projection.property("liveDmScaleInlineState", { controller.liveDanmakuScaleInline }, { controller.liveDanmakuScaleInline = it })
    override var liveDanmakuScaleFullscreen: Float by projection.property("liveDmScaleFullscreenState", { controller.liveDanmakuScaleFullscreen }, { controller.liveDanmakuScaleFullscreen = it })
    override var fontScale: Float by projection.property("fontScaleState", { controller.fontScale }, { controller.fontScale = it })
    override var adaptiveBuffering: Boolean by projection.property("adaptiveBufferingState", { controller.adaptiveBuffering }, { controller.adaptiveBuffering = it })
    override var decoderMode: Int by projection.property("decoderState", { controller.decoderMode }, { controller.decoderMode = it })
    override var codecPreference: String by projection.property("codecPreferenceState", { controller.codecPreference }, { controller.codecPreference = it })
    override var cdnService: String by projection.property("cdnServiceState", { controller.cdnService }, { controller.cdnService = it })
    override var listenPlayerStyle: Int by projection.property(
        "listenPlayerStyleState",
        { controller.listenPlayerStyle },
        { controller.listenPlayerStyle = it },
    )
    // [本地修改] 进入 Music 页是否自动播放；上游合并时保留。
    override var listenAutoPlay: Boolean by projection.property(
        "listenAutoPlayState",
        { controller.listenAutoPlay },
        { controller.listenAutoPlay = it },
    )
    // [本地修改] 观看与阅读统计开关；上游合并时保留。
    override var watchStatsEnabled: Boolean by projection.property("watchStatsEnabledState", { controller.watchStatsEnabled }, { controller.watchStatsEnabled = it })
    // [本地修改] 专栏适配五个入口开关的 Compose 投影；上游合并时保留。
    override var articleInDynamic: Boolean by projection.property("articleInDynamicState", { controller.articleInDynamic }, { controller.articleInDynamic = it })
    override var articleInSearch: Boolean by projection.property("articleInSearchState", { controller.articleInSearch }, { controller.articleInSearch = it })
    override var articleInHistory: Boolean by projection.property("articleInHistoryState", { controller.articleInHistory }, { controller.articleInHistory = it })
    override var articleInFavorite: Boolean by projection.property("articleInFavoriteState", { controller.articleInFavorite }, { controller.articleInFavorite = it })
    override var articleInSpace: Boolean by projection.property("articleInSpaceState", { controller.articleInSpace }, { controller.articleInSpace = it })
    // [本地修改] 文集上下篇导航开关投影；上游合并时保留。
    override var articleCollectionNav: Boolean by projection.property("articleCollectionNavState", { controller.articleCollectionNav }, { controller.articleCollectionNav = it })
    // [本地新增] 文集目录 / 正文大纲开关投影。
    override var articleCollectionCatalog: Boolean by projection.property("articleCollectionCatalogState", { controller.articleCollectionCatalog }, { controller.articleCollectionCatalog = it })
    override var articleOutline: Boolean by projection.property("articleOutlineState", { controller.articleOutline }, { controller.articleOutline = it })
    override val searchHistory: List<String> by projection.readOnly("searchHistory") { controller.searchHistory }
    override fun isScrollTopPageEnabled(page: String): Boolean = controller.isScrollTopPageEnabled(page)
    override fun setScrollTopPageEnabled(page: String, enabled: Boolean) { controller.setScrollTopPageEnabled(page, enabled); projection.refresh() }
    override fun prepareBlurSession() { controller.prepareBlurSession(); projection.refresh() }
    override fun markBlurSessionHealthy() { controller.markBlurSessionHealthy(); projection.refresh() }
    override fun addSearchHistory(keyword: String) { controller.addSearchHistory(keyword); projection.refresh() }
    override fun clearSearchHistory() { controller.clearSearchHistory(); projection.refresh() }
    override fun removeSearchHistory(keywords: Collection<String>) { controller.removeSearchHistory(keywords); projection.refresh() }
    override fun searchHistory(scope: String): List<String> = controller.searchHistory(scope)
    override fun addSearchHistory(scope: String, keyword: String) { controller.addSearchHistory(scope, keyword); projection.refresh() }
    override fun clearSearchHistory(scope: String) { controller.clearSearchHistory(scope); projection.refresh() }
    /** 批量写入（备份导入）后立刻落盘浮点设置：250ms 合并窗口里的值否则可能丢。 */
    internal fun flushSettings() { controller.flush() }

    override fun close() { controller.flush(); scope.cancel() }
}
