package com.aritxonly.bdfun.infra.storage

import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.settings.*
import org.junit.Assert.*
import org.junit.Test

class JsonSettingsIndexCodecTest {
    private val codec = JsonSettingsIndexCodec()
    private fun json(setting: String) = """[{"name":"播放","route":"settings/playback","groups":[{"title":"声音","settings":[$setting]}]}]"""
    private val flag = """{"pref_name":"background_play","type":"boolean","title":"后台播放","subtitle":"允许离开视频后播放","default":true}"""

    @Test fun preservesStoredKeyAndDefault() {
        val result = codec.decode(json(flag)) as SettingsIndexImport.Success
        val entry = result.categories.single().groups.single().settings.single()
        assertEquals("background_play", entry.prefName)
        assertEquals(SettingValue.Flag(true), entry.default)
    }

    @Test fun rejectsInvalidIndexAtomically() {
        listOf(json("$flag,$flag"), json(flag.replace("true", "1")),
            json(flag.replace("boolean", "unknown")), json(flag.replace("true", "null")),
            "[]", "not JSON", json(flag.replace("后台播放", ""))).forEach {
            assertTrue(it, codec.decode(it) is SettingsIndexImport.Invalid)
        }
    }

    @Test fun selectRequiresActualValueNotPosition() {
        val raw = """{"pref_name":"quality","type":"select","title":"清晰度","default":64,"options":[{"title":"720P","value":64},{"title":"1080P","value":80}]}"""
        val result = codec.decode(json(raw)) as SettingsIndexImport.Success
        val index = SettingsIndex(result.categories)
        val setting = index.settings.getValue("quality")
        assertTrue(index.accepts(setting, SettingValue.Number(80)))
        assertFalse(index.accepts(setting, SettingValue.Number(1)))
        assertTrue(codec.decode(json(raw.replace("\"default\":64", "\"default\":32"))) is SettingsIndexImport.Invalid)
    }

    @Test fun searchesAllWordsAndScopesByCategory() {
        val index = SettingsIndex((codec.decode(json(flag)) as SettingsIndexImport.Success).categories)
        assertEquals(1, index.search("  声音  后台 ").size)
        assertEquals(1, index.search("BACKGROUND_PLAY").size)
        assertEquals(0, index.search("后台", "settings/appearance").size)
        assertEquals(0, index.search(" ").size)
        assertEquals(0, index.search("不存在").size)
    }

    @Test fun keepsComponentAndVisibilityMetadata() {
        val raw = """{"pref_name":"font_scale","type":"font_scale","title":"全局字号","default":1.0}"""
        val result = codec.decode(json(raw)) as SettingsIndexImport.Success
        assertEquals("font_scale", result.categories.single().groups.single().settings.single().type)
        val action = """{"pref_name":"logs","type":"action","storage":"none","visible_when":"debug","title":"日志抓取","default":""}"""
        val entry = (codec.decode(json(action)) as SettingsIndexImport.Success).categories.single().groups.single().settings.single()
        assertEquals("none", entry.storage)
        assertEquals("debug", entry.visibleWhen)
    }

    @Test fun numericFormattingDoesNotChangeComponentValueTypes() {
        val raw = """{"pref_name":"speed","type":"dropdown","value_type":"decimal","title":"倍速","default":1,"options":[{"title":"1×","value":1},{"title":"1.5×","value":1.5}]}"""
        val result = codec.decode(json(raw)) as SettingsIndexImport.Success
        val setting = result.categories.single().groups.single().settings.single()
        assertEquals(SettingValue.Decimal(1f), setting.default)
        assertEquals(SettingValue.Decimal(1.5f), setting.options[1].value)
        val file = java.io.File("../../app/src/main/assets/settings-index.json")
        val original = codec.decode(file.readText()) as SettingsIndexImport.Success
        val serialized = codec.decode(org.json.JSONArray(file.readText()).toString()) as SettingsIndexImport.Success
        assertEquals(original.categories, serialized.categories)
    }

    @Test fun logoutCanOnlyBeImportedAsARootFooterAction() {
        val raw = """{"pref_name":"logout","type":"action","storage":"none","visible_when":"logged_in","title":"退出登录","default":""}"""
        assertTrue(codec.decode(json(raw)) is SettingsIndexImport.Invalid)
        val footer = json(raw).replace("\"route\":\"settings/playback\"", "\"route\":\"settings/account\",\"layout\":\"root_footer\"")
        assertTrue(codec.decode(footer) is SettingsIndexImport.Success)
    }

    @Test fun bundledIndexIsValid() {
        val file = java.io.File("../../app/src/main/assets/settings-index.json")
        val result = codec.decode(file.readText())
        assertTrue(result.toString(), result is SettingsIndexImport.Success)
        val index = SettingsIndex((result as SettingsIndexImport.Success).categories)
// 索引项总数：早期 67 项 + 自适应缓冲/独立后台播放入口/预测性返回等 + 备份与恢复页四行
        // + 首页推荐四行（保留旧推荐/上次刷新提示/定位停留时间/撤销刷新）。
        // 2026-11-22 贡献者 Moretti815 与 maochenyu-me 是同一人，删掉重复条目后本分支为 84。
        // 2026-11-25 app 分支合并上游更新后为 100；上游侧同期因索引又加了 6 项但断言没跟上
        // （写死 73、实际 79），已顺手修正到实际值。
        // 2026-11-26 新增「评论标签显示评论数」（视频详情与弹幕/评论区）后为 101。
        // 2026-11-27 新增「评论时间戳跳转」（同一分组）后为 102。
        // 2026-11-29 新增「首页顶部轮播封面」与「轮播默认播放」两项后为 104。
        // 2026-11-30 合并上游：新增「大卡自动播放」「大卡自动播放在清晰度」两项，
        // 同时上游移除了「信息流帧率」（主界面固定 120），净增 1 后为 105。
        // 2026-11-30 再合并上游 v1.0.7：默认清晰度由一项拆成「无线网络/移动网络」两项（+1），
        // 本地轮播与大卡自动播放各项都保留，净增 1 后为 106。
        // 2026-11-30 [本地新增] 新增「隐藏充电专属视频」开关后为 107。
        // 2026-12-01 [本地修改] 上游 v1.0.8 新增 background_pip，后续设置扩展项累计后合计 115。
        // [本地新增] 观看与阅读统计开关 watch_stats_enabled（+1）为 116。
        // 2026-12-02 [本地新增] 专栏适配五个入口开关（article_in_*，+5）为 121。
        // 2026-12-02 [本地新增] 文集上下篇导航 article_collection_nav（+1）为 122。
        // 2026-12-02 [本地新增] 文集目录 + 正文大纲（article_collection_catalog/article_outline，+2）为 124。
        // 2026-12-03 合并上游后移除本地刷新四项（保留旧推荐 / 定位胶囊 / 胶囊停留 / 撤销刷新，-4）为 120，
        // 同期上游新增 home_card_auto_play 为 121。小电视下拉动画不涉及设置项。
        assertEquals(121, index.settings.size)
        assertEquals("switch", index.settings.getValue("adaptive_buffering").type)
        // 「信息流帧率」已随上游移除：主界面固定 120Hz，不再有 60/自适应入口。
        // 这里反向断言一次，防止合并时把旧项又带回来导致设置页出现死开关。
        assertEquals(null, index.settings["feed_refresh_rate"])
    }
}
