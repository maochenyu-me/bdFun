// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.video.card

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.SponsorRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 列表卡片「恰饭」角标的进程级缓存与查询。
 *
 * 对齐 BiliPai `SponsorFeedBadgeStore`：整个查询放在同一把 mutex 临界区里，
 * 后来的同 bvid 调用在锁上等待，拿到的是第一个调用写入的结果，不会各自打请求、也不会丢结果。
 * 命中片段缓存 30 分钟；未命中/失败只缓存 30 秒，避免一次偶然失败把标签锁死半小时。
 */
internal class SponsorFeedBadgeStore(
    private val repository: SponsorRepository,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private data class Entry(val sponsor: Boolean, val atMs: Long)

    private val mutex = Mutex()
    private val cache = HashMap<String, Entry>()

    /** 有 sponsor 片段返回 true，否则 false；查询失败也返回 false（不显示）。 */
    suspend fun badge(bvid: String): Boolean {
        if (!bvid.startsWith("BV")) return false
        // [本地修改] 对齐 BiliPai：查询全程持锁，同一 bvid 的并发调用排队等待，共享一次查询结果。
        return mutex.withLock {
            val cached = cache[bvid]
            if (cached != null && nowMs() - cached.atMs < ttl(cached.sponsor)) {
                return@withLock cached.sponsor
            }
            val result = try {
                val segments = (repository.segments(bvid) as? Outcome.Success)?.value.orEmpty()
                segments.any { it.category == SPONSOR_CATEGORY }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            cache[bvid] = Entry(result, nowMs())
            if (cache.size > MAX_ENTRIES) pruneOldest()
            result
        }
    }

    private fun ttl(sponsor: Boolean): Long = if (sponsor) TTL_HIT_MS else TTL_MISS_MS

    private fun pruneOldest() {
        cache.entries.removeAll { nowMs() - it.value.atMs >= ttl(it.value.sponsor) }
        if (cache.size > MAX_ENTRIES) {
            cache.keys.take(cache.size - MAX_ENTRIES).forEach { cache.remove(it) }
        }
    }

    private companion object {
        const val SPONSOR_CATEGORY = "sponsor"
        const val TTL_HIT_MS = 30L * 60L * 1000L
        const val TTL_MISS_MS = 30L * 1000L
        const val MAX_ENTRIES = 100
    }
}
