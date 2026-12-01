// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

/**
 * 视频卡片封面角标的语义标签（合作 / 充电专属 / 恰饭）。
 *
 * 纯领域类型：不含 Compose / Android 依赖，便于 JVM 单测。
 * 顺序即显示顺序：充电专属 → 合作 → 恰饭（对齐 grill 决策 Q6）。
 */
enum class VideoCardLabel(val text: String) {
    Charge("充电专属"),
    Cooperation("合作"),
    Sponsor("恰饭"),
}

/**
 * 一个待显示的角标：语义 [kind] + 实际文案 [text]。
 * 文案可来自服务端原文（如动态 archive 的「合作视频」），缺失时回落到 [VideoCardLabel.text]。
 */
data class VideoCardBadge(val kind: VideoCardLabel, val text: String = kind.text)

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
): List<VideoCardBadge> = buildList {
    if (showCharge && isCharge) add(VideoCardBadge(VideoCardLabel.Charge))
    if (showCooperation && isCooperation) {
        val text = cooperationText.trim().takeIf { it.isNotBlank() } ?: VideoCardLabel.Cooperation.text
        add(VideoCardBadge(VideoCardLabel.Cooperation, text))
    }
    if (showSponsor && isSponsor) add(VideoCardBadge(VideoCardLabel.Sponsor))
}
