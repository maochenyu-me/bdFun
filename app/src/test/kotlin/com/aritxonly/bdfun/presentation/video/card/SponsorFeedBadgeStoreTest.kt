// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.presentation.video.card

import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.SponsorRepository
import com.aritxonly.bdfun.core.model.video.SponsorSegment
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SponsorFeedBadgeStoreTest {
    private fun seg(category: String) = SponsorSegment(0L, 1000L, category, "skip", "u")

    @Test
    fun sponsorSegmentShowsBadge() = runBlocking {
        val repo = object : SponsorRepository {
            override suspend fun segments(bvid: String) = Outcome.Success(listOf(seg("sponsor")))
        }
        assertTrue(SponsorFeedBadgeStore(repo).badge("BV1qu1jzgE8S"))
    }

    @Test
    fun nonSponsorSegmentDoesNotShowBadge() = runBlocking {
        val repo = object : SponsorRepository {
            override suspend fun segments(bvid: String) = Outcome.Success(listOf(seg("intro")))
        }
        assertFalse(SponsorFeedBadgeStore(repo).badge("BV1"))
    }

    @Test
    fun failureDoesNotShowBadge() = runBlocking {
        val repo = object : SponsorRepository {
            override suspend fun segments(bvid: String) = Outcome.Failure(AppError.Unknown("x"))
        }
        assertFalse(SponsorFeedBadgeStore(repo).badge("BV1"))
    }

    @Test
    fun concurrentCallersShareOneQueryAndBothSeeResult() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val repo = object : SponsorRepository {
            override suspend fun segments(bvid: String): Outcome<List<SponsorSegment>> {
                calls++
                gate.await()
                return Outcome.Success(listOf(seg("sponsor")))
            }
        }
        val store = SponsorFeedBadgeStore(repo)
        val first = async { store.badge("BV1") }
        while (calls == 0) delay(1)
        val second = async { store.badge("BV1") }
        delay(5)
        gate.complete(Unit)
        assertTrue(first.await())
        assertTrue(second.await())
        assertEquals(1, calls) // 两个调用只打了一次网络
    }

    @Test
    fun missIsCachedOnlyBriefly() = runBlocking {
        var now = 0L
        var calls = 0
        val repo = object : SponsorRepository {
            override suspend fun segments(bvid: String): Outcome<List<SponsorSegment>> {
                calls++
                return Outcome.Success(emptyList())
            }
        }
        val store = SponsorFeedBadgeStore(repo, { now })
        assertFalse(store.badge("BV1"))
        now += 10_000L
        assertFalse(store.badge("BV1")) // 30 秒内命中缓存
        assertEquals(1, calls)
        now += 25_000L
        assertFalse(store.badge("BV1")) // 超过 30 秒重新查
        assertEquals(2, calls)
    }
}
