package com.aritxonly.bdfun.infra.storage

import com.aritxonly.bdfun.core.domain.SettingsBackupImport
import com.aritxonly.bdfun.core.domain.SettingsBackupMeta
import com.aritxonly.bdfun.core.domain.SettingsIndex
import com.aritxonly.bdfun.core.model.settings.Setting
import com.aritxonly.bdfun.core.model.settings.SettingOption
import com.aritxonly.bdfun.core.model.settings.SettingValue
import com.aritxonly.bdfun.core.model.settings.SettingsCategory
import com.aritxonly.bdfun.core.model.settings.SettingsGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject

class JsonSettingsBackupCodecTest {
    private val codec = JsonSettingsBackupCodec()
    private val meta = SettingsBackupMeta("0.0.1", 1, "2026-12-24T19:40:00+08:00")
    private val index = SettingsIndex(listOf(
        SettingsCategory("外观", "settings/appearance", null, listOf(SettingsGroup("主题", listOf(
            Setting("dark_mode", "dropdown", "主题", null, SettingValue.Number(0), options = listOf(
                SettingOption("跟随系统", SettingValue.Number(0)),
                SettingOption("浅色", SettingValue.Number(1)),
                SettingOption("深色", SettingValue.Number(2)),
            )),
            Setting("blur", "switch", "高级材质", null, SettingValue.Flag(true)),
            Setting("font_scale", "font_scale", "全局字号", null, SettingValue.Decimal(1f), valueType = "decimal"),
            Setting("scroll_top_pages", "page_switches", "回到顶部页面", null, SettingValue.TextSet(setOf("home"))),
            Setting("cdn_service", "cdn_dropdown", "CDN 设置", null, SettingValue.Text("auto")),
            Setting("version", "version", "版本", null, SettingValue.Text(""), storage = "none"),
        ))))
    ))

    @Test fun roundTripsAllValueKindsAndWritesMetadata() {
        val source = mapOf(
            "dark_mode" to SettingValue.Number(2),
            "blur" to SettingValue.Flag(false),
            "font_scale" to SettingValue.Decimal(1.25f),
            "scroll_top_pages" to SettingValue.TextSet(setOf("home", "dynamic")),
            "cdn_service" to SettingValue.Text("auto"),
        )
        val raw = codec.encode(source, meta)
        assertEquals(1, JSONObject(raw).getInt("format"))
        assertEquals("0.0.1", JSONObject(raw).getString("version_name"))
        val decoded = codec.decode(raw, index) as SettingsBackupImport.Success
        assertEquals(source, decoded.values)
        assertEquals(0, decoded.ignored)
    }

    @Test fun ignoresUnknownAndNonSettingsKeys() {
        val raw = """{"format":1,"settings":{"dark_mode":2,"unknown_key":true,"version":"1.2.6"}}"""
        val decoded = codec.decode(raw, index) as SettingsBackupImport.Success
        assertEquals(mapOf("dark_mode" to SettingValue.Number(2)), decoded.values)
        assertEquals(2, decoded.ignored)
    }

    @Test fun rejectsWholeFileWhenTypeOrOptionMismatch() {
        listOf(
            """{"format":1,"settings":{"dark_mode":9}}""",
            """{"format":1,"settings":{"dark_mode":true}}""",
            """{"format":1,"settings":{"blur":1}}""",
            """{"format":1,"settings":{"font_scale":"big"}}""",
            """{"format":1,"settings":{"scroll_top_pages":[1,2]}}""",
        ).forEach { raw ->
            assertTrue(raw, codec.decode(raw, index) is SettingsBackupImport.Invalid)
        }
    }

    @Test fun rejectsMalformedOrWrongFormatFiles() {
        listOf("{", "[]", """{"format":2,"settings":{}}""", """{"format":1}""")
            .forEach { raw -> assertTrue(raw, codec.decode(raw, index) is SettingsBackupImport.Invalid) }
    }
}
