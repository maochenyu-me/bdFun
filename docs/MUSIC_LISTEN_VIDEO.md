# Music 听视频（独立音乐播放器）实现记录

> 设计稿见 `.opencode/plan/2026-11-29-music-listen-video-design.md`（本文件只记实现事实）。
> 分支：`feat/music-listen-video`，基于 `app`。
> 参考：`E:\github_maochenyu_me\some-song\BiliPai` 同类结构（Apache-2.0），只借鉴结构与交互，代码重写。

---

## 1. 一句话

新增第二套听视频：独立 `MusicActivity` + 只吃音轨的播放器，**不展开视频页、不解码视频**。
原 `FullscreenAudioMode` / `InlinePlayerAudioMode` 一行未改，由设置项切换。

---

## 2. 模块与文件

### 新增模块 `:feature:music`

```
feature/music/src/main/kotlin/com/aritxonly/bdfun/feature/music/
├── application/
│   ├── MusicPlayMode.kt            四种模式 + 下一首/上一首纯决策（有测试）
│   ├── MusicQueue.kt               队列模型与定位（含 MusicTrack 曲目模型）
│   ├── MusicUiState.kt             UiState（按 queue/track/playbackUi/lyrics/audio/chrome 分组，含 MusicLyricsState）
│   ├── LyricsTimeline.kt           LRC 解析、时间轴索引、偏移、翻译合并（有测试）
│   ├── LyricsMatching.kt           在线候选打分（有测试）
│   ├── MusicDependencies.kt        端口契约（网络/存储/播放器全部由 app 注入）
│   ├── MusicPlaybackSource.kt      只给 audioUrl 的播放源
│   ├── MusicPlayerStateHolder.kt   队列 + 传输（≤400 行）
│   └── MusicLyricsController.kt    歌词加载/导入/搜索/偏移
└── presentation/
    ├── MusicScreen.kt              整页容器 + 页面同步 + 状态覆盖层
    ├── MusicCoverPage.kt           封面页（竖排/横排两种摆放）
    ├── MusicLyricsPage.kt          歌词页（自动居中、空态、校准条）
    ├── MusicLyricLine.kt           单行整行高亮
    ├── MusicControls.kt            滑条、传输三键、标题块
    ├── MusicSheets.kt              队列面板、更多面板
    ├── MusicActions.kt             动作分组（transport/navigation/preferences，≤12 参）
    ├── MusicBackground.kt          主色三段渐变
    ├── MusicPalette.kt             取色推导（有测试）
    ├── MusicLayout.kt              排布策略（有测试）
    ├── MusicGlyphs.kt              播放/切歌 Canvas 图标
    ├── MusicIcons.kt               返回/更多/关闭 Canvas 图标
    └── MusicInteraction.kt         无涟漪点击 + 胶囊
```

### `:infra:playback` 新增（不改既有文件）

| 文件 | 职责 |
|---|---|
| `Media3MusicPlayerController.kt` | 单音轨 `ProgressiveMediaSource`，复用 `buildPlayer()`，倍速走 WSOLA、响度走软件 AGC；250ms 进度轮询供歌词使用 |
| `MusicPlaybackCenter.kt` | 音乐专用的 `MediaSessionCompat` + 前台通知（channel `teak_music`、id 4202、三个按键） |
| `MusicForegroundServiceBase.kt` | 前台服务基类：前台化、转发四个动作、会话缺失时自行退出 |

### `:app` 新增

```
app/.../presentation/music/
├── MusicActivity.kt            独立 Activity（跟随设备方向，不套基类竖屏锁）
├── MusicRuntime.kt             进程级运行时：持有 StateHolder / 依赖 / 通知宿主
├── MusicPlaybackService.kt     前台服务装配（只注册组件）
├── AndroidMusicDependencies.kt 端口实现（读现有仓储 + 歌词落盘 + 建播放器）
├── MusicLyricsNetwork.kt       网易云 / QQ / 酷狗（只取歌词文本）
└── MusicQueueLoader.kt         单曲 / 合集 / 收藏夹 / 稍后再看 → 队列
```

---

## 3. 对上游文件的改动（全部打 `[本地修改]`）

| 文件 | 改动 |
|---|---|
| `settings.gradle.kts` | `include(":feature:music")` |
| `app/build.gradle.kts` | 一行 `implementation(project(":feature:music"))` |
| `AndroidManifest.xml` | 注册 `MusicActivity`（`singleTop`）与 `MusicPlaybackService` |
| `settings-index.json` | 「界面与手势」组新增 `listen_player_style` 下拉 |
| `SettingsRepository.kt` | 新增 `ListenPlayerSettings` 接口；`SettingsRepository` 继承并暴露 `listenPlayer` |
| `SettingsStateHolder.kt` | 装配 `ListenPlayerSettingsStateHolder` 分组 |
| `SettingsBindings.kt` | 投影 `listenPlayerStyle` 与 `listenPlayer` |
| `IndexedSettingBindings.kt` | `listen_player_style` 绑定 |
| `SettingsRoundTripTest.kt` | 补该字段的往返用例 |
| `FullscreenPlayerModels.kt` / `VideoPlayerContract.kt` | 新增 `onOpenMusicListen: () -> Boolean = { false }` |
| `VideoDetailActionHost.kt` / `VideoDetailActions.kt` / `VideoDetailPlayerBindings.kt` | 转发 `openMusicListen()` |
| `FullscreenMorePanel.kt` / `PlayerInlineBindings.kt` | 听视频按钮先问分流，false 时走上游原路径 |
| `AppGraph.kt` | 暴露 `videoRepository` / `videoPlaybackRepository` / `videoMetadataRepository` / `libraryRepository` / `playbackPauses` / `musicBufferHistory` |
| `LibraryChrome.kt` | 省略号菜单新增「整页听视频」项 |
| `LibraryPresentationStateHolder.kt` | 新增 `LibraryListenTarget` + `LocalLibraryListenTarget` |
| `LibraryPageShell.kt` / `LibraryModePage.kt` | 目标槽的提供与写入（只在活跃分类页写） |

### 刻意没做

- 不动 `PlaybackSessionStateHolder`、`PlaybackPauseRegistry` 实现、`AndroidBackgroundPlayback`、`Media3PlaybackController`。
- 不动 `VideoPlayerUiState.fsAudioOnly` 与全屏/半屏渲染分支。
- 不复用 `PlaybackForegroundService`（它绑死 `BackgroundDiscPlayback` 的视频语义）；音乐通知是独立的一支。
- 不往 `infra:bili` 加歌词源（第三方私有接口，放 `:app`）。

**暂停旧播放**：`MusicActivity.onCreate` 调一次公共的 `playbackPauses.pauseAll(false)`，只调用不改实现。

**缓冲会话**：新增 `core:domain/buffering/EmptyBufferHistory`，音乐页用固定缓冲策略，
不污染视频页的自适应缓冲学习模型。

---

## 4. 后台播放

| 环节 | 实现 |
|---|---|
| 播放器归属 | `MusicRuntime`（进程级对象），Activity 重建/销毁都不释放 |
| 前台服务 | `MusicPlaybackService` → `MusicForegroundServiceBase`，`mediaPlayback` 类型 |
| 通知 | `MusicPlaybackCenter`，上一首 / 播放暂停 / 下一首 + 关闭（`setDeleteIntent`） |
| 锁屏 / 耳机 / 蓝牙 | `MediaSessionCompat` 回调直接落到 `MusicRuntime` → `MusicPlayerStateHolder` |
| 通知点击 | 回到 `MusicActivity`（`singleTop` + `CLEAR_TOP`），进程内已加载队列时不重装队列 |
| 服务启动时机 | 首次真正进入播放态时启动（避免只是打开页面就常驻通知） |
| 退出语义 | 页面销毁**不释放**；只有通知栏「关闭」或没有可播队列时 `MusicRuntime.stop()` |

---

## 5. 队列来源

| 入口 | 队列来源 |
|---|---|
| 视频页「更多 / 半屏 → 听视频」 | 当前这一条；详情里有合集时整季入队 |
| 收藏 / 稍后再看页省略号菜单 | 当前分类整页（收藏夹带上 `folderId`，稍后再看取全量列表） |

---

## 6. 持久化

| 数据 | 位置 |
|---|---|
| 歌词原文 | `filesDir/music_lyrics/<cid>.lrc`（导入与在线选中都写同一处） |
| 歌词偏移 | SharedPreferences `music_lyrics_offset`，键为 cid |
| 播放模式 | 同一偏好文件，键 `play_mode`（默认列表循环） |

导入走 `ActivityResultContracts.GetContent("text/*")`：内容立刻复制到自己的目录，
不依赖后续还能访问原 uri（用户清理下载目录也不会让歌词消失）。

---

## 7. 验证结果

| 项目 | 结果 |
|---|---|
| `:feature:music:testDebugUnitTest` | 43 项全过（播放模式、LRC、匹配、配色、布局） |
| `:core:domain:test` | 通过 |
| `:danmaku-engine:test` | 通过 |
| `:infra:playback:testDebugUnitTest` | 通过 |
| `:app:testDebugUnitTest` | 554 项，1 项失败：`MineStateHolderTest.cacheReusesMergedResultAndExpiresAtExactlyFiveMinutesFromRequestStart`。**已验证该用例在 HEAD（未做本改动）上同样失败**，与本功能无关 |
| `checkLayering`（23 项规则 + 模块图） | **全过** |
| `:tools:kotlin-audit:checkKotlinSizes` | **0 违规**（把 `Media3PlaybackController.kt` 从 410 行拆到 303 行，DASH 部分搬进同包 `Media3DashPlayback.kt`） |
| `:app:assembleDebug` | 通过 |
| `:app:assembleRelease` | 通过（R8 fullMode 未报错） |

### 待真机验证

见 §9 清单。

---

## 8. UI 修正（2026-11-29 装机反馈）

| 问题 | 原因 | 修法 |
|---|---|---|
| 封面页音量行被底部胶囊裁掉 | 竖排封面按屏高 38% 取尺寸，2400px 高的机器上吃掉大半屏；整列不可滚动 | 封面比例收到 32%，间距收紧（18/16/14 → 14/12/10），整列加 `verticalScroll` 兜底 |
| 上一首/下一首图标形状不对 | 之前用「画下一首再水平镜像」得到上一首，镜像后竖条跑到外侧、三角朝反方向 | 两个方向各画一份，几何照 Material `Icons.Filled.SkipPrevious/SkipNext`（BiliPai 同款）：竖条 + 圆角三角 |
| 歌词校准条占满歌词页底部 | 常驻在歌词区下方，挤掉可视区 | 移进「更多」面板：四档微调 + 重置校准 + 当前来源 |
| 「更多」面板顶到状态栏、底部被裁、不能滚 | 固定 `fillMaxHeight(0.52f)`，内容超出即裁，且无滚动容器 | 面板改为「全屏遮罩 + 底部对齐」，高度按内容 `heightIn(max 90%)`，内容列 `verticalScroll`；点遮罩关闭 |
| 点进度条不跳转，只能拖 | `MusicSlider` 只绑了 `detectHorizontalDragGestures`，单击事件没人接 | 叠一层 `detectTapGestures(onTap)`：点哪跳哪并视为一次拖动结束 |
| 上一首图标仍然是 `▶|` | 上一轮把 `previous` 分支的尖端 x 写成 0.90（三角尖端落在右边），和 next 一模一样 | 尖端改到 0.33（朝左），底边端点移到 0.90 |
| 更多面板缺定时关闭 / 查看列表 | 未实现 | 新增「定时关闭」分组（剩余时间 + 关闭/15/30/45/60/90 分，到点**暂停**不释放）与「列表」分组的「查看播放列表」；定时开启时顶栏右侧常驻倒计时 |
| 打开播放列表卡顿掉帧 | ① 打开时 `animateScrollToItem` 从 0 一路滚到当前曲（227 首时连续组合几十屏）；② 面板收整个 `MusicUiState`，播放位置每 250ms 变一次就重组一次；③ 遮罩是整屏 45% 黑，整屏每帧重绘 | ① 用 `rememberLazyListState(initialFirstVisibleItemIndex = index)` 直接落位；② 面板改收 `MusicQueue`，只在队列变化时重组，并给 `itemsIndexed` 加 key/contentType；③ 遮罩只铺面板以上的区域 |
| 缺「打开听视频是否自动播放」 | 未实现 | 新增 `ListenPlayerSettings.listenAutoPlay`（存储键 `listen_auto_play`，默认 true）、设置索引入口「听视频打开时自动播放」、以及「更多 → 启动」里的同一条开关；关闭时 `prepare` 但不 `play`，按播放立刻出声 |
| 通知中心出现两张音乐卡（视频卡 + 音乐卡） | 视频页（id 4201）与音乐页（id 4202）是两个独立会话；进音乐页只是暂停视频，且视频页退后台后每秒仍回调 `onPlayerState`，撤一次通知会被立刻挂回 | `PlaybackNotificationArbiter` 加 `suppressedByMusic`：音乐进前台时 `beginMusicTakeover()` 撤视频卡并拦发布，`MusicPlaybackCenter.release()` / `VideoActivity.onResume()` 调 `endMusicTakeover()` 解开 |
| 有声音但显示「未在播放」 | 视频页「听视频」入口只带 bvid/cid，锚点曲目标题为空串；单集视频没有合集可还原列表 | 新增 `MusicQueue.enrich(detail, cid)`，详情回来后回填标题/作者/封面/时长；已有值不覆盖 |
| 「暂无歌词」看不出是没字幕还是请求失败 | `load` 把三种情况都收敛成空列表 | `MusicLyricsState.emptyHint` 记录原因，歌词空态与封面页预览都显示这句话 |

## 9. 已知缺口

1. **音质面板**：`MusicAudioState` 已建模，面板未实现，当前固定用 `choosePlaybackAudio` 的默认档。
2. **歌词逐字扫亮**：只做整行高亮（设计时的默认决定）。
3. **收藏夹翻页**：只取第一页（够整页顺序播放），不做无限加载。
4. **音量为应用内音量**，不接管系统音量键。
5. **定时关闭不落盘**：只在本次进程内有效，退出应用即失效。

---

## 10. 装机验证清单

1. 设置 → 播放器 → 界面与手势 → 「听视频界面」选 `Music（新）`
2. 视频页「更多 → 听视频」应打开 Music 页（不是全屏音频模式）
3. 设回「项目原版」后，原全屏/半屏听视频与改动前完全一致
4. 竖屏 / 横屏两种布局
5. 封面 ↔ 歌词胶囊切换、歌词滚动、点行跳转
6. 更多面板 → 歌词校准（±0.1 / ±0.5 / 重置）
7. B 站字幕 / 在线搜索 / 导入本地 LRC 三种歌词都能出
8. 播放模式轮换（顺序/列表/单曲/随机），退出再进来模式还在
9. 队列面板、切歌、自动续播
10. 收藏页 / 稍后再看页省略号 → 整页听视频，能顺序续播
11. **后台**：退出页面继续播、通知栏三键、锁屏控制、耳机线控
12. 通知「关闭」后播放结束、通知消失
13. **回归**：进 Music 页后原视频暂停；返回视频页再播放正常；旋转/画中画/后台播放三条路径不受影响