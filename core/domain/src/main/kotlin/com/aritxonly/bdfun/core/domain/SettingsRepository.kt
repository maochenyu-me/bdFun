package com.aritxonly.bdfun.core.domain

interface AppearanceSettings {
    var dynamicColor: Boolean
    var refractionEnabled: Boolean
    var tabClickRefresh: Boolean
    var bottomBarRaise: Boolean
    var animationsEnabled: Boolean
    /** 预测性返回：手指返回手势过程中是否预览上一页；关闭时松手才提交。 */
    var predictiveBackEnabled: Boolean
    var darkMode: Int
    var colorStyle: Int
    var interfaceStyle: Int
    var homeChannels: Set<String>
    /** 首页频道 Tab 的显示顺序；只影响顺序，是否显示仍由 [homeChannels] 决定。 */
    var homeChannelOrder: List<String>
    /** 动态页顶部 Tab 的显示开关；「全部」始终开启。 */
    var dynamicFeedTabs: Set<String>
    /** 动态页顶部 Tab 的顺序。 */
    var dynamicFeedTabOrder: List<String>
    var homeCardStyle: Int
    /** 首页大卡自动播放：只在大卡样式下生效，默认关闭（避免首页一进来就耗流量）。 */
    var homeLargeAutoPlay: Boolean
    /** 首页大卡自动播放是否静音（默认静音，卡片上的喇叭按钮切换）。 */
    var homeLargeAutoPlayMuted: Boolean
    /** 首页大卡自动播放默认画质，最高 1080P(80)。 */
    var homeLargeAutoPlayQuality: Int
    var shadowsEnabled: Boolean
    var scrollTopEnabled: Boolean
    var scrollTopSide: Int
    var scrollTopPages: Set<String>
    var blurEnabled: Boolean
    /** 全局触感/震动总开关；关闭后 App 内不再触发任何震动。 */
    var vibrationEnabled: Boolean
    var commentFontScale: Float
    var splashWallpaper: String
    var fontScale: Float
    fun isScrollTopPageEnabled(page: String): Boolean
    fun setScrollTopPageEnabled(page: String, enabled: Boolean)
    fun prepareBlurSession()
    fun markBlurSessionHealthy()
}

/**
 * 空降助手（赞助片段跳过）的设置。
 *
 * 单独成接口是因为它是一块完整的功能领域，与播放器主体设置没有依赖；
 * [PlaybackSettings] 继承它，所以 `playback.sponsorSkipMode` 这类调用路径不变。
 */
interface SponsorSkipSettings {
    /** [本地修改] 独立提交功能开关；关闭时播放器不展示录制入口。 */
    var sponsorSubmitEnabled: Boolean
    /** 空降助手：0 关闭 / 1 提示 / 2 自动跳过。 */
    var sponsorSkipMode: Int
    /** 空降助手：短于该秒数的片段不处理，0 表示不限。 */
    var sponsorMinimumDuration: Int
    /** 空降助手：自动跳过时是否弹一条简短提示。 */
    var sponsorSkipNotice: Boolean
    /** 空降助手：参与跳过的片段类别白名单。 */
    var sponsorCategories: Set<String>
}

interface PlaybackSettings : SponsorSkipSettings {
    var adaptiveBuffering: Boolean
    /** 旧版单一默认清晰度；仅保留兼容读取与旧备份回滚，新逻辑不再写入。 */
    var qualityPreference: Int
    /** 无线网络默认清晰度；0 = 自动。 */
    var wifiQualityPreference: Int
    /** 移动网络默认清晰度；0 = 自动。移动网自动档的封顶仍由选档器负责。 */
    var cellularQualityPreference: Int
    var lowPower: Boolean
    var autoRotate: Boolean
    var videoImmersiveStatusBar: Boolean
    var backgroundPlay: Boolean
    /** 后台播放（退出 App/锁屏）时自动进入画中画；只在 [backgroundPlay] 开启时出现。 */
    var backgroundPip: Boolean
    /** 旧开关：退出视频页停止。现在只是 continueAfterVideoExit 的反向别名。 */
    var stopOnVideoPageExit: Boolean
    /** 退出视频页后是否继续播放（默认关）。开始页和设置页是同一个设置。 */
    var continueAfterVideoExit: Boolean
    var showDiscAfterVideo: Boolean
    var exitVideoControl: Int
    var discBreathEnabled: Boolean
    var discBreathCoverColor: Boolean
    var autoPlay: Boolean
    var autoPlayNext: Boolean
    /** 全屏循环播放：0 不循环 / 1 单集循环 / 2 列表循环。换视频、重进页面都要沿用上次的选择。 */
    var loopMode: Int
    var dynamicAutoPlay: Boolean
    var dynamicAutoPlayMuted: Boolean
    var dynamicAutoPlayQuality: Int
    var bluetoothLatencyEnabled: Boolean
    var loudnessEq: Boolean
    var resumePlayback: Boolean
    var gestureBrightnessVolume: Boolean
    var gestureCenterFullscreen: Boolean
    var gestureBoostSwipe: Boolean
    var defaultPlaybackSpeed: Float
    var boostDefaultSpeed: Float
    var showFullscreenTime: Boolean
    var showFullscreenActions: Boolean
    var showFullscreenRecommendations: Boolean
    /** 详情页「评论」标签是否附带评论数（如「评论 406」）。 */
    var showCommentCount: Boolean
    /** 评论正文里的「1:00」是否可点击跳到对应位置。 */
    var commentTimestampJump: Boolean
    var progressBarMode: Int
    var bluetoothLatencyMs: Int
    var decoderMode: Int
    var codecPreference: String
    var cdnService: String
}

/**
 * 听视频界面选择。
 *
 * [本地修改] 二改新增的接口分组：单独成接口是为了不动 `PlaybackSettings` 的既有成员
 * （承载它的 StateHolder 已贴着行数门槛）。上游合并时保留这一段。
 */
interface ListenPlayerSettings {
    /** 0 项目原版 / 1 Music 新播放器。 */
    var listenPlayerStyle: Int
    /** [本地修改] 进入 Music 页后是否立即开始播放；默认 true（与上一版一致）。 */
    var listenAutoPlay: Boolean
}

interface DanmakuSettings {
    var danmakuEnabled: Boolean
    var danmakuScale: Float
    var danmakuSpeed: Float
    var danmakuOn: Boolean
    var danmakuScaleInline: Float
    var danmakuScaleFullscreen: Float
    /** 直播弹幕字号与视频分开（直播默认 1 倍）。 */
    var liveDanmakuScaleInline: Float
    var liveDanmakuScaleFullscreen: Float
    var danmakuArea: Float
    var danmakuSpeedPref: Float
    var danmakuOpacity: Float
    var danmakuStroke: Float
    var danmakuLowRefresh: Boolean
    var danmakuPortraitGuard: Boolean
    var danmakuDedupe: Boolean
    var danmakuSubtitleGuard: Boolean
    var danmakuBlockScroll: Boolean
    var danmakuBlockFixed: Boolean
    var danmakuBlockColor: Boolean
    var danmakuBlockAdvanced: Boolean
    var danmakuBlockCount: Boolean
    var danmakuKeywordFilter: Boolean
    var danmakuKeywords: Set<String>
    var hotDanmakuEnabled: Boolean
    /** 视频互动（弹幕投票/评分/关注等指令卡片）：关闭后播放器不再显示这些浮层。 */
    var videoInteraction: Boolean
}

interface MessageSettings {
    var showIpLocation: Boolean
    var sentHistoryEntry: Boolean
    /** 评论区 AI 人格账号（「大肥鱼」类）屏蔽总开关；默认关闭，不改变现有阅读体验。 */
    var commentAiBlockEnabled: Boolean
    /** 屏蔽强度：1 小杯 / 2 标准 / 3 杀戮 / 4 只屏蔽 @（取值对齐上游脚本的 tier）。 */
    var commentAiBlockStrength: Int
    /** 楼中楼处理：0 只删命中的楼中楼 / 1 整楼删除 / 2 不管楼中楼。 */
    var commentAiBlockReplyMode: Int
}

interface GeneralSettings {
    var previewNoticeAcked: Boolean
    var smartRefresh: Boolean
    var notifAsked: Boolean
    var recommendWeb: Boolean
    /** 推荐页顶部显示官方比例的视频封面轮播；关闭则直接显示普通视频流。 */
    var homeHeroCarousel: Boolean
    /** 轮播默认静音循环播放；关闭时只展示封面，点开后进入视频详情。 */
    var homeHeroCarouselAutoplay: Boolean
    /** 刷新推荐后保留刷新前的旧内容，新内容排在最前面；关闭则刷新后只剩新内容。 */
    var keepRecommendOldContent: Boolean
    /** 保留旧推荐时显示「定位上次刷新」胶囊；只控制提示本身，不决定内容是否保留。 */
    var homeRefreshLocator: Boolean
    /** 「定位上次刷新」胶囊的停留秒数；0 表示不自动收起。 */
    var refreshLocatorDurationSeconds: Int
    /** 刷新推荐流后显示「撤销刷新」胶囊。 */
    var homeRefreshUndo: Boolean
    /** 定位胶囊相对可放置区域的归一化位置，松手后记忆。 */
    var refreshLocatorX: Float
    var refreshLocatorY: Float
    fun setRefreshLocatorPosition(x: Float, y: Float)
    var showViewerCount: Boolean
    var showHotSearch: Boolean
/** 搜索首页把热搜排在搜索记录上方；关闭则搜索记录在上、热搜在下。 */
    var searchHotFirst: Boolean
    /** 搜索首页是否展示「搜索记录」板块。 */
    var showSearchHistory: Boolean
    /** 搜索首页是否展示「搜索发现」板块（与热搜是两个独立开关）。 */
    var showSearchDiscovery: Boolean
    /**
     * [本地新增] 隐藏未充电的充电专属视频：动态/首页推荐与热门/搜索结果里带充电标记的内容不再展示。
     * 默认关闭，关闭时走与原来完全一致的路径；上游合并时保留。
     */
    var hideChargeOnlyVideo: Boolean
    /**
     * [本地新增] 视频卡片封面是否显示「充电专属」角标。默认开启：这是上游已有的角标，
     * 关闭开关只是把它藏起来，开启时与原行为一致。上游合并时保留。
     */
    var showVideoChargeLabel: Boolean
    /** [本地新增] 视频卡片封面是否显示「合作」角标。默认关闭，关闭时与未加此功能一致。 */
    var showVideoCooperationLabel: Boolean
    /** [本地新增] 视频卡片封面是否显示 SponsorBlock「恰饭」角标。默认关闭；仅首页/搜索/动态查询。 */
    var showVideoSponsorLabel: Boolean
    /** [本地新增] 视频卡片是否显示「付费」「互动」「竖屏」等额外状态角标。默认关闭。 */
    var showVideoExtraStatus: Boolean
    var autoCheckUpdate: Boolean
    var onboardingAcked: Boolean
    var termsAckedVersion: String
    var lastSeenVersion: String
    val searchHistory: List<String>
    fun addSearchHistory(keyword: String)
    fun clearSearchHistory()

    /**
     * 批量移除首页搜索记录：按关键词精确匹配，一次写入落盘。
     * 全删完时直接清空键，与 [clearSearchHistory] 结果一致。
     */
    fun removeSearchHistory(keywords: Collection<String>)
    /**
     * 页面级搜索记录（收藏 / 历史 / 稍后再看等）：和首页搜索历史互相隔离，
     * 只记录发生在该页面的关键词，不读写 `searchHistory`。
     */
    fun searchHistory(scope: String): List<String>
    fun addSearchHistory(scope: String, keyword: String)
    fun clearSearchHistory(scope: String)
}

interface SettingsRepository : AppearanceSettings, PlaybackSettings, ListenPlayerSettings, DanmakuSettings, MessageSettings, GeneralSettings, WatchStatsSettings, ArticleSettings {
    val appearance: AppearanceSettings
    val playback: PlaybackSettings
    // [本地修改] 听视频界面选择；上游合并时保留。
    val listenPlayer: ListenPlayerSettings
    val danmaku: DanmakuSettings
    val message: MessageSettings
    val general: GeneralSettings
    // [本地修改] 观看与阅读统计开关；上游合并时保留。
    val watchStats: WatchStatsSettings
    // [本地修改] 专栏适配入口开关；上游合并时保留。
    val article: ArticleSettings
}
