// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain.buffering

/**
 * 永远返回空历史的存储。
 *
 * Music 听视频用固定缓冲策略：音乐是纯音轨、体积小、起播快，
 * 自适应缓冲那套「按看视频的卡顿史调水位」在这里既没有意义，
 * 也会把音乐会话的样本混进视频的学习模型。
 */
object EmptyBufferHistory : BufferHistoryStore {
    override fun read(account: String): WatchHistory = WatchHistory()
    override fun observe(account: String, watchedMs: Long, abandoned: Boolean) = Unit
}