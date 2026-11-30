package com.aritxonly.bdfun.infra.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.source.MediaSource
import com.aritxonly.bdfun.core.application.PlaybackDashSource
import java.io.File

/**
 * 把 MPD 写成 cache 文件再交给 DashMediaSource：B 站没有现成 manifest 地址，只能自己拼。
 *
 * 文件按内容 hash 复用，同一视频旋转/切档不会重复写盘。
 * 独立成文件是为了让 Media3PlaybackController 保持在尺寸审计的 400 行以内。
 */
internal fun createDashMediaSource(
    dash: PlaybackDashSource,
    data: DefaultDataSource.Factory,
    cacheDir: File,
): MediaSource? {
    val file = runCatching {
        val dir = File(cacheDir, "dash_manifests").apply { mkdirs() }
        val target = File(dir, "dash_${dash.manifest.playbackSignature()}.mpd")
        if (!target.exists() || target.length() == 0L) target.writeText(dash.manifest)
        target
    }.getOrNull() ?: return null
    return DashMediaSource.Factory(data).createMediaSource(
        MediaItem.Builder()
            .setUri(Uri.fromFile(file))
            .setMimeType(MimeTypes.APPLICATION_MPD)
            .build(),
    )
}
