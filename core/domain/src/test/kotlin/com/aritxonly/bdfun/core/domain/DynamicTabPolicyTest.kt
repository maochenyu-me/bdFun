package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [本地新增] 专栏 Tab 解析策略的纯 JVM 测试。
 *
 * 回归点：顶栏 / pager / 数据层必须得到同一份 tabs，
 * 否则「顶栏 4 段、pager 3 页」会让点专栏回落到全部。
 */
class DynamicTabPolicyTest {
    @Test
    fun `开关打开时专栏强制并入且不依赖旧勾选`() {
        val tabs = DynamicTabPolicy.resolveVisibleTabs(
            enabledKeys = setOf("all", "video", "pgc"),
            order = DynamicTabPolicy.defaultOrder,
            articleEnabled = true,
        )
        assertEquals(listOf("all", "video", "pgc", "article"), tabs.map { it.key })
    }

    @Test
    fun `开关关闭时专栏不出现且保持旧三段`() {
        val tabs = DynamicTabPolicy.resolveVisibleTabs(
            enabledKeys = setOf("all", "video", "pgc"),
            order = DynamicTabPolicy.defaultOrder,
            articleEnabled = false,
        )
        assertEquals(listOf("all", "video", "pgc"), tabs.map { it.key })
    }

    @Test
    fun `旧勾选为空时只保留全部与专栏且全部仍排第一`() {
        val tabs = DynamicTabPolicy.resolveVisibleTabs(
            enabledKeys = emptySet(),
            order = DynamicTabPolicy.defaultOrder,
            articleEnabled = true,
        )
        assertEquals(listOf("all", "article"), tabs.map { it.key })
        assertTrue(tabs.any { it.key == "article" })
    }

    @Test
    fun `自定义顺序里专栏也遵守同一份顺序`() {
        val tabs = DynamicTabPolicy.resolveVisibleTabs(
            enabledKeys = setOf("all", "video", "pgc"),
            order = listOf("all", "article", "video", "pgc"),
            articleEnabled = true,
        )
        assertEquals(listOf("all", "article", "video", "pgc"), tabs.map { it.key })
    }
}
