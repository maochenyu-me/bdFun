# 设置备份与恢复（二改）

入口：**设置 → 关于 → 备份与恢复 → 导出或导入设置**。宽屏在设置右栏内嵌打开，窄屏复用同一条内嵌导航栈；另有独立 `BackupActivity` 兜底。页面只保留两个动作行（导出设置 / 导入设置）与说明卡片。

## 备份范围

- 仅包含设置索引中 `storage = "settings"` 的全部配置选项（当前约 72 项：外观、播放器、视频详情与弹幕页选项、首页/动态/搜索页选项、消息与通用开关等），与设置页当前展示的选项保持一致。
- 不包含：账号登录态、收藏/历史/稍后再看、播放进度、搜索历史、弹幕面板、首页频道与动态 Tab、开屏壁纸等独立存储或非索引配置；也不含 `restart/迁移标记` 等内部键。

## 文件格式

导出为 UTF-8 JSON（`format = 1`）：

```json
{
  "format": 1,
  "app": "com.aritxonly.bdfun",
  "version_name": "0.0.1",
  "version_code": 1,
  "exported_at": "2026-12-24T19:40:00+08:00",
  "settings": {
    "dark_mode": 2,
    "font_scale": 1.0,
    "scroll_top_pages": ["dynamic", "home"]
  }
}
```

值类型由当前设置索引的 `default` 决定（Flag→布尔、Number→整数、Decimal→浮点、Text→字符串、TextSet→字符串数组），不依赖对象键顺序。

## 导出 / 导入流程

1. **导出**：通过系统文件选择器（`CreateDocument("application/json")`）选择目标路径，自动带 `bdFun-settings-<版本>-<时间>.json`；IO 在线程池写入，完成后提示导出了多少项。
2. **导入**：通过 `OpenDocument` 选择文件（≤1 MiB）；先整份解码与校验，**未知键忽略并计数，类型或下拉选项不符则整份拒绝**，不会部分写入。
3. 校验通过后弹出确认框（显示将覆盖项数、忽略项数），确认后逐项经原设置控制器写入（刷新内存缓存、触发界面状态），提示“已导入 N 项设置”。

## 代码分层

- `core/domain/.../SettingsBackup.kt`：`SettingsBackupCodec` 端口与结果类型。
- `infra/storage/.../JsonSettingsBackupCodec.kt`：JSON 编解码与索引校验（org.json）。
- `app/.../feature/settings/application/SettingsBackupStateHolder.kt`：导出/导入状态机与确认流程。
- `app/.../feature/settings/application/IndexedSettingsStateHolder.kt`：`exportSettings()` / `importSettings()`，写入复用 `indexedSettingBindings` 的原始控制器，跳过云端显隐限制。
- `app/.../presentation/settings/backup/SettingsBackupScreen.kt`：页面、SAF 文件选择与确认弹窗。
- `BackupActivity.kt` / `SettingsDetailContent.kt` / `SettingsBrowserPane.kt` / `SettingsPageContracts.kt` / `IndexedSettingsActions.kt` / `SettingsBrowser.kt` / `SettingsScreenRoute.kt` / `AndroidManifest.xml`：入口与内嵌/独立路由接线。
- `app/src/main/assets/settings-index.json`：关于页新增「备份与恢复」组与 `backup` 动作项；`docs/settings-organizer/catalog.js` 已同步。

## 测试与验证

- 纯 JVM：`JsonSettingsBackupCodecTest`（全部值类型往返、未知键忽略、非法类型/选项整份拒绝、错格式/坏 JSON）；`IndexedSettingsStateHolderTest` 新增导出/导入走原控制器用例。
- 手动：设置 → 关于 → 备份与恢复 → 导出；修改若干项后导入同文件并确认恢复；导入乱改的 JSON 应提示失败且不改动现状；数据正确性检查下拉、开关、字号、回到顶部页面等类型；横竖屏与深色模式；debug/release 均可。
