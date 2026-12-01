// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

/**
 * 视频卡片封面角标的语义标签（对齐 BiliPai `resolveVideoStatusLabels`）。
 *
 * 纯领域类型：不含 Compose / Android 依赖，便于 JVM 单测。
 * 顺序即显示顺序：充电专属/付费 → 合作 → 互动 → 竖屏 → 恰饭。
 */
enum class VideoCardLabel(val text: String) {
    Charge("充电专属"),
    Paid("付费"),
    Cooperation("合作"),
    Interactive("互动"),
    Vertical("竖屏"),
    Sponsor("恰饭"),
}

/**
 * 一个待显示的角标：语义 [kind] + 实际文案 [text]。
 * 文案可来自服务端原文（如动态 archive 的「合作视频」），缺失时回落到 [VideoCardLabel.text]。
 */
data class VideoCardBadge(val kind: VideoCardLabel, val text: String = kind.text)

/** 动态 archive 卡上的纯文本角标：服务端原文或充电兜底，二者共用一个槽位（对齐 BiliPai）。 */
data class ArchiveBadge(val text: String, val isCharge: Boolean)

/**
 * 动态 archive 卡的角标（对齐 BiliPai `resolveDynamicArchiveBadgeLabel`）。
 *
 * ① 服务端 `badge.text` 优先：只要非空且不是默认文案「投稿视频」就原样显示
 *    （「合作视频」「直播回放」「充电专属」「付费」「独家」…都照原文）。
 *    是否显示这类服务端角标由 [showServerBadge]（合作角标开关）决定。
 * ② badge 缺失/无效时用充电字段兜底为「充电专属」，由 [showCharge] 控制。
 *
 * 返回 null 表示不显示任何角标。
 */
fun archiveCardBadge(
    badgeText: String,
    isCharge: Boolean,
    showServerBadge: Boolean,
    showCharge: Boolean,
): ArchiveBadge? {
    val text = badgeText.trim()
    if (text.isNotBlank() && text != "投稿视频") {
        val chargeText = text.contains("充电")
        // 充电类文案由充电开关控制，其余服务端文案（合作视频/直播回放/付费/独家…）由服务端角标开关控制。
        if (chargeText && showCharge) return ArchiveBadge(text, isCharge = true)
        if (!chargeText && showServerBadge) return ArchiveBadge(text, isCharge = false)
    }
    if (showCharge && isCharge) return ArchiveBadge(VideoCardLabel.Charge.text, isCharge = true)
    return null
}

/**
 * 按开关与视频状态计算要显示的角标。
 *
 * 关闭开关时对应标签不出现，等价于没有这个功能时的旧路径。
 * 充电标签开关默认开启（保留上游已有的「充电」角标体验），合作默认关闭。
 *
 * [cooperationText] 为服务端角标原文（动态 archive 的 badge.text）：含「合作/联合」时用它显示，
 * 这样动态卡能原样呈现「合作视频」，而列表卡仍回落到「合作」。
 */
fun videoCardLabels(
    isCharge: Boolean,
    isCooperation: Boolean,
    showCharge: Boolean,
    showCooperation: Boolean,
    isSponsor: Boolean = false,
    showSponsor: Boolean = false,
    cooperationText: String = "",
    isPaid: Boolean = false,
    isInteractive: Boolean = false,
    isVertical: Boolean = false,
    showExtraStatus: Boolean = false,
): List<VideoCardBadge> = buildList {
    // 充电专属优先于付费（对齐 BiliPai：charging 命中则不再加 paid）。
    if (showCharge && isCharge) {
        add(VideoCardBadge(VideoCardLabel.Charge))
    } else if (showCharge && isPaid) {
        add(VideoCardBadge(VideoCardLabel.Paid))
    }
    if (showCooperation && isCooperation) {
        val text = cooperationText.trim().takeIf { it.isNotBlank() } ?: VideoCardLabel.Cooperation.text
        add(VideoCardBadge(VideoCardLabel.Cooperation, text))
    }
    if (showExtraStatus && isInteractive) add(VideoCardBadge(VideoCardLabel.Interactive))
    if (showExtraStatus && isVertical) add(VideoCardBadge(VideoCardLabel.Vertical))
    if (showSponsor && isSponsor) add(VideoCardBadge(VideoCardLabel.Sponsor))
}
