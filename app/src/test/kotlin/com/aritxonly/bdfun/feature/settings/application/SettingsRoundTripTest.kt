package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.model.settings.allScrollTopPages
import com.aritxonly.bdfun.core.domain.SPONSOR_CATEGORIES
import com.aritxonly.bdfun.core.domain.SettingsRepository
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class SettingsRoundTripTest(private val case: SettingCase<*>) {
    @Test fun defaultAndNormalizedValueSurviveRecreation() = case.verify()
    companion object {
        @JvmStatic @Parameterized.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> {
            val cases = listOf(
            SettingCase("dynamicColor", false, true, { it.dynamicColor }, { s, v -> s.dynamicColor = v }),
            SettingCase("previewNoticeAcked", false, true, { it.previewNoticeAcked }, { s, v -> s.previewNoticeAcked = v }),
            SettingCase("refractionEnabled", true, false, { it.refractionEnabled }, { s, v -> s.refractionEnabled = v }),
            SettingCase("smartRefresh", true, false, { it.smartRefresh }, { s, v -> s.smartRefresh = v }),
            SettingCase("tabClickRefresh", true, false, { it.tabClickRefresh }, { s, v -> s.tabClickRefresh = v }),
            SettingCase("bottomBarRaise", false, true, { it.bottomBarRaise }, { s, v -> s.bottomBarRaise = v }),
            SettingCase("animationsEnabled", true, false, { it.animationsEnabled }, { s, v -> s.animationsEnabled = v }),
            SettingCase("predictiveBackEnabled", false, true, { it.predictiveBackEnabled }, { s, v -> s.predictiveBackEnabled = v }),
            SettingCase("danmakuEnabled", true, false, { it.danmakuEnabled }, { s, v -> s.danmakuEnabled = v }),
            SettingCase("adaptiveBuffering", false, true, { it.adaptiveBuffering }, { s, v -> s.adaptiveBuffering = v }),
            SettingCase("qualityPreference", 0, 80, { it.qualityPreference }, { s, v -> s.qualityPreference = v }),
            SettingCase("wifiQualityPreference", 0, 80, { it.wifiQualityPreference }, { s, v -> s.wifiQualityPreference = v }),
            SettingCase("cellularQualityPreference", 0, 64, { it.cellularQualityPreference }, { s, v -> s.cellularQualityPreference = v }),
            SettingCase("lowPower", false, true, { it.lowPower }, { s, v -> s.lowPower = v }),
            SettingCase("darkMode", 0, 1, { it.darkMode }, { s, v -> s.darkMode = v }),
            SettingCase("colorStyle", 0, 1, { it.colorStyle }, { s, v -> s.colorStyle = v }),
            SettingCase("interfaceStyle", 2, 0, { it.interfaceStyle }, { s, v -> s.interfaceStyle = v }),
            SettingCase("homeChannels", com.aritxonly.bdfun.core.domain.HomeChannelPolicy.defaults, setOf("recommend", "cinema"), { it.homeChannels }, { s, v -> s.homeChannels = v }),
            SettingCase("homeChannelOrder", com.aritxonly.bdfun.core.domain.HomeChannelPolicy.defaultOrder,
                com.aritxonly.bdfun.core.domain.HomeChannelPolicy.defaultOrder.reversed(),
                { it.homeChannelOrder }, { s, v -> s.homeChannelOrder = v }),
            SettingCase("dynamicFeedTabs", com.aritxonly.bdfun.core.domain.DynamicTabPolicy.defaults,
                setOf("all", "video"),
                { it.dynamicFeedTabs }, { s, v -> s.dynamicFeedTabs = v }),
            SettingCase("dynamicFeedTabOrder", com.aritxonly.bdfun.core.domain.DynamicTabPolicy.defaultOrder,
                com.aritxonly.bdfun.core.domain.DynamicTabPolicy.defaultOrder.reversed(),
                { it.dynamicFeedTabOrder }, { s, v -> s.dynamicFeedTabOrder = v }),
            SettingCase("homeCardStyle", 0, 1, { it.homeCardStyle }, { s, v -> s.homeCardStyle = v }),
            SettingCase("keepRecommendOldContent", true, false, { it.keepRecommendOldContent }, { s, v -> s.keepRecommendOldContent = v }),
            SettingCase("homeRefreshLocator", true, false, { it.homeRefreshLocator }, { s, v -> s.homeRefreshLocator = v }),
            SettingCase("refreshLocatorDurationSeconds", 5, 0, { it.refreshLocatorDurationSeconds }, { s, v -> s.refreshLocatorDurationSeconds = v }),
            SettingCase("homeRefreshUndo", true, false, { it.homeRefreshUndo }, { s, v -> s.homeRefreshUndo = v }),
            SettingCase("refreshLocatorX", 0.94f, 0.2f, { it.refreshLocatorX }, { s, v -> s.setRefreshLocatorPosition(v, s.refreshLocatorY) }),
            SettingCase("refreshLocatorY", 0.38f, 0.7f, { it.refreshLocatorY }, { s, v -> s.setRefreshLocatorPosition(s.refreshLocatorX, v) }),
            SettingCase("shadowsEnabled", true, false, { it.shadowsEnabled }, { s, v -> s.shadowsEnabled = v }),
            SettingCase("scrollTopEnabled", true, false, { it.scrollTopEnabled }, { s, v -> s.scrollTopEnabled = v }),
            SettingCase("scrollTopSide", 1, 0, { it.scrollTopSide }, { s, v -> s.scrollTopSide = v }),
            SettingCase("scrollTopPages", allScrollTopPages, setOf("home"), { it.scrollTopPages }, { s, v -> s.scrollTopPages = v }),
            SettingCase("blurEnabled", true, false, { it.blurEnabled }, { s, v -> s.blurEnabled = v }),
            SettingCase("vibrationEnabled", true, false, { it.vibrationEnabled }, { s, v -> s.vibrationEnabled = v }),
            SettingCase("danmakuScale", 1f, 1.2f, { it.danmakuScale }, { s, v -> s.danmakuScale = v }),
            SettingCase("danmakuSpeed", 1f, 1.2f, { it.danmakuSpeed }, { s, v -> s.danmakuSpeed = v }),
            SettingCase("autoRotate", true, false, { it.autoRotate }, { s, v -> s.autoRotate = v }),
            SettingCase("videoImmersiveStatusBar", false, true, { it.videoImmersiveStatusBar }, { s, v -> s.videoImmersiveStatusBar = v }),
            SettingCase("commentFontScale", 1.1f, 1.2f, { it.commentFontScale }, { s, v -> s.commentFontScale = v }),
            SettingCase("notifAsked", false, true, { it.notifAsked }, { s, v -> s.notifAsked = v }),
            SettingCase("danmakuOn", true, false, { it.danmakuOn }, { s, v -> s.danmakuOn = v }),
            SettingCase("danmakuScaleInline", 1f, 1.2f, { it.danmakuScaleInline }, { s, v -> s.danmakuScaleInline = v }),
            SettingCase("danmakuScaleFullscreen", 1f, 1.2f, { it.danmakuScaleFullscreen }, { s, v -> s.danmakuScaleFullscreen = v }),
            SettingCase("liveDanmakuScaleInline", 1f, 1.2f, { it.liveDanmakuScaleInline }, { s, v -> s.liveDanmakuScaleInline = v }),
            SettingCase("liveDanmakuScaleFullscreen", 1f, 1.2f, { it.liveDanmakuScaleFullscreen }, { s, v -> s.liveDanmakuScaleFullscreen = v }),
            SettingCase("danmakuArea", 1f, 0.7f, { it.danmakuArea }, { s, v -> s.danmakuArea = v }),
            SettingCase("danmakuSpeedPref", 1f, 1.2f, { it.danmakuSpeedPref }, { s, v -> s.danmakuSpeedPref = v }),
            SettingCase("danmakuOpacity", 1f, 0.7f, { it.danmakuOpacity }, { s, v -> s.danmakuOpacity = v }),
            SettingCase("danmakuStroke", 1.5f, 2f, { it.danmakuStroke }, { s, v -> s.danmakuStroke = v }),
            SettingCase("danmakuLowRefresh", true, false, { it.danmakuLowRefresh }, { s, v -> s.danmakuLowRefresh = v }),
            SettingCase("danmakuPortraitGuard", false, true, { it.danmakuPortraitGuard }, { s, v -> s.danmakuPortraitGuard = v }),
            SettingCase("danmakuDedupe", false, true, { it.danmakuDedupe }, { s, v -> s.danmakuDedupe = v }),
            SettingCase("danmakuSubtitleGuard", false, true, { it.danmakuSubtitleGuard }, { s, v -> s.danmakuSubtitleGuard = v }),
            SettingCase("danmakuBlockScroll", false, true, { it.danmakuBlockScroll }, { s, v -> s.danmakuBlockScroll = v }),
            SettingCase("danmakuBlockFixed", false, true, { it.danmakuBlockFixed }, { s, v -> s.danmakuBlockFixed = v }),
            SettingCase("danmakuBlockColor", false, true, { it.danmakuBlockColor }, { s, v -> s.danmakuBlockColor = v }),
            SettingCase("danmakuBlockAdvanced", false, true, { it.danmakuBlockAdvanced }, { s, v -> s.danmakuBlockAdvanced = v }),
            SettingCase("danmakuBlockCount", false, true, { it.danmakuBlockCount }, { s, v -> s.danmakuBlockCount = v }),
            SettingCase("danmakuKeywordFilter", false, true, { it.danmakuKeywordFilter }, { s, v -> s.danmakuKeywordFilter = v }),
            SettingCase("danmakuKeywords", emptySet<String>(), setOf("过滤词"), { it.danmakuKeywords }, { s, v -> s.danmakuKeywords = v }),
            SettingCase("backgroundPlay", false, true, { it.backgroundPlay }, { s, v -> s.backgroundPlay = v }),
            SettingCase("backgroundPip", false, true, { it.backgroundPip }, { s, v -> s.backgroundPip = v }),
            SettingCase("continueAfterVideoExit", false, true, { it.continueAfterVideoExit }, { s, v -> s.continueAfterVideoExit = v }),
            SettingCase("stopOnVideoPageExit", true, false, { it.stopOnVideoPageExit }, { s, v -> s.stopOnVideoPageExit = v }),
            SettingCase("showDiscAfterVideo", false, true, { it.showDiscAfterVideo }, { s, v -> s.showDiscAfterVideo = v }),
            SettingCase("exitVideoControl", 1, 0, { it.exitVideoControl }, { s, v -> s.exitVideoControl = v }),
            SettingCase("discBreathEnabled", false, true, { it.discBreathEnabled }, { s, v -> s.discBreathEnabled = v }),
            SettingCase("discBreathCoverColor", false, true, { it.discBreathCoverColor }, { s, v -> s.discBreathCoverColor = v }),
            SettingCase("autoPlay", true, false, { it.autoPlay }, { s, v -> s.autoPlay = v }),
            SettingCase("autoPlayNext", true, false, { it.autoPlayNext }, { s, v -> s.autoPlayNext = v }),
            SettingCase("loopMode", 0, 2, { it.loopMode }, { s, v -> s.loopMode = v }),
            SettingCase("dynamicAutoPlay", true, false, { it.dynamicAutoPlay }, { s, v -> s.dynamicAutoPlay = v }),
            SettingCase("dynamicAutoPlayMuted", true, false, { it.dynamicAutoPlayMuted }, { s, v -> s.dynamicAutoPlayMuted = v }),
            SettingCase("dynamicAutoPlayQuality", 64, 80, { it.dynamicAutoPlayQuality }, { s, v -> s.dynamicAutoPlayQuality = v }),
            SettingCase("homeLargeAutoPlay", false, true, { it.homeLargeAutoPlay }, { s, v -> s.homeLargeAutoPlay = v }),
            SettingCase("homeLargeAutoPlayMuted", true, false, { it.homeLargeAutoPlayMuted }, { s, v -> s.homeLargeAutoPlayMuted = v }),
            SettingCase("homeLargeAutoPlayQuality", 64, 80, { it.homeLargeAutoPlayQuality }, { s, v -> s.homeLargeAutoPlayQuality = v }),
            SettingCase("bluetoothLatencyEnabled", false, true, { it.bluetoothLatencyEnabled }, { s, v -> s.bluetoothLatencyEnabled = v }),
            SettingCase("recommendWeb", false, true, { it.recommendWeb }, { s, v -> s.recommendWeb = v }),
            SettingCase("homeHeroCarousel", true, false, { it.homeHeroCarousel }, { s, v -> s.homeHeroCarousel = v }),
            SettingCase("homeHeroCarouselAutoplay", false, true, { it.homeHeroCarouselAutoplay }, { s, v -> s.homeHeroCarouselAutoplay = v }),
            SettingCase("showIpLocation", true, false, { it.showIpLocation }, { s, v -> s.showIpLocation = v }),
            SettingCase("showViewerCount", true, false, { it.showViewerCount }, { s, v -> s.showViewerCount = v }),
            SettingCase("showHotSearch", true, false, { it.showHotSearch }, { s, v -> s.showHotSearch = v }),
SettingCase("searchHotFirst", true, false, { it.searchHotFirst }, { s, v -> s.searchHotFirst = v }),
            SettingCase("showSearchHistory", true, false, { it.showSearchHistory }, { s, v -> s.showSearchHistory = v }),
            SettingCase("showSearchDiscovery", true, false, { it.showSearchDiscovery }, { s, v -> s.showSearchDiscovery = v }),
            // [本地新增] 隐藏充电专属视频；默认关闭。
            SettingCase("hideChargeOnlyVideo", false, true, { it.hideChargeOnlyVideo }, { s, v -> s.hideChargeOnlyVideo = v }),
            // [本地新增] 视频卡片角标开关；充电默认开，合作/恰饭默认关。
            SettingCase("showVideoChargeLabel", true, false, { it.showVideoChargeLabel }, { s, v -> s.showVideoChargeLabel = v }),
            SettingCase("showVideoCooperationLabel", false, true, { it.showVideoCooperationLabel }, { s, v -> s.showVideoCooperationLabel = v }),
            SettingCase("showVideoSponsorLabel", false, true, { it.showVideoSponsorLabel }, { s, v -> s.showVideoSponsorLabel = v }),
            // [本地新增] 付费/互动/竖屏角标开关；默认关闭。
            SettingCase("showVideoExtraStatus", false, true, { it.showVideoExtraStatus }, { s, v -> s.showVideoExtraStatus = v }),
            SettingCase("autoCheckUpdate", true, false, { it.autoCheckUpdate }, { s, v -> s.autoCheckUpdate = v }),
            SettingCase("onboardingAcked", false, true, { it.onboardingAcked }, { s, v -> s.onboardingAcked = v }),
            SettingCase("termsAckedVersion", "", "saved-value", { it.termsAckedVersion }, { s, v -> s.termsAckedVersion = v }),
            SettingCase("lastSeenVersion", "", "saved-value", { it.lastSeenVersion }, { s, v -> s.lastSeenVersion = v }),
            SettingCase("splashWallpaper", "", "saved-value", { it.splashWallpaper }, { s, v -> s.splashWallpaper = v }),
            SettingCase("loudnessEq", false, true, { it.loudnessEq }, { s, v -> s.loudnessEq = v }),
            SettingCase("resumePlayback", true, false, { it.resumePlayback }, { s, v -> s.resumePlayback = v }),
            SettingCase("gestureBrightnessVolume", true, false, { it.gestureBrightnessVolume }, { s, v -> s.gestureBrightnessVolume = v }),
            SettingCase("gestureCenterFullscreen", false, true, { it.gestureCenterFullscreen }, { s, v -> s.gestureCenterFullscreen = v }),
            SettingCase("gestureBoostSwipe", false, true, { it.gestureBoostSwipe }, { s, v -> s.gestureBoostSwipe = v }),
            SettingCase("defaultPlaybackSpeed", 1f, 1.5f, { it.defaultPlaybackSpeed }, { s, v -> s.defaultPlaybackSpeed = v }),
            SettingCase("boostDefaultSpeed", 3f, 4f, { it.boostDefaultSpeed }, { s, v -> s.boostDefaultSpeed = v }),
            SettingCase("showFullscreenTime", true, false, { it.showFullscreenTime }, { s, v -> s.showFullscreenTime = v }),
            SettingCase("showFullscreenRecommendations", true, false, { it.showFullscreenRecommendations }, { s, v -> s.showFullscreenRecommendations = v }),
            SettingCase("showFullscreenActions", true, false, { it.showFullscreenActions }, { s, v -> s.showFullscreenActions = v }),
            SettingCase("showCommentCount", true, false, { it.showCommentCount }, { s, v -> s.showCommentCount = v }),
            SettingCase("commentTimestampJump", true, false, { it.commentTimestampJump }, { s, v -> s.commentTimestampJump = v }),
            SettingCase("progressBarMode", 0, 1, { it.progressBarMode }, { s, v -> s.progressBarMode = v }),
            SettingCase("sponsorSkipMode", 1, 2, { it.sponsorSkipMode }, { s, v -> s.sponsorSkipMode = v }),
            // [本地新增] 提交片段开关：默认关闭，往返覆盖与其它开关一致。
            SettingCase("sponsorSubmitEnabled", false, true, { it.sponsorSubmitEnabled }, { s, v -> s.sponsorSubmitEnabled = v }),
            SettingCase("sponsorMinimumDuration", 0, 3, { it.sponsorMinimumDuration }, { s, v -> s.sponsorMinimumDuration = v }),
            SettingCase("sponsorSkipNotice", true, false, { it.sponsorSkipNotice }, { s, v -> s.sponsorSkipNotice = v }),
            SettingCase("sponsorCategories", SPONSOR_CATEGORIES.toSet(), setOf("sponsor"), { it.sponsorCategories }, { s, v -> s.sponsorCategories = v }),
            SettingCase("hotDanmakuEnabled", true, false, { it.hotDanmakuEnabled }, { s, v -> s.hotDanmakuEnabled = v }),
            SettingCase("videoInteraction", true, false, { it.videoInteraction }, { s, v -> s.videoInteraction = v }),
            SettingCase("bluetoothLatencyMs", 100, 0, { it.bluetoothLatencyMs }, { s, v -> s.bluetoothLatencyMs = v }),
            SettingCase("sentHistoryEntry", true, false, { it.sentHistoryEntry }, { s, v -> s.sentHistoryEntry = v }),
            SettingCase("commentAiBlockEnabled", false, true, { it.commentAiBlockEnabled }, { s, v -> s.commentAiBlockEnabled = v }),
            SettingCase("commentAiBlockStrength", 2, 3, { it.commentAiBlockStrength }, { s, v -> s.commentAiBlockStrength = v }),
            SettingCase("commentAiBlockReplyMode", 0, 1, { it.commentAiBlockReplyMode }, { s, v -> s.commentAiBlockReplyMode = v }),
            SettingCase("fontScale", 1f, 1.2f, { it.fontScale }, { s, v -> s.fontScale = v }),
            SettingCase("decoderMode", 0, 1, { it.decoderMode }, { s, v -> s.decoderMode = v }),
            SettingCase("codecPreference", "auto", "avc", { it.codecPreference }, { s, v -> s.codecPreference = v }),
            SettingCase("cdnService", "base", "auto", { it.cdnService }, { s, v -> s.cdnService = v }),
            // [本地修改] 听视频界面选择：0 项目原版 / 1 Music；走独立分组但仍在同一份设置里往返。
            SettingCase("listenPlayerStyle", 0, 1, { it.listenPlayer.listenPlayerStyle }, { s, v -> s.listenPlayer.listenPlayerStyle = v }),
            // [本地修改] 听视频打开时是否自动播放；默认 true，往返后仍可读回。
            SettingCase("listenAutoPlay", true, false, { it.listenPlayer.listenAutoPlay }, { s, v -> s.listenPlayer.listenAutoPlay = v }),
            // [本地修改] 观看与阅读统计开关；默认关闭，上游合并时保留。
            SettingCase("watchStatsEnabled", false, true, { it.watchStats.watchStatsEnabled }, { s, v -> s.watchStats.watchStatsEnabled = v }),
            // [本地修改] 专栏适配五个入口开关；默认全关，上游合并时保留。
            SettingCase("articleInDynamic", false, true, { it.article.articleInDynamic }, { s, v -> s.article.articleInDynamic = v }),
            SettingCase("articleInSearch", false, true, { it.article.articleInSearch }, { s, v -> s.article.articleInSearch = v }),
            SettingCase("articleInHistory", false, true, { it.article.articleInHistory }, { s, v -> s.article.articleInHistory = v }),
            SettingCase("articleInFavorite", false, true, { it.article.articleInFavorite }, { s, v -> s.article.articleInFavorite = v }),
            SettingCase("articleInSpace", false, true, { it.article.articleInSpace }, { s, v -> s.article.articleInSpace = v }),
            SettingCase("articleCollectionNav", false, true, { it.article.articleCollectionNav }, { s, v -> s.article.articleCollectionNav = v }),
            SettingCase("articleCollectionCatalog", false, true, { it.article.articleCollectionCatalog }, { s, v -> s.article.articleCollectionCatalog = v }),
            SettingCase("articleOutline", false, true, { it.article.articleOutline }, { s, v -> s.article.articleOutline = v }),
            )
            val setters = SettingsRepository::class.java.methods
                .filter { it.name.startsWith("set") && it.parameterCount == 1 }
                .map { it.name.removePrefix("set").replaceFirstChar { c -> c.lowercaseChar() } }.toSet()
            assertEquals("每个可写设置都必须有默认值和往返测试", setters, cases.map { it.toString() }.toSet())
            return cases.map { arrayOf<Any>(it) }
        }
    }
}

class SettingCase<T>(
    private val name: String, private val default: T, private val changed: T,
    private val read: (SettingsRepository) -> T, private val write: (SettingsRepository, T) -> Unit,
) {
    override fun toString() = name
    fun verify() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val prefs = MemorySettingsPreferences()
            val first = SettingsStateHolder.create(prefs, TestHistoryCodec, scope)
            assertEquals("默认值：$name", default, read(first))
            write(first, changed)
            first.flush()
            val expected = read(first)
            assertNotEquals("写入必须生效：$name", default, expected)
            val restored = SettingsStateHolder.create(prefs, TestHistoryCodec, scope)
            assertEquals("往返：$name", expected, read(restored))
        } finally { scope.cancel() }
    }
}
