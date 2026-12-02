package com.aritxonly.bdfun.core.domain

/** 动态页顶部的分类 Tab：全部 / 视频 / 番剧。key 与 FeedState.type 一致。 */
enum class DynamicFeedTab(val key: String, val title: String) {
    All("all", "全部"),
    Video("video", "视频"),
    Pgc("pgc", "番剧"),
    // [本地修改] 专栏分段，只在设置开关打开且用户勾选时出现；上游合并时保留。
    Article("article", "专栏"),
}

object DynamicTabPolicy {
    // [本地修改] 专栏默认不出现；是否可见由设置开关与用户的 tab 勾选共同决定。上游合并时保留。
    val defaults: Set<String> = DynamicFeedTab.entries
        .filter { it != DynamicFeedTab.Article }
        .map { it.key }.toSet()
    // [本地修改] 顺序里保留 article 槽位（开关打开时它排在最后）。上游合并时保留。
    val defaultOrder: List<String> = DynamicFeedTab.entries.map { it.key }

    /** 「全部」和首页「推荐」一样始终保留，其它可以关。 */
    fun normalize(keys: Set<String>): Set<String> =
        DynamicFeedTab.entries.filter { it == DynamicFeedTab.All || it.key in keys }.map { it.key }.toSet()

    fun normalizeOrder(order: List<String>): List<String> {
        val known = defaultOrder
        val kept = order.filter { it in known }.distinct()
        return kept + known.filterNot { it in kept }
    }

    fun ordered(keys: Set<String>, order: List<String>): List<DynamicFeedTab> {
        val enabled = normalize(keys)
        return normalizeOrder(order).mapNotNull { key -> DynamicFeedTab.entries.firstOrNull { it.key == key } }
            .filter { it.key in enabled }
    }

    /** 当前选中的 Tab 被关掉时，落到第一个仍可见的 Tab。 */
    fun fallbackKey(keys: Set<String>, order: List<String>, current: String): String =
        ordered(keys, order).firstOrNull { it.key == current }?.key
            ?: ordered(keys, order).firstOrNull()?.key
            ?: DynamicFeedTab.All.key

    /**
     * [本地新增] 动态页实际要渲染的 Tab。
     *
     * 三处（顶栏 MainFeedChrome / 页面 FeedScreen / 数据 MainShellStateFactory）必须用同一份，
     * 否则「顶栏有专栏但 pager 只有 3 页」会让点专栏回落成全部。
     * 专栏开关打开时无视旧的 tab 勾选强制并入；关闭时不出现。上游合并时保留。
     */
    fun resolveVisibleTabs(enabledKeys: Set<String>, order: List<String>, articleEnabled: Boolean): List<DynamicFeedTab> {
        val articleKey = DynamicFeedTab.Article.key
        val raw = if (articleEnabled) enabledKeys + articleKey else enabledKeys
        return ordered(raw, order).filter { articleEnabled || it.key != articleKey }
    }
}
