package com.aritxonly.bdfun.infra.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceInputStream
import androidx.media3.datasource.DataSpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
// 缓存请求测试不依赖 SQLite 原生实现，避免 Windows 非 ASCII 临时路径导致本地库崩溃。
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class PlaybackReplayCacheTest {
    @Test fun replayAndSeekReadBufferedBytesWithoutOpeningTheUpstream() {
        val payload = ByteArray(64) { it.toByte() }
        var upstreamOpens = 0
        val upstream = DataSource.Factory {
            val source = ByteArrayDataSource(payload)
            object : DataSource by source {
                override fun open(dataSpec: DataSpec): Long {
                    upstreamOpens++
                    return source.open(dataSpec)
                }
            }
        }
        val factory = PlaybackReplayCache.wrap(RuntimeEnvironment.getApplication(), upstream)
        val uri = Uri.parse("https://example.invalid/replay-cache-test.m4s")
        val first = DataSpec.Builder().setUri(uri).build()
        val replay = first.buildUpon().setPosition(8).setLength(16).build()

        assertArrayEquals(payload, factory.read(first))
        assertArrayEquals(payload.copyOfRange(8, 24), factory.read(replay))
        assertEquals(1, upstreamOpens)
    }

    private fun DataSource.Factory.read(spec: DataSpec): ByteArray =
        DataSourceInputStream(createDataSource(), spec).use { it.readBytes() }
}
