// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.core.domain

/**
 * 专栏适配的入口开关。
 *
 * 五个入口各自独立、默认全部关闭；关闭时该入口的行为与没有本功能时完全一致。
 * 单独成组而不是塞进既有分组：符合二改约定，也不触碰已经接近 400 行的 StateHolder。
 */
interface ArticleSettings {
    /** 动态页显示「专栏」分段 tab 与专栏卡片 */
    var articleInDynamic: Boolean
    /** 搜索页显示「专栏」tab */
    var articleInSearch: Boolean
    /** 历史页保留并显示专栏条目 */
    var articleInHistory: Boolean
    /** 收藏页显示「专栏」分类 */
    var articleInFavorite: Boolean
    /** 空间投稿「专栏」条目点击进原生阅读页（关闭则外跳浏览器） */
    var articleInSpace: Boolean
    /** [本地修改] 阅读页显示文集上下篇导航；关闭时不请求文集、不渲染导航。 */
    var articleCollectionNav: Boolean
    /** [本地新增] 阅读页显示「文集」目录入口与目录浮层（含定位正在阅读）。 */
    var articleCollectionCatalog: Boolean
    /** [本地新增] 阅读页显示「正文目录」大纲按钮与跳转。 */
    var articleOutline: Boolean
}