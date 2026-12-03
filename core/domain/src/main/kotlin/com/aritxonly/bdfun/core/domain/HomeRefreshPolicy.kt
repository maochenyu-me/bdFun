package com.aritxonly.bdfun.core.domain

/** 刷新后网格里至少要留下这么多张新增卡片，轮播不能把它们全部吃掉。 */
const val HOME_HERO_MIN_NEW_CARDS = 6

/**
 * 轮播本轮最多能占几张。轮播是从列表最前面挑片、挑完又从网格里排除的，
 * 所以刷新后必须给新增内容留够网格位，剩下的才归轮播；没有「新增段」（freshCount <= 0，
 * 例如首次进入）时轮播照常取满。返回 0 表示这一轮不显示轮播。
 */
fun resolveHomeHeroItemLimit(
    freshCount: Int,
    maxItems: Int,
    minNewCards: Int = HOME_HERO_MIN_NEW_CARDS,
): Int = if (freshCount <= 0) maxItems else (freshCount - minNewCards).coerceIn(0, maxItems)