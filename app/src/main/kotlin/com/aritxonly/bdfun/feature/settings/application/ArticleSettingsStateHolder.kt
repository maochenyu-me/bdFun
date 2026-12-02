// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.ArticleSettings
import com.aritxonly.bdfun.core.domain.SearchHistoryCodec
import com.aritxonly.bdfun.core.domain.SettingsPreferences

/**
 * 专栏适配五个入口开关的存储。
 *
 * 单独成组：既有分组 StateHolder 已贴着 400 行门槛，新字段塞进去既超标又在上游合并时冲突。
 * 五个值默认 false，关闭时对应入口保持没有本功能时的原行为。
 */
internal class ArticleSettingsStateHolder(
    prefs: SettingsPreferences,
    values: SettingsValuesStateHolder,
    floats: FloatSettingsWriter,
    codec: SearchHistoryCodec,
) : SettingsGroupStateHolder(prefs, values, floats, codec), ArticleSettings {

    private val dynamicState = stateCell("articleInDynamicState", prefs.getBoolean("article_in_dynamic", false))
    private val searchState = stateCell("articleInSearchState", prefs.getBoolean("article_in_search", false))
    private val historyState = stateCell("articleInHistoryState", prefs.getBoolean("article_in_history", false))
    private val favoriteState = stateCell("articleInFavoriteState", prefs.getBoolean("article_in_favorite", false))
    private val spaceState = stateCell("articleInSpaceState", prefs.getBoolean("article_in_space", false))
    // [本地修改] 文集上下篇导航开关；默认关，关闭时不请求文集也不渲染导航。上游合并时保留。
    private val collectionNavState = stateCell(
        "articleCollectionNavState",
        prefs.getBoolean("article_collection_nav", false),
    )
    // [本地新增] 文集目录 / 正文大纲开关；默认关，关闭时无额外请求与渲染。上游合并时保留。
    private val catalogState = stateCell(
        "articleCollectionCatalogState",
        prefs.getBoolean("article_collection_catalog", false),
    )
    private val outlineState = stateCell(
        "articleOutlineState",
        prefs.getBoolean("article_outline", false),
    )

    override var articleInDynamic: Boolean
        get() = dynamicState.value
        set(value) {
            dynamicState.value = value
            prefs.edit().putBoolean("article_in_dynamic", value).apply()
        }

    override var articleInSearch: Boolean
        get() = searchState.value
        set(value) {
            searchState.value = value
            prefs.edit().putBoolean("article_in_search", value).apply()
        }

    override var articleInHistory: Boolean
        get() = historyState.value
        set(value) {
            historyState.value = value
            prefs.edit().putBoolean("article_in_history", value).apply()
        }

    override var articleInFavorite: Boolean
        get() = favoriteState.value
        set(value) {
            favoriteState.value = value
            prefs.edit().putBoolean("article_in_favorite", value).apply()
        }

    override var articleInSpace: Boolean
        get() = spaceState.value
        set(value) {
            spaceState.value = value
            prefs.edit().putBoolean("article_in_space", value).apply()
        }

    override var articleCollectionNav: Boolean
        get() = collectionNavState.value
        set(value) {
            collectionNavState.value = value
            prefs.edit().putBoolean("article_collection_nav", value).apply()
        }

    override var articleCollectionCatalog: Boolean
        get() = catalogState.value
        set(value) {
            catalogState.value = value
            prefs.edit().putBoolean("article_collection_catalog", value).apply()
        }

    override var articleOutline: Boolean
        get() = outlineState.value
        set(value) {
            outlineState.value = value
            prefs.edit().putBoolean("article_outline", value).apply()
        }
}