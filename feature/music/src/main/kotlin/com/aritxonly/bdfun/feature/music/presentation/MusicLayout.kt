// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.music.presentation

/** 音乐页两种排布：竖排（封面上、信息下）与左右分栏（封面左、信息右）。 */
enum class MusicLayout { Stacked, SideBySide }

data class MusicLayoutSpec(
    val mode: MusicLayout,
    val coverSizeDp: Float,
)

/**
 * 纯函数：窗口宽高比决定排布。
 *
 * 用「宽 > 高 × 1.15」而不是简单的宽>高：展开折叠屏的近方形窗口判成横排时，
 * 封面和信息都会挤在半屏宽里。
 */
fun resolveMusicLayout(widthDp: Float, heightDp: Float): MusicLayoutSpec {
    val w = widthDp.coerceAtLeast(1f)
    val h = heightDp.coerceAtLeast(1f)
    return if (w > h * 1.15f) {
        // 横排：封面跟高度走，同时不超过宽度的 42%。
        val side = (h * 0.62f).coerceAtMost(w * 0.42f).coerceAtLeast(96f)
        MusicLayoutSpec(MusicLayout.SideBySide, side)
    } else {
        // 竖排：取「可用宽度的 72%」与「可用高度的 32%」的较小值。
        // 高度占比从 0.38 收到 0.32：原来在 2400px 高的机器上封面吃掉大半屏，
        // 音量行正好卡在底部胶囊下面被裁掉。
        val side = minOf(w * 0.72f, h * 0.32f).coerceAtLeast(120f)
        MusicLayoutSpec(MusicLayout.Stacked, side)
    }
}

/**
 * 两页始终存在：没歌词时歌词页显示空态与导入入口，胶囊不能因为没歌词而消失。
 *
 * [MusicPage] 本身定义在 application 层（状态要记住当前页），这里只给展示用的顺序表。
 */
val musicPages: List<com.aritxonly.bdfun.feature.music.application.MusicPage> = listOf(
    com.aritxonly.bdfun.feature.music.application.MusicPage.Cover,
    com.aritxonly.bdfun.feature.music.application.MusicPage.Lyrics,
)

fun clampMusicPage(index: Int): Int = index.coerceIn(0, musicPages.lastIndex)

/** 页签标题：胶囊与页内标题共用一份，避免两处文案漂移。 */
fun musicPageLabel(page: com.aritxonly.bdfun.feature.music.application.MusicPage): String =
    when (page) {
        com.aritxonly.bdfun.feature.music.application.MusicPage.Cover -> "封面"
        com.aritxonly.bdfun.feature.music.application.MusicPage.Lyrics -> "歌词"
    }