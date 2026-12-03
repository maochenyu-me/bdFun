package com.aritxonly.bdfun.core.domain

/**
 * 竖屏视频的宽高比上限（宽/高）：9:16=0.56、3:4=0.75 命中；
 * 接近方形的画面（如 1:1）仍按横屏处理，避免把常规视频误判成竖屏。
 */
private const val PortraitAspectLimit = 0.8f

/**
 * 竖屏视频判定：宽高都必须有效，且明显窄于高。
 * 拿不到清晰度尺寸（播放信息未就绪、音频流）时按横屏处理，保持既有全屏行为。
 */
fun isPortraitVideo(width: Int, height: Int): Boolean =
    width > 0 && height > 0 && width < height &&
        width.toFloat() / height.toFloat() <= PortraitAspectLimit

/**
 * 播放器入参用的竖屏判定：清晰度尺寸未知时回退到列表已带的 `isVertical` 标志。
 *
 * 播放信息是异步到达的，第一个组合往往还没有 [Quality] 尺寸。若此时直接按横屏渲染，
 * 竖屏视频会先闪一帧横屏 chrome（系统栏/推荐缩略卡/横屏控件骨架），等尺寸到达再切回来，
 * 观感上是「UI 闪现后消失」。列表卡片本来就带着 dimension 推导出的标志，用它兜住这段空窗。
 *
 * 注意：只有**尺寸未知**时才回退。尺寸已知就尊重实际轨道比例，
 * 避免列表标志与服务端 dimension 不一致时把横屏视频误判成竖屏。
 */
fun resolvePortraitVideo(width: Int, height: Int, knownVertical: Boolean): Boolean =
    if (width > 0 && height > 0) isPortraitVideo(width, height) else knownVertical

/** 全屏时要请求的物理朝向；竖屏视频留在竖屏，其余沿用可旋转横屏。 */
enum class FullscreenOrientation { Locked, SensorPortrait, SensorLandscape, FullSensor }

fun fullscreenOrientation(portraitVideo: Boolean, orientationLocked: Boolean): FullscreenOrientation =
    when {
        orientationLocked -> FullscreenOrientation.Locked
        portraitVideo -> FullscreenOrientation.SensorPortrait
        else -> FullscreenOrientation.SensorLandscape
    }

/** 全屏控件骨架：竖屏视频只有在竖屏窗口里才换竖屏骨架。 */
fun usesPortraitChrome(portraitVideo: Boolean, windowPortrait: Boolean): Boolean =
    portraitVideo && windowPortrait

/** 竖屏互动栏占据播放器右侧，不显示同一区域的推荐缩略卡。 */
fun showFullscreenRecommendationPeek(portraitVideo: Boolean, windowPortrait: Boolean): Boolean =
    !usesPortraitChrome(portraitVideo, windowPortrait)

/** 画中画窗口比例（不含系统栏差异）。 */
data class PlayerAspectRatio(val width: Int, val height: Int)

/** 画中画比例：竖屏视频 9:16，其它仍沿用 16:9。 */
fun pictureInPictureAspectRatio(portraitVideo: Boolean): PlayerAspectRatio =
    if (portraitVideo) PlayerAspectRatio(9, 16) else PlayerAspectRatio(16, 9)
