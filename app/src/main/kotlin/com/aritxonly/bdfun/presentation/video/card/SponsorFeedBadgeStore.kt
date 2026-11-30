// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.video.card

import com.aritxonly.bdfun.core.domain.SponsorRepository
import com.aritxonly.bdfun.core.common.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 列表卡片「恰饭」角标的进程级缓存与查询。
 *
 * 对齐 BiliPai `SponsorFeedBadgeStore`：只有存在 `sponsor` 类别片段时才算恰饭；
 * 内存缓存、同一 bvid 并发去重、失败静默（返回 null 不显示）。
 * 只在首页推荐 / 搜索 / 动态页发起查询，避免全列表都打请求。
 */
internal class SponsorFeedBadgeStore(
    private val repository: SponsorRepository,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private data class Entry(val sponsor: Boolean?, val atMs: Long)

    private val mutex = Mutex()
    private val cache = HashMap<String, Entry>()
    private val pending = HashMap<String, Boolean>()

    /** 有 sponsor 片段返回 true，否则 false；查询失败也返回 false（不显示）。 */
    suspend fun badge(bvid: String): Boolean {
        if (!bvid.startsWith("BV")) return false
        mutex.withLock {
            cache[bvid]?.takeIf { nowMs() - it.atMs < TTL_MS }?.let { return it.sponsor == true }
        }
        // 同一 bvid 已有人查询：等它落缓存，拿不到就按「不显示」处理，不重复请求。
        val alreadyPending = mutex.withLock {
            if (pending.containsKey(bvid)) true else { pending[bvid] = true; false }
        }
        if (alreadyPending) {
            return mutex.withLock {
                cache[bvid]?.sponsor == true
            }
        }
        return try {
            val segments = repository.segments(bvid).let { (it as? Outcome.Success)?.value.orEmpty() }
            val hasSponsor = segments.any { segment -> segment.category == SPONSOR_CATEGORY }
            mutex.withLock {
                cache[bvid] = Entry(hasSponsor, nowMs())
                if (cache.size > MAX_ENTRIES) pruneOldest()
                pending.remove(bvid)
            }
            hasSponsor
        } catch (e: CancellationException) {
            mutex.withLock { pending.remove(bvid) }
            throw e
        } catch (_: Exception) {
            // 失败按「不显示」处理，并记住短时间内不再重试。
            mutex.withLock {
                cache[bvid] = Entry(null, nowMs())
                pending.remove(bvid)
            }
            false
        }
    }

    private fun pruneOldest() {
        val cutoff = nowMs() - TTL_MS
        cache.entries.removeAll { it.value.atMs < cutoff }
        if (cache.size > MAX_ENTRIES) {
            cache.keys.take(cache.size - MAX_ENTRIES).forEach { cache.remove(it) }
        }
    }

    private companion object {
        const val SPONSOR_CATEGORY = "sponsor"
        const val TTL_MS = 30L * 60L * 1000L
        const val MAX_ENTRIES = 100
    }
}