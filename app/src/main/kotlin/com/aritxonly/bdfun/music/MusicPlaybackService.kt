// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.music

import com.aritxonly.bdfun.infra.playback.MusicForegroundServiceBase

/** 系统组件只做装配：通知与会话实现在 infra:playback。 */
class MusicPlaybackService : MusicForegroundServiceBase()