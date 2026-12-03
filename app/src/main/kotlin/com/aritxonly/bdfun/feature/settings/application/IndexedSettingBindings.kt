package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SPONSOR_CATEGORIES
import com.aritxonly.bdfun.core.domain.SettingsRepository
import com.aritxonly.bdfun.core.model.settings.SettingValue

internal data class IndexedSettingBinding(val read: () -> SettingValue, val write: (SettingValue) -> Unit)

/** 保留原控制器的约束和通知；动作与独立存储不伪装为 settings 偏好。 */
internal fun indexedSettingBindings(repository: SettingsRepository): Map<String, IndexedSettingBinding> =
    appearanceBindings(repository) + playbackBindings(repository) + otherBindings(repository)

private fun appearanceBindings(repository: SettingsRepository) = mapOf(
    "home_card_style" to IndexedSettingBinding({ SettingValue.Number(repository.appearance.homeCardStyle) },
        { repository.appearance.homeCardStyle = (it as SettingValue.Number).value }),
    "dark_mode" to IndexedSettingBinding({ SettingValue.Number(repository.appearance.darkMode) },
        { repository.appearance.darkMode = (it as SettingValue.Number).value }),
    "color_style" to IndexedSettingBinding({ SettingValue.Number(repository.appearance.colorStyle) },
        { repository.appearance.colorStyle = (it as SettingValue.Number).value }),
    "interface_style" to IndexedSettingBinding({ SettingValue.Number(repository.appearance.interfaceStyle) },
        { repository.appearance.interfaceStyle = (it as SettingValue.Number).value }),
    "blur" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.blurEnabled) },
        { repository.appearance.blurEnabled = (it as SettingValue.Flag).value }),
    "vibration" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.vibrationEnabled) },
        { repository.appearance.vibrationEnabled = (it as SettingValue.Flag).value }),
    "animations_enabled" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.animationsEnabled) },
        { repository.appearance.animationsEnabled = (it as SettingValue.Flag).value }),
    "tab_click_refresh" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.tabClickRefresh) },
        { repository.appearance.tabClickRefresh = (it as SettingValue.Flag).value }),
    "predictive_back" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.predictiveBackEnabled) },
        { repository.appearance.predictiveBackEnabled = (it as SettingValue.Flag).value }),
    "bottom_bar_raise" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.bottomBarRaise) },
        { repository.appearance.bottomBarRaise = (it as SettingValue.Flag).value }),
    "scroll_top_enabled" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.scrollTopEnabled) },
        { repository.appearance.scrollTopEnabled = (it as SettingValue.Flag).value }),
    "scroll_top_side" to IndexedSettingBinding({ SettingValue.Number(repository.appearance.scrollTopSide) },
        { repository.appearance.scrollTopSide = (it as SettingValue.Number).value }),
    "font_scale" to IndexedSettingBinding({ SettingValue.Decimal(repository.appearance.fontScale) },
        { repository.appearance.fontScale = (it as SettingValue.Decimal).value }),
    "scroll_top_pages" to IndexedSettingBinding({ SettingValue.TextSet(repository.appearance.scrollTopPages) },
        { repository.appearance.scrollTopPages = (it as SettingValue.TextSet).value }),
    // [本地修改] 首页大卡自动播放属于外观设置，原误放在 playbackBindings；上游合并时保留。
    "home_large_auto_play" to IndexedSettingBinding({ SettingValue.Flag(repository.appearance.homeLargeAutoPlay) },
        { repository.appearance.homeLargeAutoPlay = (it as SettingValue.Flag).value }),
    "home_large_auto_play_quality" to IndexedSettingBinding({ SettingValue.Number(repository.appearance.homeLargeAutoPlayQuality) },
        { repository.appearance.homeLargeAutoPlayQuality = (it as SettingValue.Number).value }),
)

private fun playbackBindings(repository: SettingsRepository) = playbackMappings(repository) + mapOf(
    "sponsor_submit_enabled" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.sponsorSubmitEnabled) },
        { repository.playback.sponsorSubmitEnabled = (it as SettingValue.Flag).value }),
) + sponsorCategoryBindings(repository)

private fun playbackMappings(repository: SettingsRepository) = mapOf(
    "show_disc_after_video" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.showDiscAfterVideo) },
        { repository.playback.showDiscAfterVideo = (it as SettingValue.Flag).value }),
    "background_pip" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.backgroundPip) },
        { repository.playback.backgroundPip = (it as SettingValue.Flag).value }),
    "exit_video_control" to IndexedSettingBinding({ SettingValue.Number(repository.playback.exitVideoControl) },
        { repository.playback.exitVideoControl = (it as SettingValue.Number).value }),
    "disc_breath_enabled" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.discBreathEnabled) },
        { repository.playback.discBreathEnabled = (it as SettingValue.Flag).value }),
    "disc_breath_cover_color" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.discBreathCoverColor) },
        { repository.playback.discBreathCoverColor = (it as SettingValue.Flag).value }),
    "background_play" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.backgroundPlay) },
        { repository.playback.backgroundPlay = (it as SettingValue.Flag).value }),
    "resume_playback" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.resumePlayback) },
        { repository.playback.resumePlayback = (it as SettingValue.Flag).value }),
    "gesture_brightness_volume" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.gestureBrightnessVolume) },
        { repository.playback.gestureBrightnessVolume = (it as SettingValue.Flag).value }),
    "gesture_center_fullscreen" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.gestureCenterFullscreen) },
        { repository.playback.gestureCenterFullscreen = (it as SettingValue.Flag).value }),
    "gesture_boost_swipe" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.gestureBoostSwipe) },
        { repository.playback.gestureBoostSwipe = (it as SettingValue.Flag).value }),
    "boost_default_speed" to IndexedSettingBinding({ SettingValue.Decimal(repository.playback.boostDefaultSpeed) },
        { repository.playback.boostDefaultSpeed = (it as SettingValue.Decimal).value }),
    "default_playback_speed" to IndexedSettingBinding({ SettingValue.Decimal(repository.playback.defaultPlaybackSpeed) },
        { repository.playback.defaultPlaybackSpeed = (it as SettingValue.Decimal).value }),
    "show_fullscreen_time" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.showFullscreenTime) },
        { repository.playback.showFullscreenTime = (it as SettingValue.Flag).value }),
    "show_fullscreen_recommendations" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.showFullscreenRecommendations) },
        { repository.playback.showFullscreenRecommendations = (it as SettingValue.Flag).value }),
    "show_fullscreen_actions" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.showFullscreenActions) },
        { repository.playback.showFullscreenActions = (it as SettingValue.Flag).value }),
    "show_comment_count" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.showCommentCount) },
        { repository.playback.showCommentCount = (it as SettingValue.Flag).value }),
    "comment_timestamp_jump" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.commentTimestampJump) },
        { repository.playback.commentTimestampJump = (it as SettingValue.Flag).value }),
    "progress_bar_mode" to IndexedSettingBinding({ SettingValue.Number(repository.playback.progressBarMode) },
        { repository.playback.progressBarMode = (it as SettingValue.Number).value }),
    "quality" to IndexedSettingBinding({ SettingValue.Number(repository.playback.qualityPreference) },
        { repository.playback.qualityPreference = (it as SettingValue.Number).value }),
    "wifi_quality" to IndexedSettingBinding({ SettingValue.Number(repository.playback.wifiQualityPreference) },
        { repository.playback.wifiQualityPreference = (it as SettingValue.Number).value }),
    "cellular_quality" to IndexedSettingBinding({ SettingValue.Number(repository.playback.cellularQualityPreference) },
        { repository.playback.cellularQualityPreference = (it as SettingValue.Number).value }),
    "adaptive_buffering" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.adaptiveBuffering) },
        { repository.playback.adaptiveBuffering = (it as SettingValue.Flag).value }),
    "decoder_mode" to IndexedSettingBinding({ SettingValue.Number(repository.playback.decoderMode) },
        { repository.playback.decoderMode = (it as SettingValue.Number).value }),
    "codec_preference" to IndexedSettingBinding({ SettingValue.Text(repository.playback.codecPreference) },
        { repository.playback.codecPreference = (it as SettingValue.Text).value }),
    "cdn_service" to IndexedSettingBinding({ SettingValue.Text(repository.playback.cdnService) },
        { repository.playback.cdnService = (it as SettingValue.Text).value }),
    "auto_rotate" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.autoRotate) },
        { repository.playback.autoRotate = (it as SettingValue.Flag).value }),
    "auto_play" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.autoPlay) },
        { repository.playback.autoPlay = (it as SettingValue.Flag).value }),
    "loudness_eq" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.loudnessEq) },
        { repository.playback.loudnessEq = (it as SettingValue.Flag).value }),
    "bt_latency_enabled" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.bluetoothLatencyEnabled) },
        { repository.playback.bluetoothLatencyEnabled = (it as SettingValue.Flag).value }),
    "bt_latency_ms" to IndexedSettingBinding({ SettingValue.Number(repository.playback.bluetoothLatencyMs) },
        { repository.playback.bluetoothLatencyMs = (it as SettingValue.Number).value }),
    "immersive_status" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.videoImmersiveStatusBar) },
        { repository.playback.videoImmersiveStatusBar = (it as SettingValue.Flag).value }),
    "sponsor_skip_mode" to IndexedSettingBinding({ SettingValue.Number(repository.playback.sponsorSkipMode) },
        { repository.playback.sponsorSkipMode = (it as SettingValue.Number).value }),
    "sponsor_min_duration" to IndexedSettingBinding({ SettingValue.Number(repository.playback.sponsorMinimumDuration) },
        { repository.playback.sponsorMinimumDuration = (it as SettingValue.Number).value }),
    "sponsor_skip_notice" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.sponsorSkipNotice) },
        { repository.playback.sponsorSkipNotice = (it as SettingValue.Flag).value }),
    "dynamic_auto_play" to IndexedSettingBinding({ SettingValue.Flag(repository.playback.dynamicAutoPlay) },
        { repository.playback.dynamicAutoPlay = (it as SettingValue.Flag).value }),
    "dynamic_auto_play_quality" to IndexedSettingBinding({ SettingValue.Number(repository.playback.dynamicAutoPlayQuality) },
        { repository.playback.dynamicAutoPlayQuality = (it as SettingValue.Number).value }),
)

/**
 * 设置页把 8 个类别做成 8 个开关，落盘却只有一个集合：
 * 每个伪 pref 都读写同一个 `sponsorCategories`，避免设置层再多 8 个字段。
 */
private fun sponsorCategoryBindings(repository: SettingsRepository): Map<String, IndexedSettingBinding> =
    SPONSOR_CATEGORIES.associate { category ->
        val prefName = when (category) {
            "music_offtopic" -> "sponsor_cat_music"
            else -> "sponsor_cat_$category"
        }
        prefName to IndexedSettingBinding(
            { SettingValue.Flag(category in repository.playback.sponsorCategories) },
            { value ->
                val enabled = (value as SettingValue.Flag).value
                val current = repository.playback.sponsorCategories
                repository.playback.sponsorCategories = if (enabled) current + category else current - category
            },
        )
    }

private fun otherBindings(repository: SettingsRepository) = articleBindings(repository) + mapOf(
    // [本地修改] 听视频与观看统计本来就在 playbackMappings 里占位超行数；它们不是播放行为设置，归到杂项。
    "listen_player_style" to IndexedSettingBinding({ SettingValue.Number(repository.listenPlayer.listenPlayerStyle) },
        { repository.listenPlayer.listenPlayerStyle = (it as SettingValue.Number).value }),
    "listen_auto_play" to IndexedSettingBinding({ SettingValue.Flag(repository.listenPlayer.listenAutoPlay) },
        { repository.listenPlayer.listenAutoPlay = (it as SettingValue.Flag).value }),
    "watch_stats_enabled" to IndexedSettingBinding({ SettingValue.Flag(repository.watchStats.watchStatsEnabled) },
        { repository.watchStats.watchStatsEnabled = (it as SettingValue.Flag).value }),
    "recommend_web" to IndexedSettingBinding({ SettingValue.Flag(repository.general.recommendWeb) },
        { repository.general.recommendWeb = (it as SettingValue.Flag).value }),
    "home_hero_carousel" to IndexedSettingBinding({ SettingValue.Flag(repository.general.homeHeroCarousel) },
        { repository.general.homeHeroCarousel = (it as SettingValue.Flag).value }),
    "home_hero_carousel_autoplay" to IndexedSettingBinding({ SettingValue.Flag(repository.general.homeHeroCarouselAutoplay) },
        { repository.general.homeHeroCarouselAutoplay = (it as SettingValue.Flag).value }),
    "home_keep_old_recommend" to IndexedSettingBinding({ SettingValue.Flag(repository.general.keepRecommendOldContent) },
        { repository.general.keepRecommendOldContent = (it as SettingValue.Flag).value }),
    "home_refresh_locator" to IndexedSettingBinding({ SettingValue.Flag(repository.general.homeRefreshLocator) },
        { repository.general.homeRefreshLocator = (it as SettingValue.Flag).value }),
    "refresh_locator_duration" to IndexedSettingBinding({ SettingValue.Number(repository.general.refreshLocatorDurationSeconds) },
        { repository.general.refreshLocatorDurationSeconds = (it as SettingValue.Number).value }),
    "home_refresh_undo" to IndexedSettingBinding({ SettingValue.Flag(repository.general.homeRefreshUndo) },
        { repository.general.homeRefreshUndo = (it as SettingValue.Flag).value }),
    "smart_refresh" to IndexedSettingBinding({ SettingValue.Flag(repository.general.smartRefresh) },
        { repository.general.smartRefresh = (it as SettingValue.Flag).value }),
    "show_viewer_count" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showViewerCount) },
        { repository.general.showViewerCount = (it as SettingValue.Flag).value }),
    "show_ip_location" to IndexedSettingBinding({ SettingValue.Flag(repository.message.showIpLocation) },
        { repository.message.showIpLocation = (it as SettingValue.Flag).value }),
    "hot_danmaku" to IndexedSettingBinding({ SettingValue.Flag(repository.danmaku.hotDanmakuEnabled) },
        { repository.danmaku.hotDanmakuEnabled = (it as SettingValue.Flag).value }),
    "video_interaction" to IndexedSettingBinding({ SettingValue.Flag(repository.danmaku.videoInteraction) },
        { repository.danmaku.videoInteraction = (it as SettingValue.Flag).value }),
    "dm_low_refresh" to IndexedSettingBinding({ SettingValue.Flag(repository.danmaku.danmakuLowRefresh) },
        { repository.danmaku.danmakuLowRefresh = (it as SettingValue.Flag).value }),
    "show_hot_search" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showHotSearch) },
        { repository.general.showHotSearch = (it as SettingValue.Flag).value }),
"search_hot_first" to IndexedSettingBinding({ SettingValue.Flag(repository.general.searchHotFirst) },
        { repository.general.searchHotFirst = (it as SettingValue.Flag).value }),
    "show_search_history" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showSearchHistory) },
        { repository.general.showSearchHistory = (it as SettingValue.Flag).value }),
    "show_search_discovery" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showSearchDiscovery) },
        { repository.general.showSearchDiscovery = (it as SettingValue.Flag).value }),
    // [本地新增] 隐藏充电专属视频；上游合并时保留。
    "hide_charge_only_video" to IndexedSettingBinding({ SettingValue.Flag(repository.general.hideChargeOnlyVideo) },
        { repository.general.hideChargeOnlyVideo = (it as SettingValue.Flag).value }),
    // [本地新增] 视频卡片封面角标开关；上游合并时保留。
    "show_video_charge_label" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showVideoChargeLabel) },
        { repository.general.showVideoChargeLabel = (it as SettingValue.Flag).value }),
    "show_video_cooperation_label" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showVideoCooperationLabel) },
        { repository.general.showVideoCooperationLabel = (it as SettingValue.Flag).value }),
    "show_video_sponsor_label" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showVideoSponsorLabel) },
        { repository.general.showVideoSponsorLabel = (it as SettingValue.Flag).value }),
    "show_video_extra_status" to IndexedSettingBinding({ SettingValue.Flag(repository.general.showVideoExtraStatus) },
        { repository.general.showVideoExtraStatus = (it as SettingValue.Flag).value }),
    "sent_history_entry" to IndexedSettingBinding({ SettingValue.Flag(repository.message.sentHistoryEntry) },
        { repository.message.sentHistoryEntry = (it as SettingValue.Flag).value }),
    "comment_ai_block" to IndexedSettingBinding({ SettingValue.Flag(repository.message.commentAiBlockEnabled) },
        { repository.message.commentAiBlockEnabled = (it as SettingValue.Flag).value }),
    "comment_ai_block_strength" to IndexedSettingBinding({ SettingValue.Number(repository.message.commentAiBlockStrength) },
        { repository.message.commentAiBlockStrength = (it as SettingValue.Number).value }),
    "comment_ai_block_reply_mode" to IndexedSettingBinding({ SettingValue.Number(repository.message.commentAiBlockReplyMode) },
        { repository.message.commentAiBlockReplyMode = (it as SettingValue.Number).value }),
)

/** 专栏适配各开关的索引投影；单独成组避免 otherBindings 超过尺寸门槛。 */
private fun articleBindings(repository: SettingsRepository) = mapOf(
    // [本地修改] 专栏适配五个入口开关的索引投影；上游合并时保留。
    "article_in_dynamic" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleInDynamic) },
        { repository.article.articleInDynamic = (it as SettingValue.Flag).value }),
    "article_in_search" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleInSearch) },
        { repository.article.articleInSearch = (it as SettingValue.Flag).value }),
    "article_in_history" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleInHistory) },
        { repository.article.articleInHistory = (it as SettingValue.Flag).value }),
    "article_in_favorite" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleInFavorite) },
        { repository.article.articleInFavorite = (it as SettingValue.Flag).value }),
    "article_in_space" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleInSpace) },
        { repository.article.articleInSpace = (it as SettingValue.Flag).value }),
    // [本地修改] 文集上下篇导航开关的索引投影；上游合并时保留。
    "article_collection_nav" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleCollectionNav) },
        { repository.article.articleCollectionNav = (it as SettingValue.Flag).value }),
    // [本地新增] 文集目录 / 正文大纲开关的索引投影。
    "article_collection_catalog" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleCollectionCatalog) },
        { repository.article.articleCollectionCatalog = (it as SettingValue.Flag).value }),
    "article_outline" to IndexedSettingBinding({ SettingValue.Flag(repository.article.articleOutline) },
        { repository.article.articleOutline = (it as SettingValue.Flag).value }),
)
