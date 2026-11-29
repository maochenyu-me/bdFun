package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.application.DownloadQueueStateHolder
import com.aritxonly.bdfun.core.domain.PlaybackSettings

/** 页面动作不持有Android对象，平台提示/分享/交接仍由app执行。 */
interface VideoDetailActionHost {
    val settings: PlaybackSettings
    val downloads: DownloadQueueStateHolder
    var progressMs: Long
    fun showToast(text: String)
    fun share(text: String)
    fun requestHandOff()
    /** 收起态的回首页键：请求主壳回到推荐页并结束视频页。 */
    fun openHome()

    /**
     * [本地修改] 听视频入口的 Music 分流。
     *
     * 返回 true 表示已经打开 Music 页，调用方不再执行上游听视频逻辑。
     * 默认 false，未接线时与上游行为一致；上游合并时保留该成员。
     */
    fun openMusicListen(): Boolean = false
}
