package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.aritxonly.bdfun.core.model.video.VideoItem

class PlayerGestureOptions(
    val verticalGesturesEnabled: () -> Boolean,
    val boostDefaultSpeed: () -> Float,
    val centerSwipeEnabled: () -> Boolean,
    val boostSwipeEnabled: () -> Boolean,
    /** 全局震动开关：关闭后长按加速等手势不再触发触感。 */
    val hapticsEnabled: () -> Boolean = { true },
)
class PlayerFullscreenVisuals(
    val appearance: FullscreenAppearance, val slots: FullscreenChromeSlots,
    val danmakuOn: Boolean, val backgroundPlay: Boolean,
)

typealias StyledDanmakuSender = suspend (String, Int, Int, Int, com.aritxonly.bdfun.core.domain.DanmakuSendAppearance) -> Boolean

/** 弹幕的发送与叠加层放在一起：两者总是同时装配，分开传只是让构造函数更长。 */
class PlayerDanmakuPorts(
    val composer: PlayerDanmakuComposePorts,
    val overlays: @Composable androidx.compose.foundation.layout.BoxScope.(Boolean) -> Unit,
)

class PlayerDanmakuComposePorts(
    val sender: () -> StyledDanmakuSender?,
    val allowVipColor: Boolean,
    val allowUpIdentity: Boolean,
)

class PlayerFeedbackSlots(
    val buffering: @Composable (Modifier) -> Unit,
    val seekThumbnail: @Composable (Long, Modifier) -> Boolean,
    val endedRecommendations: PlayerEndedRecommendationSlots,
    val showFullscreenRecommendations: () -> Boolean,
)

class PlayerEndedRecommendationSlots(
    val relatedRow: @Composable (VideoItem, () -> Unit) -> Unit,
    val gridCard: @Composable (VideoItem, Modifier, Color, () -> Unit) -> Unit,
)

/** app提供原平台动作/资源/共用弹幕适配；模块拥有原绘制与指针树。 */
class PlayerRenderPorts(
    val page: PlayerPageHost,
    val gestures: PlayerGestureOptions,
    val fullscreenActions: FullscreenActions,
    val picture: VideoPictureSettings,
    val surface: PlayerSurfaceSlots,
    val feedback: PlayerFeedbackSlots,
    val cover: @Composable (String, Modifier) -> Unit,
    val inlineAppearance: () -> InlinePlayerAppearance,
    val fullscreenVisuals: @Composable () -> PlayerFullscreenVisuals,
    val danmaku: PlayerDanmakuPorts,
    val inlineMore: @Composable () -> Unit,
)
