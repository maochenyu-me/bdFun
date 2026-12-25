# bdFun 二改功能记录

> 本文件记录 fork（maochenyu-me/bdFun）相对上游（QxTeak/bdFun）的全部二改功能与改动位置。

## 构建与发布（2026-12-24）
- 仅保留 arm64-v8a：`app/build.gradle.kts`（defaultConfig.ndk.abiFilters）
- 正式包包名后缀 `.release`：`app/build.gradle.kts`（release buildTypes.applicationIdSuffix）
- 默认版本号改为 0.0.1（与上游版本线断开）：`app/build.gradle.kts`（releaseVersion 默认值）
- 自定义签名 `kemiaomoretti`：本地 `keystore.properties` + `keystore/kemiaomoretti.jks`（均被 `.gitignore` 忽略）；CI 用 `KEMIAOMORETTI_*` secrets
- 本地构建脚本：`build-local.ps1`
- 自定义 GitHub 工作流（手动选 debug/release，正式包可选发 Release）：`.github/workflows/fork-build.yml`
- 检查更新通道指向 fork 的 Releases：
  - `infra/bili/src/main/kotlin/com/aritxonly/bdfun/infra/bili/update/GithubUpdateRepository.kt`
  - `infra/bili/src/main/kotlin/com/aritxonly/bdfun/infra/bili/update/GithubReleaseMapper.kt`
  - `infra/storage/src/main/kotlin/com/aritxonly/bdfun/infra/storage/update/UpdateDownloader.kt`
  - `infra/bili/src/test/resources/update/github-releases.json`（测试样本下载地址同步为 fork）

## 应用图标重设计（2026-12-24）
- 参考 bilby 图标风格重新设计：品牌粉 `#FB7299` 圆角方底 + 白色小电视剪影（天线 + evenOdd 镂空圆角播放三角）
- 新增/更新：
  - `docs/icon.svg`、`docs/icon.png`、`docs/adaptive-icon-preview.png`、`docs/ADAPTIVE_ICON.md`
  - `app/src/main/res/drawable/ic_launcher_adaptive_background.xml`（品牌粉渐变）
  - `app/src/main/res/drawable/ic_launcher_adaptive_foreground.xml`（白色小电视，0.75 缩放）
  - `app/src/main/res/drawable/ic_launcher_adaptive_monochrome.xml`（主题图标单色层）
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`（接入 monochrome）
  - `app/src/debug/res/drawable/ic_launcher_adaptive_background.xml`、`ic_launcher_adaptive_foreground.xml`（debug 反色：浅粉底深玫紫字）
  - `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png`（由 docs/icon.svg 重新光栅）
- 删除：`app/src/main/res/drawable-nodpi/ic_launcher_adaptive_{background,foreground}.png`、`tools/generate-adaptive-icon.sh`、`tools/generate-icon-background.sh`、`tools/render-adaptive-icon-preview.sh`
- 引导页/初始化页图标同步：`app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` 由旧品牌插画重新光栅为 `docs/icon.svg` 新图标（432 画布、中间 300、四周 66 透明留白，BdFunMark 尺寸不变）

## 设置备份与恢复（2026-12-24）
- 入口：设置 → 关于页新增「备份与恢复」组 → 动作行「导出或导入设置」（内嵌右栏/窄屏内嵌栈 + 独立 `BackupActivity` 兜底），页面提供导出设置 / 导入设置（JSON）
- 备份范围：设置索引中 `storage="settings"` 的配置选项（约 72 项）；格式 JSON `format=1`，未知键忽略，类型/选项不符整份拒绝；导入确认后经原控制器写入并立即生效
- 新增：
  - `core/domain/src/main/kotlin/com/aritxonly/bdfun/core/domain/SettingsBackup.kt`
  - `infra/storage/src/main/kotlin/com/aritxonly/bdfun/infra/storage/JsonSettingsBackupCodec.kt`
  - `infra/storage/src/test/kotlin/com/aritxonly/bdfun/infra/storage/JsonSettingsBackupCodecTest.kt`
  - `app/src/main/kotlin/com/aritxonly/bdfun/feature/settings/application/SettingsBackupStateHolder.kt`
  - `app/src/main/kotlin/com/aritxonly/bdfun/presentation/settings/backup/SettingsBackupScreen.kt`
  - `app/src/main/kotlin/com/aritxonly/bdfun/BackupActivity.kt`
  - `docs/SETTINGS_BACKUP.md`
- 修改：`IndexedSettingsStateHolder.kt`（exportSettings/importSettings）、`SettingsStore.kt`（backup 持有者）、`SettingsPageContracts.kt`、`SettingsScreen.kt`、`SettingsScreenRoute.kt`、`SettingsDetailContent.kt`、`SettingsBrowserPane.kt`、`SettingsBrowser.kt`、`IndexedSettingsActions.kt`、`app/src/main/AndroidManifest.xml`、`app/src/main/assets/settings-index.json`、`docs/settings-organizer/catalog.js`、`app/src/test/.../IndexedSettingsStateHolderTest.kt`

## 点唱片回视频延续播放（2026-12-25）
- 问题：开启「退出视频页后继续播放」+ 关闭「进入视频自动播放」时，点底部唱片回视频会停住不播（新开 VideoActivity 按 `forceAutoPlay || settings.autoPlay` 判定，唱片未带续播标记）
- 修复：后台在播同一视频（detached + 播放意图未播完）时，新视频页初始 visit 强制 `forceAutoPlay`，延续播放状态（暂停/播完或不同视频仍按原逻辑）
- 新增：`core/domain/.../BackgroundPlaybackPolicy.kt` 的 `shouldResumeFromBackgroundPlayback`（含单测）
- 修改：`feature/video/.../VideoBrowsingStateHolder.kt`（`start` 支持 `forceAutoPlay`）、`app/.../ui/video/VideoActivityContent.kt`（新增 `resumeAutoPlay` 参数并传给 `browsing.start`）、`app/.../VideoActivity.kt`（`stopDetached()` 前拍后台会话快照，算 `resumeAutoPlay` 传入页面）
