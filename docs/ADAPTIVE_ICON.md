# Android 分层启动图标

启动入口与 roundIcon 共用 `mipmap/ic_launcher`：API 26+ 走 `mipmap-anydpi-v26/ic_launcher.xml` 的 adaptive-icon，形状裁切和图层运动由桌面实现。minSdk 33，所有设备都使用分层图标；`mipmap-*/ic_launcher.png` 保留为旧密度回退与预览素材。

2026-12-24 重新设计（参考 bilby 图标：品牌色圆角方底 + 单色白色剪影 + 一处镂空视觉点）。bdFun 采用品牌粉 `#FB7299` + 白色小电视剪影：圆角机身 56×46（r14）、两根圆头天线、用 evenOdd 镂空出圆角播放三角。几何唯一来源是 `docs/icon.svg`，各层必须与它保持一致。

## 资源

| 文件 | 内容 |
| --- | --- |
| `docs/icon.svg` / `docs/icon.png` | 完整圆角方底图标（256×256 透明圆角），README/文档用 |
| `app/src/main/res/drawable/ic_launcher_adaptive_background.xml` | 品牌粉对角渐变 `#E75183 → #FB7299(0.46) → #FF9DBB` + 左上径向柔光；起止点 22→86 落在可见区 |
| `app/src/main/res/drawable/ic_launcher_adaptive_foreground.xml` | 白色小电视，整组 0.75 缩放居中（pivot 54,54），上白下淡粉白微渐变 `#FFFFFF → #FFE1EC` |
| `app/src/main/res/drawable/ic_launcher_adaptive_monochrome.xml` | 同几何纯黑填充，供系统主题图标按壁纸染色；evenOdd 保证播放三角镂空透明 |
| `app/src/debug/res/drawable/ic_launcher_adaptive_*.xml` | debug 版反色：浅粉底 `#FFF3F7 → #FFD6E4` + 深玫紫字 `#D63E78 → #9C4DA6`，与正式包一眼可分 |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | 已接入 background / foreground / monochrome 三层 |
| `app/src/main/res/mipmap-*/ic_launcher.png` | 由 `docs/icon.svg` 光栅更新（mdpi…xxxhdpi） |

引导页（`BdFunMark`）用的 `drawable-nodpi/ic_launcher_foreground.png` 已按 `docs/icon.svg` 重新光栅化：432 画布、66 透明留白、中间 300 为新图标（与旧图完全同一留白，BdFunMark 的 1.42 倍放大正好落 100dp）。开屏/关于页仍用 `bdfun_splash.png`、`bdfun_about.png` 旧品牌插画，不属于桌面图标范围。

## 预览

`docs/adaptive-icon-preview.png`：圆角矩形、圆形、Squircle、水滴四种静态遮罩对照（由同一套自适应图层几何合成）。

## 验证

- 检查四种遮罩下白色小电视、天线与播放三角完整，无裁切（内容在 66dp 安全圆内）。
- 装机后检查桌面图标、长按拖动、主题图标染色；debug 与 release 两个图标能一眼分辨。
